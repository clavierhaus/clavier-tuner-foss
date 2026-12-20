package at.clavierhaus.claviertuner.measure

import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The other strobes' places (BandPlaces, 31 Oct 2026): the ratio as read since the strike, averaged over the equalizer's window. */
class BandPlacesTest {
    @Test fun nothingIsPlacedUntilBothPartialsWereReadTogether() {
        val p = BandPlaces()
        assertNull(p.ratio(3, 10))
        p.push(10, 3, 0.0, 220.0)
        assertNull(p.ratio(3, 10), "a reading of nothing places nothing")
    }

    @Test fun overTheWholeStrikeTheRatioIsTheMeanOfEveryReading() {
        val p = BandPlaces()
        p.push(1, 3, 3.0, 1.0); p.push(2, 3, 3.3, 1.0); p.push(50, 3, 3.6, 1.0)
        assertEquals(3.3, p.ratio(3, 50)!!, 1e-12)
    }

    @Test fun aShortWindowForgetsTheOlderReadingsButNeverTheLast() {
        val p = BandPlaces(windowHops = 10)
        p.push(1, 3, 3.0, 1.0); p.push(20, 3, 3.6, 1.0)
        assertEquals(3.6, p.ratio(3, 20)!!, 1e-12)
        assertEquals(3.6, p.ratio(3, 500)!!, 1e-12, "the last reading stands until the next strike clears it")
        p.clear(); assertNull(p.ratio(3, 500))
    }

    /**
     * What the picture draws against is the engine's place for a partial read now, not the place its reader listens
     * at (20 Dec 2026): a partial the strike puts half a cent under the predicted place stands still while the string
     * is on its target, and against the predicted place it would pass a bar every four seconds.
     */
    @Test
    fun thePictureStandsOnTheEnginesPlaces() {
        val listenedAt = mapOf(1 to 440.0, 2 to 880.6, 3 to 1321.9)
        val read2 = 880.6 * 2.0.pow(-0.5 / 1200.0)
        val live = listOf(LivePartial(1, 440.0, 0.0, 1.0), LivePartial(2, read2, 0.0, 0.5))
        val places = LivePartial.places(listenedAt, live)
        assertEquals(read2, places[2]!!, 1e-9, "the strike's place, where the prediction said 880.6")
        assertEquals(0.0, at.clavierhaus.claviertuner.picture.BandPhase.rate(read2, places[2]!!), 1e-9, "the band stands still")
        assertTrue(kotlin.math.abs(at.clavierhaus.claviertuner.picture.BandPhase.rate(read2, listenedAt[2]!!)) > 0.2, "against the prediction it moved")
        assertEquals(1321.9, places[3]!!, 1e-9, "not read: where its reader listens, drawing nothing")
        assertEquals(2.0, 1200.0 * kotlin.math.log2(LivePartial(4, 1770.0, 2.0, 0.3).let { it.hz / it.placeHz }), 1e-9, "two cents sharp: the place is two cents under the reading")
    }
}
