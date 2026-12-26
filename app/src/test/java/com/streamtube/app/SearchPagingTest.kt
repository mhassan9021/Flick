package com.streamtube.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.streamtube.app.data.model.PagedResult
import com.streamtube.app.data.ytdlp.Mp4Index
import com.streamtube.app.ui.Pager
import com.streamtube.app.ui.components.OnNearEnd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.schabi.newpipe.extractor.Page
import java.io.IOException

/** A list whose first page is short goes on by itself: nobody can scroll what already fits the screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h540dp-land-xhdpi")
class SearchPagingTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** What [pages] bring, one after another; an empty one is an answer with nothing new in it. */
    private fun shown(pages: List<List<Int>>, seen: (Int) -> Boolean = { true }, failFirst: Int = 0): Pair<Int, Int> {
        var asked = 0
        var fails = failFirst
        fun page(n: Int) = PagedResult(pages[n], if (n + 1 < pages.size) Page("https://x/${n + 1}") else null)
        val pager = Pager(CoroutineScope(Dispatchers.Main), { page(0) }, { p -> asked++; kotlinx.coroutines.delay(250); if (fails-- > 0) throw IOException("off"); page(p.url.substringAfterLast('/').toInt()) })
        compose.setContent {
            val state by pager.state.collectAsState()
            val items = state.items.filter(seen)
            val grid = rememberLazyGridState()
            grid.OnNearEnd { pager.loadMore() }
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), grid) {
                items(items.size, key = { items[it] }) { Text("video ${items[it]}", Modifier.height(170.dp)) }
                if (state.loadingMore) item { Text("loading") }
            }
        }
        pager.load()
        compose.waitForIdle()
        repeat(90) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)); compose.mainClock.advanceTimeBy(100); compose.waitForIdle() }
        return pager.state.value.items.count(seen) to asked
    }

    @Test fun nineResultsAreNotTheEnd() {
        val (n, asked) = shown(listOf((1..9).toList(), (10..12).toList(), (13..15).toList(), (16..60).toList(), (61..90).toList()))
        assertTrue("$n shown after $asked pages", n >= 60)
        assertTrue("does not run through everything unasked: $asked", asked <= 4)
    }

    @Test fun pagesWithNothingNewAreSkipped() = assertEquals(60, shown(listOf((1..9).toList(), (1..9).toList(), emptyList(), (10..60).toList(), (61..90).toList())).first)

    @Test fun pagesTheFiltersHideAreSkipped() {
        val (n, _) = shown(listOf((1..9).toList(), (100..120).toList(), (121..140).toList(), (10..60).toList(), (61..90).toList()), seen = { it < 100 })
        assertEquals(60, n)
    }

    @Test fun aShortBreakInTheConnectionIsNotTheEnd() = assertEquals(60, shown(listOf((1..9).toList(), (10..60).toList(), (61..90).toList()), failFirst = 2).first)

    @Test fun findsTheCuesOfAWebm() {
        fun el(id: String, body: ByteArray, size: Int = body.size) = id.chunked(2).map { it.toInt(16).toByte() }.toByteArray() + byteArrayOf(0x08, (size shr 24).toByte(), (size shr 16).toByte(), (size shr 8).toByte(), size.toByte()) + body
        val head = el("1A45DFA3", ByteArray(20))
        val info = el("1549A966", ByteArray(30)) + el("1654AE6B", ByteArray(40))
        val file = head + el("18538067", ByteArray(0), 9_000_000) + info
        val cues = el("1C53BB6B", ByteArray(100))
        assertEquals(Mp4Index(file.size - 1, file.size, file.size + cues.size - 1), Mp4Index.webm(file + cues))
        assertNull(Mp4Index.webm(file + el("1F43B675", ByteArray(10)))); assertNull(Mp4Index.webm(ByteArray(64))); assertNull(Mp4Index.webm(file))
    }
}
