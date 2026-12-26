package com.streamtube.app.data.bells

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.streamtube.app.StreamTubeApp
import com.streamtube.app.data.YouTubeRepository
import com.streamtube.app.data.db.AppDatabase
import com.streamtube.app.data.db.Bell
import com.streamtube.app.data.model.VideoItem
import com.streamtube.app.data.notices.Notices
import com.streamtube.app.data.prefs.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.TimeUnit

/** Channels whose new uploads bring a notification. Checked from this device, as often as Settings says. */
class Bells(private val context: Context, private val db: AppDatabase, private val yt: YouTubeRepository, private val settings: SettingsRepository, private val notices: Notices) {
    val all: Flow<List<Bell>> = db.bells().all()
    fun isOn(channelUrl: String): Flow<Boolean> = db.bells().isOn(channelUrl)

    suspend fun set(channelUrl: String, name: String, on: Boolean) {
        if (on) db.bells().addAll(listOf(Bell(channelUrl, name))) else db.bells().delete(channelUrl)
        schedule()
    }

    /** The bell of every channel in Subscriptions; how many there are. */
    suspend fun setAll(on: Boolean): Int {
        val subs = db.subscriptions().list()
        if (on) db.bells().addAll(subs.map { Bell(it.channelUrl, it.name) }) else db.bells().clear()
        schedule()
        return subs.size
    }

    /**
     * With "Every channel I subscribe to" on, gives each channel its bell once, when it is first seen here. What is
     * turned off by hand afterwards stays off, and a channel that was left gets its bell again when it comes back.
     */
    suspend fun adopt() = adopting.withLock {
        if (!settings.current.noticeAll) return@withLock
        val subs = db.subscriptions().list()
        val known = looks.getStringSet(KNOWN, null).orEmpty()
        val new = subs.filter { it.channelUrl !in known }
        if (new.isNotEmpty()) db.bells().addAll(new.map { Bell(it.channelUrl, it.name) })
        val now = subs.mapTo(HashSet()) { it.channelUrl }
        // Only channels that were subscribed to; a bell without a subscription is the user's own.
        (known - now).forEach { db.bells().delete(it) }
        if (now != known) { looks.edit().putStringSet(KNOWN, now).apply(); schedule() }
    }

    private val adopting = kotlinx.coroutines.sync.Mutex()

    /** Channels of a backup that brings its own bells: the ones that were off stay off. */
    fun seen(urls: Collection<String>) = looks.edit().putStringSet(KNOWN, looks.getStringSet(KNOWN, null).orEmpty() + urls).apply()

    /** While the app is open: looks at once, then every few minutes, much sooner than Android lets a closed app. */
    suspend fun watch() {
        var fails = 0
        while (true) {
            val bells = db.bells().list().size
            val wait = lookedAt + pause(bells) - System.currentTimeMillis()
            if (settings.current.noticeVideos && bells > 0 && wait <= 0) runCatching { check() }.onFailure { if (it is CancellationException) throw it }
            kotlinx.coroutines.delay(if (allFailed) 60_000L shl (fails++).coerceAtMost(4) else { fails = 0; wait.coerceIn(20_000L, 120_000L) })
        }
    }

    /** What else Settings wants done with new videos. */
    internal var found: suspend (List<VideoItem>) -> Unit = { }

