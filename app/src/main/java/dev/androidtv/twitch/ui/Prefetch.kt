package dev.androidtv.twitch.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListPrefetchScope
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.layout.LazyLayoutPrefetchState.PrefetchHandle
import androidx.compose.foundation.lazy.layout.NestedPrefetchScope

/**
 * Keeps the [ahead] items on each side of the visible ones composed, in the idle time between
 * frames. The default strategy prefetches one item, and only once a scroll has started: on a TV the
 * scroll is a short animation, so the next card was composed inside a frame and made it miss.
 * When this list is nested in another one, [nested] of its items are composed with it.
 */
@OptIn(ExperimentalFoundationApi::class)
class AheadPrefetchStrategy(private val ahead: Int, private val nested: Int = 2) : LazyListPrefetchStrategy {
    private val handles = HashMap<Int, PrefetchHandle>()

    override fun LazyListPrefetchScope.onScroll(delta: Float, layoutInfo: LazyListLayoutInfo) = Unit

    override fun LazyListPrefetchScope.onVisibleItemsUpdated(layoutInfo: LazyListLayoutInfo) {
        val visible = layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return
        val first = (visible.first().index - ahead).coerceAtLeast(0)
        val last = (visible.last().index + ahead).coerceAtMost(layoutInfo.totalItemsCount - 1)
        val firstVisible = visible.first().index
        val lastVisible = visible.last().index
        // Visible items no longer need a handle; items out of the window give theirs back.
        handles.entries.removeAll { (index, handle) ->
            val outside = index < first || index > last
            if (outside) handle.cancel()
            outside || index in firstVisible..lastVisible
        }
        for (index in first..last) {
            if (index !in firstVisible..lastVisible && index !in handles) handles[index] = schedulePrefetch(index)
        }
    }

    override fun NestedPrefetchScope.onNestedPrefetch(firstVisibleItemIndex: Int) {
        repeat(nested) { schedulePrefetch(firstVisibleItemIndex + it) }
    }
}
