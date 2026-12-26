package me.domino.fa2.ui.pages.about

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import ddd.ui.app.feedback.LocalShowToast
import ddd.ui.foundation.semantics.accessibilityHeading
import ddd.ui.foundation.semantics.accessibleClickableSummary
import ddd.ui.screens.about.AboutActionItem
import ddd.ui.screens.about.AboutScreen
import fa2.shared.generated.resources.Res
import fa2.shared.generated.resources.about_acknowledgements_anthropic_claude
import fa2.shared.generated.resources.about_acknowledgements_furaffinity_app
import fa2.shared.generated.resources.about_acknowledgements_openai_codex
import fa2.shared.generated.resources.about_acknowledgements_transfur_bar
import fa2.shared.generated.resources.about_description
import fa2.shared.generated.resources.about_log_level
import fa2.shared.generated.resources.about_log_level_restart_required
import fa2.shared.generated.resources.about_project_address_url
import fa2.shared.generated.resources.about_thanks
import fa2.shared.generated.resources.close
import fa2.shared.generated.resources.log_level_assert
import fa2.shared.generated.resources.log_level_debug
import fa2.shared.generated.resources.log_level_error
import fa2.shared.generated.resources.log_level_info
import fa2.shared.generated.resources.log_level_verbose
import fa2.shared.generated.resources.log_level_warn
import fa2.shared.generated.resources.save_failed
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import me.domino.fa2.data.settings.AppSettings
import me.domino.fa2.data.settings.AppSettingsService
import me.domino.fa2.data.settings.LogLevelSetting
import me.domino.fa2.generated.AboutMetadata
import me.domino.fa2.ui.app.LocalAppSettings
import me.domino.fa2.ui.app.navigation.AppScreen
import me.domino.fa2.ui.app.navigation.goBackHome
import me.domino.fa2.ui.app.scaffold.AboutRouteTopBar
import me.domino.fa2.ui.components.platform.rememberPlatformTextCopier
import me.domino.fa2.ui.icons.FaBrandIcons
import me.domino.fa2.ui.icons.FaContactIcons
import me.domino.fa2.ui.icons.FaMaterialSymbols
import me.domino.fa2.utils.concurrency.runSuspendCatching
import me.domino.fa2.utils.logging.FaLog
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val aboutProjectUrl = "https://github.com/domo-domino-desu/fa2"
private const val furAffinityAppUrl = "https://github.com/Ceylo/FurAffinityApp"

/** 关于页面。 */
@Serializable
class AboutRouteScreen : AppScreen {
  override val key: String = "about-route"

  @Composable
  override fun Content() {
    val navigator = LocalNavigator.currentOrThrow
    val uriHandler = LocalUriHandler.current
    val settings = LocalAppSettings.current
    val settingsService = koinInject<AppSettingsService>()
    val showToast = LocalShowToast.current
    val copyTextToClipboard = rememberPlatformTextCopier()
    val coroutineScope = rememberCoroutineScope()
    val logLevelRestartRequiredText = stringResource(Res.string.about_log_level_restart_required)
    val saveFailedText = stringResource(Res.string.save_failed)
    var logLevelDialogVisible by remember { mutableStateOf(false) }
    AboutScreen(
        versionName = AboutMetadata.versionName,
        description = stringResource(Res.string.about_description),
        licenseText = AboutMetadata.licenseText,
        filePrefix = "fa2",
        projectIcon = FaContactIcons.GitHub,
        projectAddress = stringResource(Res.string.about_project_address_url),
        onOpenProject = { uriHandler.openUri(aboutProjectUrl) },
        onOpenLibraries = { navigator.push(AboutLibrariesRouteScreen()) },
        copyTextToClipboard = copyTextToClipboard,
        downloadDirectory = { settings.downloadSavePath },
        exportLogs = { FaLog.exportRuntimeLogText(appVersionName = AboutMetadata.versionName) },
        topBar = {
          AboutRouteTopBar(onBack = { navigator.pop() }, onGoHome = { navigator.goBackHome() })
        },
        logo = {
          Icon(
              imageVector = FaBrandIcons.Logo,
              contentDescription = null,
              tint = Color.Unspecified,
              modifier = Modifier.size(256.dp),
          )
        },
        thanks = {
          ThanksSection(onOpenFurAffinityApp = { uriHandler.openUri(furAffinityAppUrl) })
        },
        extraAction =
            AboutActionItem(
                icon = FaMaterialSymbols.Outlined.Troubleshoot,
                title = stringResource(Res.string.about_log_level),
                subtitle = logLevelLabel(settings.logLevel),
                onClick = { logLevelDialogVisible = true },
            ),
    )
    if (logLevelDialogVisible) {
      LogLevelDialog(
          selected = settings.logLevel,
          onDismiss = { logLevelDialogVisible = false },
          onSelect = { logLevel ->
            if (logLevel == settings.logLevel) {
              logLevelDialogVisible = false
              return@LogLevelDialog
            }
            coroutineScope.launch {
              runSuspendCatching { settingsService.updateLogLevel(logLevel) }
                  .onSuccess {
                    showToast(logLevelRestartRequiredText)
                    logLevelDialogVisible = false
                  }
                  .onFailure { error ->
                    val detail = error.message ?: error::class.simpleName.orEmpty()
                    showToast(saveFailedText.format(detail))
                  }
            }
          },
      )
    }
  }
}

@Composable
private fun LogLevelDialog(
    selected: LogLevelSetting,
    onDismiss: () -> Unit,
    onSelect: (LogLevelSetting) -> Unit,
) {
  AlertDialog(
      onDismissRequest = onDismiss,
      title = { Text(text = stringResource(Res.string.about_log_level)) },
      text = {
        Column {
          AppSettings.supportedLogLevels.forEach { logLevel ->
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .clickable { onSelect(logLevel) }
                        .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              RadioButton(selected = logLevel == selected, onClick = { onSelect(logLevel) })
              Text(text = logLevelLabel(logLevel), style = MaterialTheme.typography.bodyLarge)
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.close)) }
      },
      dismissButton = {},
  )
}

@Composable
private fun logLevelLabel(logLevel: LogLevelSetting): String =
    when (logLevel) {
      LogLevelSetting.Verbose -> stringResource(Res.string.log_level_verbose)
      LogLevelSetting.Debug -> stringResource(Res.string.log_level_debug)
      LogLevelSetting.Info -> stringResource(Res.string.log_level_info)
      LogLevelSetting.Warn -> stringResource(Res.string.log_level_warn)
      LogLevelSetting.Error -> stringResource(Res.string.log_level_error)
      LogLevelSetting.Assert -> stringResource(Res.string.log_level_assert)
    }

@Composable
private fun ThanksSection(onOpenFurAffinityApp: () -> Unit) {
  Column(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
        text = stringResource(Res.string.about_thanks),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.accessibilityHeading(),
    )
    Text(
        text = stringResource(Res.string.about_acknowledgements_transfur_bar),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(Res.string.about_acknowledgements_furaffinity_app),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
        modifier =
            Modifier.clickable(onClick = onOpenFurAffinityApp)
                .accessibleClickableSummary(
                    title = stringResource(Res.string.about_acknowledgements_furaffinity_app)
                ),
    )
    Text(
        text = stringResource(Res.string.about_acknowledgements_anthropic_claude),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(Res.string.about_acknowledgements_openai_codex),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
