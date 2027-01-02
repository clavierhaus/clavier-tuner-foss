package at.clavierhaus.claviertuner.app

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import at.clavierhaus.claviertuner.i18n.Strings
import at.clavierhaus.claviertuner.settings.OctaveType
import at.clavierhaus.claviertuner.settings.TunerSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The six-point stretch has to be seen (Peter, 9 Nov 2026: "It is as it was, bass, midrange and treble ... it must be
 * obvious for a tuner"): with it on, the window behind the info line shows its six places instead of the three regions.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StretchPlacesTest {
    @get:Rule val rule = createComposeRule()
    private val places = listOf("A0", "A2", "A3–A4", "F5", "A6", "C8")
    private val base = TunerSettings(lowestKeyMidi = 21)

    private fun shows(text: String, substring: Boolean = false) = rule.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()

    @Test fun withSixPointsOnTheWindowShowsThePlaces() {
        Strings.use("en")
        rule.setContent { TuningInfoDialog(base.withSixPoints(true), {}, {}) }
        rule.waitForIdle()
        for (p in places) assertTrue("the place $p is on the screen", shows(p))
        assertFalse("the regions have made way", shows("Bass"))
    }

    @Test fun withSixPointsOffTheWindowShowsTheRegions() {
        Strings.use("en")
        rule.setContent { TuningInfoDialog(base, {}, {}) }
        rule.waitForIdle()
        assertTrue(shows("Bass")); assertTrue(shows("Midrange")); assertTrue(shows("Treble"))
        assertFalse(shows("A2"))
    }

    @Test fun aNotesRegionOpensThePageItIsSetOn() {
        assertEquals(listOf(1, 2, 3), (0..2).map { stretchPageOf(it, base) })
        assertEquals(listOf(1, 1, 1), (0..2).map { stretchPageOf(it, base.withSixPoints(true)) })
    }

    /**
     * The window suggests no octave type for the bass and offers none to take (28 Dec 2026). Until that day it said what the
     * sampling suggested, with Use beside it; the suggestion named 10:5 on every piano measured and left the screens
     * (OctaveSuggestion's own note). The bass's type is the tuner's alone: chosen at its place, or by his switch "Bass on
     * 10:5" (2 Jan 2027, below), which says nothing of the sampling.
     */
    @Test fun theWindowSuggestsNoOctaveTypeForTheBass() {
        Strings.use("en")
        rule.setContent { TuningInfoDialog(base.withSixPoints(true), {}, {}) }
        rule.waitForIdle()
        assertFalse(shows("Suggest", substring = true))
        assertFalse(shows("suggest", substring = true))
        assertFalse(shows("Use 10:5"))
    }

    /**
     * The switch "Bass on 10:5" (Peter, 2 Jan 2027) stands in the window beside the six points', named by what it does, and
     * off. Turned on it puts the bass's end and A2 on 10:5; turned off they are back on 6:3 and nothing else has moved.
     * Without the switch the window has one switch, and this fails at the count.
     */
    @Test fun theBassSwitchIsOffUntilTurnedOnAndSetsTheBassAlone() {
        Strings.use("en")
        val six = base.withSixPoints(true)
        val s = mutableStateOf(six)
        rule.setContent { TuningInfoDialog(s.value, { change -> s.value = change(s.value) }, {}) }
        rule.waitForIdle()
        assertTrue("the switch is on the screen under its name", shows("Bass on 10:5 (grands over 200 cm)"))
        assertFalse("off until the tuner turns it on", s.value.bassOnTenFive)
        // the six points' switch, then the bass's
        rule.onAllNodes(isToggleable()).assertCountEquals(2)
        rule.onAllNodes(isToggleable())[1].performClick()
        rule.waitForIdle()
        assertEquals(OctaveType.O10_5, s.value.octaveBass)
        assertEquals(listOf(OctaveType.O10_5, OctaveType.O2_1, OctaveType.O4_1), s.value.stretchPoints.sortedBy { it.midi }.map { it.type })
        assertEquals(six.copy(octaveBass = s.value.octaveBass, stretchPoints = s.value.stretchPoints), s.value)
        rule.onAllNodes(isToggleable())[1].performClick()
        rule.waitForIdle()
        assertEquals(six, s.value)
    }

    @Test fun theLineOverTheTuningScreenSaysAllSixTypes() {
        Strings.use("en")
        val line = tuningInfoLine(base.withSixPoints(true), 440.0)
        assertTrue(line, line.endsWith("6:3 | 6:3 | 4:2 | 2:1 | 4:1 | 4:1"))
        assertTrue(tuningInfoLine(base, 440.0).endsWith("6:3 | 4:2 | 4:1"))
    }
}