    /** Keeps the check only while there is something to look for. */
    suspend fun schedule() {
        val s = settings.current
        val wm = WorkManager.getInstance(context)
        val bells = db.bells().list().isNotEmpty()
        if (!bells && !(s.checkUpdates && (s.noticeUpdates || s.updateFetch != "ask"))) { wm.cancelUniqueWork(WORK); return }
        // Without a bell only new versions are looked for, and twice a day is plenty for that.
        val minutes = (if (bells) s.noticeEvery else 720).toLong()
        val request = PeriodicWorkRequestBuilder<BellWorker>(minutes, TimeUnit.MINUTES, (minutes / 3).coerceAtLeast(5), TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        // UPDATE takes a new rhythm over without starting the wait again.
        wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private val looks = context.getSharedPreferences("bells", Context.MODE_PRIVATE)

    /** No channel answered at the last look, as without a connection. */
    @Volatile var allFailed = false
        private set

    /** When channels were last asked with success; 0 before the first time. */
    val lookedAt: Long get() = looks.getLong(LOOKED, 0)

    /** Asks every belled channel's feed for uploads newer than the last one notified. */
    suspend fun check(): List<VideoItem> = looking.withLock { look() }
    private val looking = kotlinx.coroutines.sync.Mutex()

    private suspend fun look(): List<VideoItem> = coroutineScope {
        val gate = Semaphore(8)
        val followed = db.subscriptions().list().associateBy { it.channelUrl }
        val shorts = settings.current.noticeShorts
        val bells = db.bells().list()
        val failed = java.util.concurrent.atomic.AtomicInteger()
        val told = java.util.concurrent.ConcurrentHashMap<String, Long>()
        val news = bells.map { bell ->
            async {
                gate.withPermit {
                    val feed = try { yt.channelFeed(bell.channelUrl) } catch (e: CancellationException) { throw e } catch (_: Exception) { failed.incrementAndGet(); return@withPermit emptyList() }
                    val fresh = newUploads(feed.filter(::dated), bell.lastUploadAt)
                    if (fresh.isEmpty()) return@withPermit emptyList()
                    // In Subscriptions at once as well, without waiting for its next refresh.
                    followed[bell.channelUrl]?.let { sub ->
                        db.feed().upsert(fresh.map { com.streamtube.app.data.db.FeedVideo(it.id, sub.channelUrl, sub.name, it.title, it.thumbnail, it.durationSec, it.viewCount, it.uploadedAt ?: 0L, it.isShort) })
                    }
                    told[bell.channelUrl] = fresh.maxOf { it.uploadedAt ?: 0 }
                    fresh.filter { shorts || !it.isShort }.map { it.copy(channelUrl = bell.channelUrl) to bell.name }
                }
            }
        }.awaitAll().flatten().sortedBy { it.first.uploadedAt }
        allFailed = bells.isNotEmpty() && failed.get() == bells.size
        if (bells.isNotEmpty() && !allFailed) looks.edit().putLong(LOOKED, System.currentTimeMillis()).apply()
        // Told and remembered together, even when the app is left at this moment: nothing is lost or said twice.
        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
            val new = notices.videos(news)
            told.forEach { (url, at) -> db.bells().setLast(url, at) }
            this@Bells.found(new)
            new
        }
    }

    companion object {
        private const val WORK = "bells"
        private const val LOOKED = "looked"
        private const val KNOWN = "known"

        /** Between two looks while the app is open: two minutes, and longer for long lists, to go easy on YouTube. */
        internal fun pause(bells: Int): Long = (2 + bells / 60) * 60_000L

        /** A channel's page says "1 week ago", which moves with every look: such a date counts for the last day only. */
        internal fun dated(v: VideoItem): Boolean =
            v.uploadedText?.let { ISO.containsMatchIn(it) } == true || (v.uploadedAt ?: 0) > System.currentTimeMillis() - 86_400_000L
        private val ISO = Regex("^\\d{4}-\\d\\d-\\d\\dT")

        /** Uploads after [since], oldest first. A premiere counts once it has started. */
        internal fun newUploads(feed: List<VideoItem>, since: Long, now: Long = System.currentTimeMillis()): List<VideoItem> =
            feed.filter { val t = it.uploadedAt ?: 0; t > since && t <= now }.sortedBy { it.uploadedAt }.takeLast(5)
    }
}

class BellWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as StreamTubeApp).container
        c.bells.adopt()
        c.bells.check()
        runCatching { c.updater.lookQuietly() }.onFailure { if (it is CancellationException) throw it }
        return if (c.bells.allFailed && runAttemptCount < 3) Result.retry() else Result.success()
    }
}
