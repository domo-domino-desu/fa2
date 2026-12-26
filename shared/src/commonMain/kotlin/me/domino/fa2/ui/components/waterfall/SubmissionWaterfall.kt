package me.domino.fa2.ui.components.waterfall

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ddd.ui.foundation.semantics.accessibleClickableSummary
import ddd.ui.foundation.semantics.uiTestState
import ddd.ui.patterns.paging.PageControls
import ddd.ui.patterns.paging.PageJumpFabMenu
import fa2.shared.generated.resources.*
import kotlinx.coroutines.flow.distinctUntilChanged
import me.domino.fa2.data.model.SubmissionThumbnail
import me.domino.fa2.data.settings.BlockedSubmissionWaterfallMode
import me.domino.fa2.ui.app.LocalTaxonomyCatalog
import me.domino.fa2.ui.app.LocalTaxonomyRepository
import me.domino.fa2.ui.components.media.AvatarImage
import me.domino.fa2.ui.components.media.ThumbnailImage
import me.domino.fa2.ui.components.state.PaginationRetryBar
import me.domino.fa2.ui.components.state.PaginationRetryDirection
import me.domino.fa2.ui.icons.FaMaterialSymbols

/** 瀑布流卡片最小宽度。 */
private const val defaultWaterfallCardMinWidthDp = 220

/** 瀑布流网格内边距。 */
private val waterfallPadding = PaddingValues(12.dp)

/** 投稿卡片最小宽高比。 */
private const val minCardAspectRatio = 0.45f

/** 投稿卡片最大宽高比。 */
private const val maxCardAspectRatio = 2.2f

/** 投稿卡片默认宽高比。 */
private const val fallbackCardAspectRatio = 1f

data class SubmissionWaterfallViewportSnapshot(
    val firstVisibleItemIndex: Int,
    val firstVisibleItemScrollOffset: Int,
    val anchorSid: Int?,
)

