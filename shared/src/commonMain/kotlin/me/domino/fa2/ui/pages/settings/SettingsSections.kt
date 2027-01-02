package me.domino.fa2.ui.pages.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ddd.platform.file.formatDownloadSavePath
import ddd.platform.file.rememberPlatformDirectoryPicker
import ddd.translation.IndexTranslateModel
import ddd.translation.OpenAiTranslationConfig
import ddd.translation.TranslationProvider
import ddd.ui.components.settings.SettingsGroup
import ddd.ui.components.settings.SettingsInputRow
import ddd.ui.components.settings.SettingsNavigationRow
import ddd.ui.components.settings.SettingsSwitchRow
import ddd.ui.patterns.settings.AppearanceSection
import ddd.ui.patterns.settings.Choice
import ddd.ui.patterns.settings.DownloadSection
import ddd.ui.patterns.settings.OpenAiSettings
import ddd.ui.patterns.settings.TranslationSection
import fa2.shared.generated.resources.*
import me.domino.fa2.data.settings.AppSettings
import me.domino.fa2.data.settings.BlockedSubmissionPagerMode
import me.domino.fa2.data.settings.BlockedSubmissionWaterfallMode
import me.domino.fa2.data.settings.DownloadFileNameMode
import me.domino.fa2.data.settings.MetadataDisplayMode
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppearanceSettingsSection(
    draft: SettingsDraft,
    onDraftChange: (SettingsDraft) -> Unit,
) {
  AppearanceSection(
      theme =
          Choice(draft.themeMode, AppSettings.supportedThemeModes, { themeModeLabel(it) }) {
            onDraftChange(draft.copy(themeMode = it))
          },
      language =
          Choice(draft.uiLanguage, AppSettings.supportedUiLanguages, { uiLanguageLabel(it) }) {
            onDraftChange(draft.copy(uiLanguage = it))
          },
  ) {
    SettingsInputRow(
        value = draft.waterfallMinCardWidthInput,
        onValueChange = { next ->
          onDraftChange(draft.copy(waterfallMinCardWidthInput = next.filter(Char::isDigit)))
        },
        label = stringResource(Res.string.waterfall_min_column_width_dp),
        supportingText =
            stringResource(
                Res.string.waterfall_min_column_width_desc,
                AppSettings.minWaterfallMinCardWidthDp,
                AppSettings.maxWaterfallMinCardWidthDp,
            ),
    )

    SettingsSwitchRow(
        label = stringResource(Res.string.return_to_current_submission_in_waterfall),
        supportingText = stringResource(Res.string.return_to_current_submission_in_waterfall_desc),
        checked = draft.returnToCurrentSubmissionInWaterfall,
        onCheckedChange = { enabled ->
          onDraftChange(draft.copy(returnToCurrentSubmissionInWaterfall = enabled))
        },
    )
  }
}

@Composable
internal fun TranslationSettingsSection(
    draft: SettingsDraft,
    onDraftChange: (SettingsDraft) -> Unit,
    showApiKey: Boolean,
    onToggleShowApiKey: () -> Unit,
) {
  TranslationSection(
      enabled = draft.translationEnabled,
      onEnabledChange = { onDraftChange(draft.copy(translationEnabled = it)) },
      provider =
          Choice(
              draft.translationProvider,
              AppSettings.supportedTranslationProviders,
              { translationProviderLabel(it) },
          ) {
            onDraftChange(draft.copy(translationProvider = it))
          },
      language =
          Choice(
              draft.translationTargetLanguage,
              AppSettings.supportedTranslationTargetLanguages,
              { translationTargetLanguageLabel(it) },
          ) {
            onDraftChange(draft.copy(translationTargetLanguage = it))
          },
      indexModel =
          if (draft.translationProvider == TranslationProvider.INDEX_TRANSLATE)
              Choice(draft.indexTranslateModel, IndexTranslateModel.entries, { it.label }) {
                onDraftChange(draft.copy(indexTranslateModel = it))
              }
          else null,
      chunkSize = draft.chunkWordLimitInput,
      chunkRange =
          AppSettings.minTranslationChunkWordLimit..AppSettings.maxTranslationChunkWordLimit,
      onChunkSize = { onDraftChange(draft.copy(chunkWordLimitInput = it)) },
      concurrency = draft.maxConcurrencyInput,
      concurrencyRange =
          AppSettings.minTranslationMaxConcurrency..AppSettings.maxTranslationMaxConcurrency,
      onConcurrency = { onDraftChange(draft.copy(maxConcurrencyInput = it)) },
      extra = {
        SettingsSwitchRow(
            label = stringResource(Res.string.field_translation),
            supportingText = stringResource(Res.string.field_translation_desc),
            checked = draft.metadataDisplayMode == MetadataDisplayMode.TRANSLATED,
            onCheckedChange = { enabled ->
              onDraftChange(
                  draft.copy(
                      metadataDisplayMode =
                          if (enabled) {
                            MetadataDisplayMode.TRANSLATED
                          } else {
                            MetadataDisplayMode.ORIGINAL
                          }
                  )
              )
            },
        )
      },
  ) {
    if (draft.translationProvider == TranslationProvider.OPENAI_COMPATIBLE) {
      OpenAiSettings(
          baseUrl = draft.openAiBaseUrl,
          onBaseUrlChange = { onDraftChange(draft.copy(openAiBaseUrl = it)) },
          defaultBaseUrl = OpenAiTranslationConfig.defaultBaseUrl,
          apiKey = draft.openAiApiKey,
          onApiKeyChange = { onDraftChange(draft.copy(openAiApiKey = it)) },
          showApiKey = showApiKey,
          onToggleShowApiKey = onToggleShowApiKey,
          model = draft.openAiModel,
          onModelChange = { onDraftChange(draft.copy(openAiModel = it)) },
          promptTemplate = draft.openAiPromptTemplate,
          onPromptTemplateChange = { onDraftChange(draft.copy(openAiPromptTemplate = it)) },
          defaultPromptTemplate = OpenAiTranslationConfig.defaultPromptTemplate,
      )
    }
  }
}

