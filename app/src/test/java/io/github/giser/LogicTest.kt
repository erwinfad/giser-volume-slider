package io.github.giser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun positionCoversWholeEdge() {
        assertEquals(Span(0, 600), stripSpan(2000, 30, 0, 0, 20))
        assertEquals(Span(700, 600), stripSpan(2000, 30, 50, 0, 20))
        assertEquals(Span(1400, 600), stripSpan(2000, 30, 100, 0, 20))
    }

    @Test fun neverTouchesKeyboard() {
        for (len in 10..80 step 5) for (pos in 0..100 step 5) for (ime in 0..1900 step 100) {
            val s = stripSpan(2000, len, pos, ime, 20)
            val limit = if (ime > 0) 2000 - ime - 20 else 2000
            assertTrue("$len $pos $ime $s", s.top >= 0 && s.height > 0 && s.top + s.height <= limit)
        }
    }

    @Test fun stepsKeepRemainder() {
        val c = StepCounter(10f)
        assertEquals(0, c.add(6f)); assertEquals(1, c.add(6f)); assertEquals(-1, c.add(-13f))
    }

    @Test fun brightnessStaysReadableAndRoundTrips() {
        assertEquals(Brightness.MIN, Brightness.toValue(-1f))
        assertEquals(Brightness.MAX, Brightness.toValue(2f))
        for (v in Brightness.MIN..Brightness.MAX) assertEquals(v, Brightness.toValue(Brightness.toFraction(v)))
        // Setengah bar harus jauh di bawah setengah nilai: bagian redup lebih halus.
        assertTrue(Brightness.toValue(0.5f) < 80)
    }

    @Test fun guardStopsLoop() {
        val now = 1_000_000_000L
        assertTrue(RestartGuard.allowed(List(4) { now - it }, now))
        assertFalse(RestartGuard.allowed(List(5) { now - it }, now))
        assertTrue(RestartGuard.allowed(List(5) { now - RestartGuard.WINDOW_MS - it }, now))
    }

    @Test fun vibrationRisesWithinAndroidRange() {
        val a = (5..100 step 5).map(::vibrationAmplitude)
        assertEquals(a.sorted().distinct(), a)
        assertTrue(a.first() >= 30 && a.last() == 255)
    }

    @Test fun summaryMatchesSettings() {
        assertEquals("Tahan 150 ms, terasa getar, lalu geser untuk mengatur.", touchSummary(150, 40))
        assertEquals("Mulai geser, bar muncul, lalu geser untuk mengatur.", touchSummary(0, 0))
    }
}
