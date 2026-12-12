package at.clavierhaus.claviertuner.tuning

import at.clavierhaus.claviertuner.settings.TunerSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Where the two bars stand and which keys the key an octave below sets the target of (OctaveBars; Peter, 12 Dec 2026,
 * 14:44: "catch every note from C5 to D6 for the left reference bar"; asked, the keys C6 to D7, and from D#7 up the bars
 * kept but "the note is not registered as a reference note").
 *
 * On the code before that day the first fails at C6 (the bars began at C#6) and the second does not compile: no key's
 * reference was limited.
 */
class OctaveBarsTest {
    private val c6 = 84
    private val d7 = 98

    @Test
    fun theBarsStartAtC6AndHoldToTheTop() {
        val on = TunerSettings(octaveBars = true)
        assertFalse(OctaveBars.on(on, c6 - 1), "B5 keeps the strobe")
        assertTrue(OctaveBars.on(on, c6), "C6 is the first key of the bars")
        assertTrue(OctaveBars.on(on, d7 + 1), "D#7 keeps the bars: no return to the strobe")
        assertTrue(OctaveBars.on(on, 108), "C8 keeps the bars")
        assertFalse(OctaveBars.on(on.copy(octaveBars = false), c6), "switched off, C6 is the strobe's")
        assertEquals(72, OctaveBars.refOf(c6), "C6's left bar is C5")
    }

    @Test
    fun theKeyBelowSetsTheTargetFromC6ToD7Only() {
        assertFalse(OctaveBars.referenced(c6 - 1), "below the bars nothing is set from the key below")
        assertTrue(OctaveBars.referenced(c6), "C6 from C5")
        assertTrue(OctaveBars.referenced(d7), "D7 from D6, the last")
        assertFalse(OctaveBars.referenced(d7 + 1), "D#7: D#6 drawn to compare only")
        assertFalse(OctaveBars.referenced(108), "C8: C7 drawn to compare only")
    }
}