/** 通用投稿瀑布流组件。 */
@Composable
fun SubmissionWaterfall(
    /** 投稿列表。 */
    items: List<SubmissionThumbnail>,
    /** 点击投稿回调。 */
    onItemClick: (SubmissionThumbnail) -> Unit,
    /** 当前可见最大索引上报。 */
    onLastVisibleIndexChanged: (Int) -> Unit,
    /** 是否还有下一页。 */
    canLoadMore: Boolean,
    /** 是否正在加载更多。 */
    loadingMore: Boolean,
    /** 追加错误文案。 */
    appendErrorMessage: String?,
    /** 手动重试回调。 */
    onRetryLoadMore: () -> Unit,
    /** 可选外部状态，用于保留滚动位置。 */
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    /** 单列最小宽度（dp）。 */
    minCardWidthDp: Int = defaultWaterfallCardMinWidthDp,
    /** 网格内边距。 */
    contentPadding: PaddingValues = waterfallPadding,
    /** 可选列表头部（整行）。 */
    headerContent: (@Composable () -> Unit)? = null,
    /** 可选头部附加项（整行，可多个）。 */
    preItemsContent: (LazyStaggeredGridScope.() -> Unit)? = null,
    /** 被屏蔽投稿在瀑布流中的展示策略。 */
    blockedSubmissionMode: BlockedSubmissionWaterfallMode = BlockedSubmissionWaterfallMode.SHOW,
    /** submission item 在整个 grid 中的起始偏移。 */
    itemIndexOffset: Int = 0,
    /** 分页导航控件。 */
    pageControls: PageControls? = null,
    /** 顶部是否可加载上一页。 */
    canLoadPreviousPageAtTop: Boolean = false,
    /** 顶部上一页加载状态。 */
    loadingPreviousPage: Boolean = false,
    /** 顶部上一页加载错误。 */
    prependErrorMessage: String? = null,
    /** 顶部加载上一页。 */
    onLoadPreviousPageAtTop: (() -> Unit)? = null,
    /** 加载第一页。 */
    onLoadFirstPage: (() -> Unit)? = null,
    /** 加载上一页。 */
    onLoadPreviousPage: (() -> Unit)? = null,
    /** 跳到某一页。 */
    onJumpToPage: ((Int) -> Unit)? = null,
    /** 加载下一页。 */
    onLoadNextPage: (() -> Unit)? = null,
    /** 加载最后一页。 */
    onLoadLastPage: (() -> Unit)? = null,
    /** 待消费的滚动请求。 */
    pendingScrollRequest: me.domino.fa2.domain.submissionviewer.api.WaterfallScrollRequest? = null,
    /** 消费滚动请求。 */
    onConsumeScrollRequest: ((Long) -> Unit)? = null,
    /** waterfall 视口变化。 */
    onViewportChanged: ((SubmissionWaterfallViewportSnapshot) -> Unit)? = null,
) {
  val taxonomyRepository = LocalTaxonomyRepository.current
  val taxonomyCatalog = LocalTaxonomyCatalog.current
  val blockedRevealState = remember { mutableStateMapOf<Int, Boolean>() }
  val sourceIndexById =
      remember(items) { items.withIndex().associate { (index, item) -> item.id to index } }
  val latestOnViewportChanged = rememberUpdatedState(onViewportChanged)
  val latestOnConsumeScrollRequest = rememberUpdatedState(onConsumeScrollRequest)
  val prependHeaderVisible =
      canLoadPreviousPageAtTop || loadingPreviousPage || !prependErrorMessage.isNullOrBlank()
  val effectiveItemIndexOffset = itemIndexOffset + if (prependHeaderVisible) 1 else 0
  LaunchedEffect(items) {
    val validIds = items.map { item -> item.id }.toSet()
    blockedRevealState.keys.retainAll(validIds)
  }

  val latestOnLastVisibleChanged = rememberUpdatedState(onLastVisibleIndexChanged)
  LaunchedEffect(state, sourceIndexById, items) {
    snapshotFlow {
          val maxVisibleSourceIndex =
              state.layoutInfo.visibleItemsInfo
                  .mapNotNull { info ->
                    val key = info.key as? Int ?: return@mapNotNull null
                    sourceIndexById[key]
                  }
                  .maxOrNull()
          when {
            items.isEmpty() -> 0
            !state.canScrollForward -> items.lastIndex
            maxVisibleSourceIndex != null -> maxVisibleSourceIndex
            else -> 0
          }
        }
        .distinctUntilChanged()
        .collect { lastVisible -> latestOnLastVisibleChanged.value(lastVisible) }
  }
  LaunchedEffect(state, sourceIndexById) {
    snapshotFlow {
          val visibleAnchors =
              state.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                val key = info.key as? Int ?: return@mapNotNull null
                key to info.offset.y
              }
          val anchorSid = resolveWaterfallViewportAnchorSid(visibleAnchors, sourceIndexById)
          SubmissionWaterfallViewportSnapshot(
              firstVisibleItemIndex = state.firstVisibleItemIndex,
              firstVisibleItemScrollOffset = state.firstVisibleItemScrollOffset,
              anchorSid = anchorSid,
          )
        }
        .distinctUntilChanged()
        .collect { viewport -> latestOnViewportChanged.value?.invoke(viewport) }
  }
  LaunchedEffect(
      pendingScrollRequest?.version,
      pendingScrollRequest?.sid,
      items,
      effectiveItemIndexOffset,
  ) {
    val request = pendingScrollRequest ?: return@LaunchedEffect
    val targetSid =
        resolveWaterfallScrollTargetSid(
            request = request,
            itemIds = items.mapTo(linkedSetOf()) { item -> item.id },
            visibleItems =
                state.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                  (info.key as? Int)?.let { sid ->
                    WaterfallVisibleItem(
                        sid = sid,
                        laneOffsetX = info.offset.x,
                        itemOffsetY = info.offset.y,
                    )
                  }
                },
        )
    val itemIndex = items.indexOfFirst { item -> item.id == targetSid }
    if (itemIndex < 0) return@LaunchedEffect
    val targetIndex =
        (effectiveItemIndexOffset + itemIndex).coerceAtMost(
            effectiveItemIndexOffset + items.lastIndex
        )
    if (request.animated) {
      state.animateScrollToItem(targetIndex)
    } else {
      state.scrollToItem(targetIndex)
    }
    latestOnConsumeScrollRequest.value?.invoke(request.version)
  }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minCardWidthDp.dp),
        state = state,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalItemSpacing = 12.dp,
        contentPadding = contentPadding,
        modifier =
            Modifier.fillMaxSize().testTag("browse-list").semantics {
              uiTestState =
                  "index=${state.firstVisibleItemIndex};offset=${state.firstVisibleItemScrollOffset};scrolling=${state.isScrollInProgress}"
            },
    ) {
      if (headerContent != null) {
        item(span = StaggeredGridItemSpan.FullLine) { headerContent() }
      }
      preItemsContent?.invoke(this)
      paginationHeader(
          canLoadPreviousPage = canLoadPreviousPageAtTop,
          loadingPreviousPage = loadingPreviousPage,
          prependErrorMessage = prependErrorMessage,
          onLoadPreviousPage = onLoadPreviousPageAtTop,
      )
      items(items = items, key = { item -> item.id }) { item ->
        val isBlockedRevealed = blockedRevealState[item.id] == true
        val blurredBlocked =
            item.isBlockedByTag &&
                blockedSubmissionMode == BlockedSubmissionWaterfallMode.BLUR_THEN_OPEN &&
                !isBlockedRevealed
        val categoryIconToken =
            remember(item.categoryTag, taxonomyCatalog) {
              taxonomyRepository.categoryCardIconByTag(item.categoryTag).orEmpty()
            }
        SubmissionWaterfallItem(
            item = item,
            categoryIconToken = categoryIconToken,
            blockedMaskActive = blurredBlocked,
            onClick = {
              if (blurredBlocked) {
                blockedRevealState[item.id] = true
              } else {
                onItemClick(item)
              }
            },
        )
      }
      paginationFooter(
          canLoadMore = canLoadMore,
          loadingMore = loadingMore,
          appendErrorMessage = appendErrorMessage,
          onRetryLoadMore = onRetryLoadMore,
      )
    }

    PageJumpFabMenu(
        controls = pageControls,
        onLoadFirstPage = onLoadFirstPage,
        onLoadPreviousPage = onLoadPreviousPage,
        onLoadNextPage = onLoadNextPage,
        onLoadLastPage = onLoadLastPage,
        onJumpToPage = onJumpToPage,
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
    )
  }
}

