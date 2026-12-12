package at.clavierhaus.claviertuner.tuning

import at.clavierhaus.claviertuner.settings.TunerSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The engine's default rule for the two bars is the rule they came with on 16 Nov 2026, so that an edition that hands in
 * none, and the engine's own tests, see the bars as before (OctaveRule.Default): from C#6 up, every key's target from the
 * key below, the screen going to any key struck, no place without bars.
 */
class OctaveBarsTest {
    @Test
    fun theDefaultRuleIsTheBarsOf16November() {
        val d = OctaveRule.Default
        assertFalse(d.on(84), "C6 has the strobe under the default")
        assertTrue(d.on(85), "C#6 is the first key of the bars")
        assertTrue(d.on(108))
        assertTrue(d.referenced(85) && d.referenced(108), "every key of the bars takes its target from the key below")
        assertEquals(60, d.follow(60), "the screen goes to the key struck")
        assertFalse(d.placeOnly(60))
        val on = TunerSettings(octaveBars = true)
        assertTrue(OctaveBars.on(on, 85))
        assertFalse(OctaveBars.on(on.copy(octaveBars = false), 85), "switched off, no bars")
    }
}
