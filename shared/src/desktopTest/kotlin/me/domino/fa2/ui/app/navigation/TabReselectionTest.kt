package me.domino.fa2.ui.app.navigation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Rule
import org.junit.Test

class TabReselectionTest {
  @get:Rule val ui = createComposeRule()

  @Test
  fun partialFirstRowScrollsBeforeRefreshing() {
    val events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val grid = LazyStaggeredGridState(0, 24)
    var refreshes = 0
    ui.setContent {
      CompositionLocalProvider(LocalTabReselections provides events) {
        HandleTabReselection(grid) { refreshes++ }
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            state = grid,
            modifier = Modifier.height(200.dp),
        ) {
          items(30) { Spacer(Modifier.height(100.dp)) }
        }
      }
    }
    ui.runOnIdle {
      assertEquals(24, grid.firstVisibleItemScrollOffset)
      events.tryEmit(Unit)
    }
    ui.waitUntil { grid.firstVisibleItemScrollOffset == 0 && !grid.isScrollInProgress }
    ui.runOnIdle {
      assertEquals(0, refreshes)
      events.tryEmit(Unit)
    }
    ui.waitUntil { refreshes == 1 }
  }
}