@Composable
internal fun DownloadSettingsSection(draft: SettingsDraft, onDraftChange: (SettingsDraft) -> Unit) {
  val triggerDirectoryPicker = rememberPlatformDirectoryPicker { selectedPath ->
    if (selectedPath != null) {
      onDraftChange(draft.copy(downloadSavePath = selectedPath))
    }
  }
  DownloadSection(
      path = formatDownloadSavePath(draft.downloadSavePath, "FA2"),
      choosePath = triggerDirectoryPicker,
      onResetPath =
          if (draft.downloadSavePath.isNotBlank()) {
            { onDraftChange(draft.copy(downloadSavePath = "")) }
          } else {
            null
          },
      indexing = draft.downloadAllowMediaIndexing,
      onIndexingChange = { onDraftChange(draft.copy(downloadAllowMediaIndexing = it)) },
      folder =
          Choice(
              draft.downloadSubfolderMode,
              AppSettings.supportedDownloadSubfolderModes,
              { downloadSubfolderModeLabel(it) },
          ) {
            onDraftChange(draft.copy(downloadSubfolderMode = it))
          },
      fileName =
          Choice(
              draft.downloadFileNameMode,
              AppSettings.supportedDownloadFileNameModes,
              { downloadFileNameModeLabel(it) },
          ) {
            onDraftChange(draft.copy(downloadFileNameMode = it))
          },
  ) {
    if (draft.downloadFileNameMode == DownloadFileNameMode.CUSTOM) {
      SettingsInputRow(
          value = draft.downloadCustomFileNameTemplate,
          onValueChange = { next ->
            onDraftChange(draft.copy(downloadCustomFileNameTemplate = next))
          },
          label = stringResource(Res.string.download_file_name_template),
          supportingText = stringResource(Res.string.download_file_name_template_desc),
      )
    }
  }
}

@Composable
internal fun RecommendationSettingsSection(
    draft: SettingsDraft,
    onDraftChange: (SettingsDraft) -> Unit,
    onOpenBlocklistManager: () -> Unit,
) {
  SettingsGroup(title = stringResource(Res.string.following_recommendation), framed = false) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
      SettingsInputRow(
          value = draft.watchRecommendationPageSizeInput,
          onValueChange = { next ->
            onDraftChange(draft.copy(watchRecommendationPageSizeInput = next.filter(Char::isDigit)))
          },
          label = stringResource(Res.string.watch_recommendation_page_size),
          supportingText =
              stringResource(
                  Res.string.watch_recommendation_page_size_desc,
                  AppSettings.minWatchRecommendationPageSize,
                  AppSettings.maxWatchRecommendationPageSize,
              ),
      )

      SettingsNavigationRow(
          title = stringResource(Res.string.following_recommendation_blocklist),
          subtitle = stringResource(Res.string.following_recommendation_blocklist_summary),
          onClick = onOpenBlocklistManager,
      )
    }
  }
}

@Composable
internal fun BlockedContentSettingsSection(
    draft: SettingsDraft,
    onDraftChange: (SettingsDraft) -> Unit,
) {
  SettingsGroup(title = stringResource(Res.string.blocked_content), framed = false) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
      SettingsSwitchRow(
          label = stringResource(Res.string.blur_blocked_submissions_in_waterfalls),
          supportingText = stringResource(Res.string.blur_blocked_submissions_in_waterfalls_desc),
          checked =
              draft.blockedSubmissionWaterfallMode == BlockedSubmissionWaterfallMode.BLUR_THEN_OPEN,
          onCheckedChange = { enabled ->
            onDraftChange(
                draft.copy(
                    blockedSubmissionWaterfallMode =
                        if (enabled) {
                          BlockedSubmissionWaterfallMode.BLUR_THEN_OPEN
                        } else {
                          BlockedSubmissionWaterfallMode.SHOW
                        }
                )
            )
          },
      )
      SettingsSwitchRow(
          label = stringResource(Res.string.blur_blocked_submissions_in_detail_pages),
          supportingText = stringResource(Res.string.blur_blocked_submissions_in_detail_pages_desc),
          checked = draft.blockedSubmissionPagerMode == BlockedSubmissionPagerMode.BLUR_THEN_OPEN,
          onCheckedChange = { enabled ->
            onDraftChange(
                draft.copy(
                    blockedSubmissionPagerMode =
                        if (enabled) {
                          BlockedSubmissionPagerMode.BLUR_THEN_OPEN
                        } else {
                          BlockedSubmissionPagerMode.SHOW
                        }
                )
            )
          },
      )
    }
  }
}
