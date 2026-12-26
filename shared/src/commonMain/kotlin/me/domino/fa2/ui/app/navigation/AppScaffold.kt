package me.domino.fa2.ui.app.navigation

import androidx.compose.runtime.Composable
import ddd.ui.app.navigation.TabItem
import fa2.shared.generated.resources.*
import me.domino.fa2.ui.icons.FaMaterialSymbols
import org.jetbrains.compose.resources.stringResource

/** 顶层导航目标。 */
enum class TopLevelDestination {
  /** Feed 页面。 */
  FEED,

  /** Browse 页面。 */
  BROWSE,

  /** Search 页面。 */
  SEARCH,

  /** More 页面。 */
  MORE,
}

/** 顶层导航条目集合。 */
@Composable
internal fun topLevelDestinations(): List<TabItem<TopLevelDestination>> =
    listOf(
        TabItem(
            destination = TopLevelDestination.FEED,
            label = stringResource(Res.string.feed),
            testTag = "nav-feed",
            selectedIcon = FaMaterialSymbols.Filled.Inbox,
            unselectedIcon = FaMaterialSymbols.Outlined.Inbox,
        ),
        TabItem(
            destination = TopLevelDestination.BROWSE,
            label = stringResource(Res.string.browse),
            testTag = "nav-browse",
            selectedIcon = FaMaterialSymbols.Filled.Explore,
            unselectedIcon = FaMaterialSymbols.Outlined.Explore,
        ),
        TabItem(
            destination = TopLevelDestination.SEARCH,
            label = stringResource(Res.string.search),
            testTag = "nav-search",
            selectedIcon = FaMaterialSymbols.Filled.Search,
            unselectedIcon = FaMaterialSymbols.Outlined.Search,
        ),
        TabItem(
            destination = TopLevelDestination.MORE,
            label = stringResource(Res.string.more),
            testTag = "nav-more",
            selectedIcon = FaMaterialSymbols.Filled.Menu,
            unselectedIcon = FaMaterialSymbols.Outlined.Menu,
        ),
    )