/** 瀑布流单卡片。 */
@Composable
private fun SubmissionWaterfallItem(
    /** 投稿数据。 */
    item: SubmissionThumbnail,
    /** taxonomy 分类 icon token。 */
    categoryIconToken: String,
    /** 是否显示屏蔽遮罩。 */
    blockedMaskActive: Boolean,
    /** 点击回调。 */
    onClick: () -> Unit,
) {
  Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border =
          BorderStroke(
              width = 1.dp,
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
          ),
      modifier =
          Modifier.fillMaxWidth()
              .testTag("submission-waterfall-card")
              .semantics { uiTestState = "blocked=$blockedMaskActive" }
              .clickable(onClick = onClick)
              .accessibleClickableSummary(title = item.title, subtitle = item.author),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Box(
          modifier =
              Modifier.fillMaxWidth()
                  .aspectRatio(sanitizeCardAspectRatio(item.thumbnailAspectRatio))
                  .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
      ) {
        ThumbnailImage(
            url = item.thumbnailUrl,
            modifier =
                Modifier.fillMaxSize()
                    .then(
                        if (blockedMaskActive) {
                          Modifier.blur(22.dp)
                        } else {
                          Modifier
                        }
                    ),
        )
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.padding(8.dp),
        ) {
          Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
                imageVector = categoryBadgeIcon(categoryIconToken),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(width = 16.dp, height = 16.dp),
            )
            Text(
                text = item.id.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      Column(
          modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AvatarImage(
              url = item.authorAvatarUrl,
              displayName = item.author,
              username = item.author,
              size = 24.dp,
              placeholderTextStyle = MaterialTheme.typography.labelSmall,
          )
          Text(
              text = item.author,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
          )
        }
      }
    }
  }
}

