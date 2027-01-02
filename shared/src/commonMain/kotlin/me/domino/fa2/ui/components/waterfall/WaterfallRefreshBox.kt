package me.domino.fa2.ui.components.waterfall

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import ddd.ui.foundation.semantics.uiTestState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterfallRefreshBox(
    enabled: Boolean,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
  val pullToRefreshState = rememberPullToRefreshState()
  Box(
      modifier =
          modifier
              .testTag("waterfall-refresh")
              .semantics { uiTestState = "refreshing=$refreshing" }
              .pullToRefresh(
                  state = pullToRefreshState,
                  isRefreshing = refreshing,
                  enabled = enabled,
                  onRefresh = onRefresh,
              )
  ) {
    content()
    if (enabled || refreshing) {
      PullToRefreshDefaults.Indicator(
          modifier = Modifier.align(Alignment.TopCenter),
          isRefreshing = refreshing,
          state = pullToRefreshState,
      )
    }
  }
}
