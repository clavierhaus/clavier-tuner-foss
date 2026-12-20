package at.clavierhaus.claviertuner.picture

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BandPhaseTest {
    private val clockAlreadyOldMs = 3_600_000L   // an hour of frames before the tuner looked

    /** A steady rate advances by rate x dt per frame, whatever the clock already stands at. */
    @Test
    fun steadyRateAdvancesByRateTimesDt() {
        val p = BandPhase()
        var t = clockAlreadyOldMs
        p.advance(t, mapOf(1 to 0.8))
        var last = 0.0
        repeat(10) {
            t += 100
            val now = p.advance(t, mapOf(1 to 0.8))[1]!!
            val step = (now - last + 1.0) % 1.0
            assertTrue(abs(step - 0.08) < 1e-9, "a tenth of a second at 0.8 Hz is 0.08 of a period, got $step")
            last = now
        }
    }

    /**
     * The fault the bench read found. A whisper in the reading must move the
     * pattern by a whisper, not by the age of the clock: 0.001 Hz over 16 ms is
     * 16 millionths of a period, while rate x absolute-time would move it 3.6
     * whole periods and land the band anywhere.
     */
    @Test
    fun aWhisperInTheRateDoesNotTeleportThePattern() {
        val p = BandPhase()
        var t = clockAlreadyOldMs
        p.advance(t, mapOf(1 to 0.800))
        t += 16
        val before = p.advance(t, mapOf(1 to 0.800))[1]!!
        t += 16
        val after = p.advance(t, mapOf(1 to 0.801))[1]!!
        val step = (after - before + 1.0) % 1.0
        assertTrue(step < 0.02, "one frame at 0.801 Hz moves 0.0128 of a period; moved $step")
    }

    /**
     * A string 60 Hz off at 60 frames a second turned the band one whole period per frame, and on the screen it stood
     * still (the 225's E7 stood 60.6 Hz below its target on 9 Nov 2026). However far off the string, the band goes on
     * moving, and the way the string lies.
     */
    @Test
    fun aStringFarOffKeepsTheBandMovingTheWayTheStringLies() {
        for (rate in listOf(60.0, -60.0, 120.0, -120.0, 45.0, -45.0, 30.0, -30.0, 24.0)) {
            val p = BandPhase()
            val start = clockAlreadyOldMs
            var last = p.advance(start, mapOf(1 to rate))[1]!!
            for (frame in 1..60) {
                val now = p.advance(start + frame * 1000L / 60, mapOf(1 to rate))[1]!!
                var step = now - last
                if (step > 0.5) step -= 1.0
                if (step < -0.5) step += 1.0
                assertTrue(step * rate > 0 && abs(step) > 0.05, "at $rate Hz frame $frame moved $step of a period")
                last = now
            }
        }
    }

    /** Below the limit the band's speed is the beat, untouched. */
    @Test
    fun aBeatTheEyeCanFollowIsDrawnAsItIs() {
        val p = BandPhase()
        val a = p.advance(clockAlreadyOldMs, mapOf(1 to 9.0))[1]!!
        val b = p.advance(clockAlreadyOldMs + 20, mapOf(1 to 9.0))[1]!!
        assertEquals(0.18, b - a, 1e-9)
    }

    /** Where the window Mistral measured should have stood still: no target difference, no motion. */
    @Test
    fun zeroRateHoldsStill() {
        val p = BandPhase()
        var t = clockAlreadyOldMs
        p.advance(t, mapOf(1 to 0.8))
        repeat(5) { t += 333; p.advance(t, mapOf(1 to 0.8)) }
        val parked = p.advance(t, mapOf(1 to 0.0))[1]!!
        repeat(8) {
            t += 333
            assertEquals(parked, p.advance(t, mapOf(1 to 0.0))[1]!!, 1e-12, "a band at rest moved")
        }
    }

    /** A band that leaves the set does not return holding where it stood. */
    @Test
    fun aBandThatLeavesIsForgotten() {
        val p = BandPhase()
        var t = clockAlreadyOldMs
        p.advance(t, mapOf(1 to 0.5, 3 to 0.5))
        t += 1000
        val moved = p.advance(t, mapOf(1 to 0.5, 3 to 0.5))[3]!!
        assertTrue(moved > 0.4, "band 3 should have advanced half a period, stands at $moved")
        t += 16; p.advance(t, mapOf(1 to 0.5))
        t += 16
        // readmitted at nothing-carried-over plus this frame's own advance, not at where it stood
        assertEquals(0.008, p.advance(t, mapOf(1 to 0.5, 3 to 0.5))[3]!!, 1e-9)
    }

    /**
     * One bar passing is one beat of its partial (20 Dec 2026): on A4 half a hertz flat the bars of A4 pass every two
     * seconds and those of A5 once a second, and so on up, each band at its own partial's beat and all the same way.
     * The rule of 6 Oct (the beat divided by the partial number) gave half a bar a second in every band, and the one
     * tried on 19 Dec (times the partial number) 12.5 a second at C#7 (partial 5): neither is the beat.
     */
    @Test
    fun aBarPassesForEveryBeatOfItsPartial() {
        val flatHz = 0.5
        for (k in 1..5) {
            val place = 440.0 * k
            val r = BandPhase.rate(place - flatHz * k, place)
            assertEquals(flatHz * k, r, 1e-9, "band $k passes its partial's beat in bars a second, downwards when flat")
            assertTrue(abs(r - flatHz) > 0.4 || k == 1, "not the rule of 6 Oct, the same bars a second in every band")
            assertTrue(abs(r - flatHz * k * k) > 0.4 || k == 1, "not the rule of 19 Dec, the beat times the partial number")
        }
        assertEquals(0.0, BandPhase.rate(880.0, 880.0), 0.0, "on its place a band stands still")
        assertEquals(-1.0, BandPhase.rate(881.0, 880.0), 1e-12, "sharp carries the bars up")
        assertEquals(-0.25, BandPhase.rate(881.0, 880.0, pace = 0.25), 1e-12, "the pin's pace slows every band alike")
    }

    /** A bar is one size in every band on screen, and in the highest band it takes the share of the spacing it always took. */
    @Test
    fun barsAreOneSizeAndFitTheHighestBand() {
        for (highest in 1..16) {
            val bar = BandPhase.barShare(highest)
            for (k in 1..highest) assertTrue(bar <= BandPhase.BAR_SHARE / k + 1e-12, "a bar never fills band $k's spacing of 1/$k")
            assertEquals(BandPhase.BAR_SHARE, bar * highest, 1e-12, "band $highest alone looks as it did")
        }
    }
}