private fun categoryBadgeIcon(iconToken: String): ImageVector =
    when (iconToken) {
      "image" -> FaMaterialSymbols.Outlined.Image
      "movie" -> FaMaterialSymbols.Outlined.Movie
      "subject" -> FaMaterialSymbols.Outlined.Subject
      "music_note" -> FaMaterialSymbols.Outlined.MusicNote
      "inventory_2" -> FaMaterialSymbols.Outlined.Inventory2
      "category" -> FaMaterialSymbols.Outlined.Category
      else -> FaMaterialSymbols.Outlined.Category
    }

/** At a page boundary, an aligned card from the later page owns the viewport. */
internal fun resolveWaterfallViewportAnchorSid(
    visibleAnchors: List<Pair<Int, Int>>,
    sourceIndexById: Map<Int, Int>,
): Int? =
    (visibleAnchors
            .filter { (_, top) -> top >= 0 }
            .minWithOrNull(
                compareBy<Pair<Int, Int>> { it.second }
                    .thenByDescending { sourceIndexById[it.first] ?: -1 }
            )
            ?: visibleAnchors.maxWithOrNull(
                compareBy<Pair<Int, Int>> { it.second }.thenBy { sourceIndexById[it.first] ?: -1 }
            ))
        ?.first

internal fun resolveWaterfallScrollTargetSid(
    request: me.domino.fa2.domain.submissionviewer.api.WaterfallScrollRequest,
    itemIds: Set<Int>,
    visibleItems: List<WaterfallVisibleItem>,
): Int {
  val visibleLaneCount =
      visibleItems.map { item -> item.laneOffsetX }.distinct().size.coerceAtLeast(1)
  val visibleCandidateSid =
      request.targetPageLeadingSids
          .mapNotNull { candidateSid ->
            visibleItems
                .firstOrNull { item -> item.sid == candidateSid }
                ?.let { visibleItem -> candidateSid to visibleItem.itemOffsetY }
          }
          .maxByOrNull { (_, top) -> top }
          ?.first
  val fallbackLeadingCandidateSids = request.targetPageLeadingSids.take(visibleLaneCount)
  return visibleCandidateSid
      ?: fallbackLeadingCandidateSids.lastOrNull { sid -> sid in itemIds }
      ?: request.targetPageLeadingSids.firstOrNull { sid -> sid in itemIds }
      ?: request.sid
}

internal data class WaterfallVisibleItem(val sid: Int, val laneOffsetX: Int, val itemOffsetY: Int)

/** 统一分页状态 Footer。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyStaggeredGridScope.paginationHeader(
    canLoadPreviousPage: Boolean,
    loadingPreviousPage: Boolean,
    prependErrorMessage: String?,
    onLoadPreviousPage: (() -> Unit)?,
) {
  if (!canLoadPreviousPage && !loadingPreviousPage && prependErrorMessage.isNullOrBlank()) {
    return
  }
  item(key = "waterfall-prepend-header", span = StaggeredGridItemSpan.FullLine) {
    PaginationRetryBar(
        direction = PaginationRetryDirection.Prepend,
        canLoad = canLoadPreviousPage,
        loading = loadingPreviousPage,
        errorMessage = prependErrorMessage,
        onRetry = onLoadPreviousPage ?: {},
    )
  }
}

/** 统一分页状态 Footer。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyStaggeredGridScope.paginationFooter(
    canLoadMore: Boolean,
    loadingMore: Boolean,
    appendErrorMessage: String?,
    onRetryLoadMore: () -> Unit,
) {
  item(span = StaggeredGridItemSpan.FullLine) {
    PaginationRetryBar(
        direction = PaginationRetryDirection.Append,
        canLoad = canLoadMore,
        loading = loadingMore,
        errorMessage = appendErrorMessage,
        onRetry = onRetryLoadMore,
        modifier = Modifier.padding(bottom = 12.dp),
    )
  }
}

/** 规范化卡片宽高比，避免极端比例拉爆布局。 */
private fun sanitizeCardAspectRatio(
    /** 原始宽高比。 */
    rawRatio: Float
): Float {
  if (!rawRatio.isFinite() || rawRatio <= 0f) {
    return fallbackCardAspectRatio
  }
  return rawRatio.coerceIn(minCardAspectRatio, maxCardAspectRatio)
}
