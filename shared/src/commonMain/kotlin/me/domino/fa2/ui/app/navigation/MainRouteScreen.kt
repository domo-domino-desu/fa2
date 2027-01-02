package me.domino.fa2.ui.app.navigation

import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import ddd.ui.app.navigation.AdaptiveTabScaffold
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.Serializable
import me.domino.fa2.ui.pages.browse.BrowseFilterState
import me.domino.fa2.ui.pages.browse.BrowseRouteScreen
import me.domino.fa2.ui.pages.feed.FeedRouteScreen
import me.domino.fa2.ui.pages.more.MoreRootScreen
import me.domino.fa2.ui.pages.search.SearchRouteScreen

/** 登录后的轻量导航壳；每个顶层目标拥有独立 Voyager Navigator。 */
@Serializable
class MainRouteScreen(
    @Suppress("unused") private val deferInitialFeedLoad: Boolean = false,
) : AppScreen {
  @Composable
  override fun Content() {
    val controller = LocalFaTabNavigationController.current

    val selected = controller.selectedTab

    val reselections = remember(selected) { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    AdaptiveTabScaffold(
        destinations = topLevelDestinations(),
        stateKey = selected,
        currentTopLevelDestination = selected,
        showNavigation = controller.currentDepth == 1,
        onTopLevelDestinationClick = { destination, reselected ->
          if (reselected) reselections.tryEmit(Unit) else controller.select(destination)
        },
    ) {
      val root =
          remember(selected) {
            when (selected) {
              TopLevelDestination.FEED -> FeedRouteScreen()
              TopLevelDestination.BROWSE ->
                  BrowseRouteScreen(BrowseFilterState(), showTopBar = false)
              TopLevelDestination.SEARCH -> SearchRouteScreen(initialQuery = "", showTopBar = false)
              TopLevelDestination.MORE -> MoreRootScreen()
            }
          }
      Navigator(root) { navigator ->
        controller.register(selected, navigator::push)
        controller.updateDepth(selected, navigator.size)
        CompositionLocalProvider(
            LocalTabReselections provides reselections.takeIf { navigator.size == 1 }
        ) {
          CurrentScreen()
        }
      }
    }
  }
}

internal val LocalTabReselections = compositionLocalOf<SharedFlow<Unit>?> { null }

@Composable
internal fun HandleTabReselection(grid: LazyStaggeredGridState, onRefresh: (() -> Unit)? = null) {
  val events = LocalTabReselections.current ?: return
  val refresh = rememberUpdatedState(onRefresh)
  LaunchedEffect(events, grid) {
    events.collectLatest {
      if (grid.firstVisibleItemIndex == 0 && grid.firstVisibleItemScrollOffset == 0) {
        refresh.value?.invoke()
      } else {
        grid.animateScrollToItem(0)
      }
    }
  }
}
