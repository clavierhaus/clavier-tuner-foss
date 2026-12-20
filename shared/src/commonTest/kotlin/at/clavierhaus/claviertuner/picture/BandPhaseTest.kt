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
     * Each band travels at its partial's beat, on one scale (20 Dec 2026): with A4 half a hertz flat and five bands,
     * A4 travels a tenth of a band height a second and C#7 (partial 5) half of one, five times as fast, and the
     * highest band passes one bar for each of its beats. The rule of 6 Oct (the beat divided by the partial number)
     * made the higher bands travel slower; a bar a beat in every band (17:45 that day) made them all travel alike.
     */
    @Test
    fun aBandTravelsAtItsPartialsBeat() {
        val flatHz = 0.5; val highest = 5
        val travel = (1..highest).map { k -> BandPhase.rate(k, highest, 440.0 * k - flatHz * k, 440.0 * k) / k }   // band heights a second
        for (k in 1..highest) {
            assertEquals(flatHz * k / highest, travel[k - 1], 1e-9, "band $k travels its partial's beat over the highest band, downwards when flat")
            assertEquals(k.toDouble(), travel[k - 1] / travel[0], 1e-9, "band $k travels $k times as fast as band 1")
        }
        assertEquals(flatHz * highest, BandPhase.rate(highest, highest, 2200.0 - flatHz * highest, 2200.0), 1e-9, "the highest band passes a bar a beat")
        assertEquals(1.0, BandPhase.rate(4, 4, 1759.0, 1760.0), 1e-12, "a band alone passes a bar a beat")
        assertEquals(0.0, BandPhase.rate(2, 5, 880.0, 880.0), 0.0, "on its place a band stands still")
        assertTrue(BandPhase.rate(2, 5, 881.0, 880.0) < 0.0, "sharp carries the bars up")
        assertEquals(BandPhase.rate(3, 5, 1319.0, 1320.0) * 0.25, BandPhase.rate(3, 5, 1319.0, 1320.0, pace = 0.25), 1e-12, "the pin's pace slows every band alike")
    }

    /**
     * Far off the bands keep their proportions (Peter's recording of 20 Dec 2026, 17:58: each band met the limit
     * alone, and the higher bands travelled slower, 6.8, 5.0, 3.3, 2.5 and 2.0 band heights a second).
     */
    @Test
    fun farOffTheBandsKeepTheirProportions() {
        val highest = 5
        val rates = (1..highest).associateWith { k -> BandPhase.rate(k, highest, 443.0 * k + 6.8 * k, 443.0 * k) }   // 6.8 Hz sharp at A4
        val drawn = BandPhase.limited(rates)
        assertEquals(BandPhase.MAX_DRAWN_RATE, drawn.values.maxOf { abs(it) }, 1e-9, "the fastest band stands at the limit")
        for (k in 2..highest) {
            assertEquals(k.toDouble(), (drawn[k]!! / k) / (drawn[1]!! / 1), 1e-9, "band $k still travels $k times as fast as band 1")
            assertTrue(abs(drawn[k]!! / k) > abs(drawn[k - 1]!! / (k - 1)), "the higher band is never the slower one")
        }
        val near = mapOf(1 to 0.1, 2 to -0.4, 3 to 0.9)
        assertEquals(near, BandPhase.limited(near), "under the limit nothing is changed")
        assertEquals(emptyMap<Int, Double>(), BandPhase.limited(emptyMap()))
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
