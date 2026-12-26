package me.domino.fa2.ui.app.challenge

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import ddd.ui.patterns.web.WebChallengeHost
import fa2.shared.generated.resources.*
import me.domino.fa2.data.remote.fa.session.CfChallengeController
import me.domino.fa2.data.remote.fa.session.CfChallengeStatus
import me.domino.fa2.data.remote.fa.session.CfChallengeUiState
import org.jetbrains.compose.resources.stringResource

/** 全局 challenge 覆盖层：作为“插入流程”覆盖当前页面。 */
@Composable
fun CfChallengeOverlay(
    state: CfChallengeUiState.Active,
    controller: CfChallengeController,
    modifier: Modifier = Modifier,
) {
  WebChallengeHost(
      url = state.triggerUrl,
      challengeKey = state.triggerUrl,
      verifying = state.status is CfChallengeStatus.Verifying,
      statusMessage = challengeStatusMessage(state),
      confirmLabel = stringResource(Res.string.cloudflare_challenge_done),
      prepare = { controller.prepareWebViewSession(it, state.triggerUrl) },
      syncUserAgent = { controller.syncUserAgentFromWebView(it) },
      confirm = { controller.confirmFromWebView(it, state.triggerUrl) },
      cancel = { controller.cancel() },
      modifier = modifier.testTag("cf-challenge-status"),
  )
}

@Composable
private fun challengeStatusMessage(state: CfChallengeUiState.Active): String =
    when (val status = state.status) {
      CfChallengeStatus.AwaitingUserAction ->
          stringResource(Res.string.challenge_awaiting_user_action)
      CfChallengeStatus.Verifying -> stringResource(Res.string.challenge_validating_result)
      is CfChallengeStatus.VerificationFailed ->
          stringResource(Res.string.challenge_verification_failed, status.detail?.trim().orEmpty())
    }
