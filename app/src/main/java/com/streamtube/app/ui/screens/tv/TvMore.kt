package com.streamtube.app.ui.screens.tv

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * The end of a grid that grows. The remote on one of the last videos asks for more; down on the last row waits for
 * the next one instead of leaving the page; and a page that failed says so, with a button.
 */
@Stable
internal class TvMore(private val load: () -> Unit, private val retry: () -> Unit) {
    internal var count by mutableIntStateOf(0)
    internal var coming by mutableStateOf(false)
    internal var error by mutableStateOf<String?>(null)
    /** How many there were when "Try again" was pressed, or -1. Its row stays until the remote has moved on. */
    internal var retriedAt by mutableIntStateOf(-1)
    internal var first by mutableIntStateOf(-1)
    internal var pressed by mutableStateOf(false)
    internal val fresh = FocusRequester()

    /** For the item at [i]. */
    fun cell(i: Int): Modifier = (if (i == first) Modifier.focusRequester(fresh) else Modifier).onFocusChanged { if (it.hasFocus) { pressed = false; if (i >= count - AHEAD) load() } }

    internal fun ask() = load()
    internal fun again() { if (retriedAt < 0) { retriedAt = count; retry() } }

    private companion object { const val AHEAD = 12 }
}

@Composable
internal fun rememberTvMore(key: Any?, count: Int, loadingMore: Boolean, error: String?, done: Boolean, load: () -> Unit, retry: () -> Unit): TvMore {
    val latestLoad by rememberUpdatedState(load)
    val latestRetry by rememberUpdatedState(retry)
    val more = remember(key) { TvMore({ latestLoad() }, { latestRetry() }) }
    val focus = LocalFocusManager.current
    more.count = count; more.coming = loadingMore || (!done && error == null); more.error = error
    LaunchedEffect(more, count, loadingMore, error, done) {
        val was = more.retriedAt
        if (was >= 0 && !loadingMore) {
            if (error == null) {
                // The first of the new ones, or the last of the old ones where nothing new came.
                more.first = if (count > was) was else (count - 1).coerceAtLeast(0)
                for (i in 1..6) { withFrameNanos { }; if (runCatching { more.fresh.requestFocus() }.getOrDefault(false)) break }
            }
            more.retriedAt = -1; more.first = -1
        }
    }
    // Pressed down before the row was there: it goes on by itself once it is, or on to what went wrong.
    var before by remember(more) { mutableIntStateOf(count) }
    LaunchedEffect(more, count, error, done) {
        val grew = count > before
        before = count
        if (!more.pressed) return@LaunchedEffect
        if (grew || error != null) { more.pressed = false; withFrameNanos { }; withFrameNanos { }; focus.moveFocus(FocusDirection.Down) }
        else if (done) more.pressed = false
    }
    return more
}

/** Holds the grid: down at its end waits for what is on its way. */
@Composable
internal fun TvMoreBox(more: TvMore, modifier: Modifier = Modifier, content: @Composable () -> Unit) = Box(
    modifier.focusProperties { onExit = { if (requestedFocusDirection == FocusDirection.Down && more.coming && more.count > 0) { more.pressed = true; more.ask(); cancelFocusChange() } else more.pressed = false } }.focusGroup(),
) { content() }

/** The last row: more is loading, or couldn't be loaded. */
internal fun LazyGridScope.tvMoreRow(more: TvMore, loadingMore: Boolean) {
    val failed = more.error != null || more.retriedAt >= 0
    if (!failed && !loadingMore) return
    item(key = if (failed) "tv-more-failed" else "tv-more", span = { GridItemSpan(maxLineSpan) }) {
        val whole = remember { BringIntoViewRequester() }
        val scope = rememberCoroutineScope()
        if (!failed) Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(36.dp)) }
        else Row(Modifier.bringIntoViewRequester(whole).onFocusChanged { if (it.hasFocus) scope.launch { withFrameNanos { }; whole.bringIntoView() } }.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val again = more.error == null
            TvPill(if (again) "Loading more" else "Try again", icon = Icons.Outlined.Refresh) { more.again() }
            Text(if (again) "One moment" else more.error.orEmpty(), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, lineHeight = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
