package com.streamtube.app

import com.streamtube.app.player.SmoothPlayback
import org.junit.Assert.*
import org.junit.Test

class SmoothPlaybackTest {
    @Test fun stepsDownOnlyWhenPicturesKeepBeingLeftOut() {
        val s = SmoothPlayback()
        assertFalse("a hiccup", s.dropped(50, 2_000, 30f, 1_000))
        assertFalse("too long ago to belong together", s.dropped(50, 2_000, 30f, 60_000))
        assertTrue(s.dropped(50, 2_000, 30f, 70_000))
        assertFalse("starts over", s.dropped(50, 2_000, 30f, 71_000))
        s.reset()
        repeat(5) { assertFalse("a few in a minute are not seen", s.dropped(50, 60_000, 60f, it * 1_000L)) }
    }

    /** Half of the pictures gone, twice: nobody chose that, so even a chosen quality gives way. */
    @Test fun aSlideshowIsTold() {
        val s = SmoothPlayback()
        s.dropped(15, 1_000, 60f, 1_000); assertTrue(s.dropped(50, 1_000, 60f, 5_000)); assertFalse("one of them was mild", s.slideshow)
        s.dropped(45, 1_000, 60f, 10_000); assertTrue(s.dropped(50, 1_000, 60f, 15_000)); assertTrue(s.slideshow)
    }

    /** A video that says it plays while its picture, or all of it, stands still. */
    @Test fun aStillPictureIsNoticed() {
        val w = com.streamtube.app.player.StillWatch(); val still = com.streamtube.app.player.StillWatch.Still.entries
        for (t in 0..60) assertNull("it plays", w.look(t * 1_000L, t * 1_000L, t * 24))
        w.reset(); for (t in 0..4) assertNull(w.look(t * 1_000L, t * 1_000L, 7)); assertEquals("the sound goes on", still[0], w.look(5_000, 5_000, 7))
        for (t in 0..60) assertNull("only sound is expected", w.look(100_000 + t * 1_000L, t * 1_000L, -1))
        w.reset(); for (t in 0..5) assertNull(w.look(t * 1_000L, 0, -1)); assertEquals(still[1], w.look(6_000, 0, -1))
    }

    @Test fun threeWaitsInNinetySeconds() {
        val s = SmoothPlayback()
        assertFalse(s.stalled(0)); assertFalse(s.stalled(40_000)); assertFalse(s.stalled(100_000)); assertTrue(s.stalled(120_000))
    }

    /** A quality somebody chose is never taken away, neither from the menu nor from Settings. */
    @Test fun aChosenQualityStays() {
        assertFalse("from the menu", SmoothPlayback.may(2160, 0, byHand = true))
        for (h in listOf(1080, 1440, 2160, 4320)) assertFalse("$h from Settings", SmoothPlayback.may(h, 0, byHand = false))
        assertTrue("Auto", SmoothPlayback.may(0, 0, byHand = false)); assertTrue("one lower still", SmoothPlayback.may(1080, 1080, byHand = false))
    }

    @Test fun neverBelow480() {
        val all = listOf(144, 240, 360, 480, 720, 1080, 2160)
        assertEquals(1080, SmoothPlayback.lower(all, 2160)); assertEquals(480, SmoothPlayback.lower(all, 720)); assertNull(SmoothPlayback.lower(all, 480))
    }

    /** A film's lines are fewer than its name says: 3840 by 1920 is YouTube's 2160p. */
    @org.junit.Test fun qualityIsNamedAsYouTubeDoes() {
        val q = com.streamtube.app.player.DashManifest::quality
        org.junit.Assert.assertEquals(listOf(2160, 2160, 1080, 1080, 1080, 1080, 4320, 0), listOf(q(3840, 1920), q(3840, 1608), q(1920, 800), q(1920, 1080), q(1440, 1080), q(1080, 1920), q(7680, 3840), q(0, 0)))
    }
}
