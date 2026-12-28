package at.clavierhaus.claviertuner.app

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import at.clavierhaus.claviertuner.i18n.Strings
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
     * The window names no octave type for the bass and offers none to take (28 Dec 2026). Until that day it said what the
     * sampling suggested, with Use beside it; the suggestion named 10:5 on every piano measured and left the screens
     * (OctaveSuggestion's own note). The bass's type is the tuner's alone, chosen at its place.
     */
    @Test fun theWindowSuggestsNoOctaveTypeForTheBass() {
        Strings.use("en")
        rule.setContent { TuningInfoDialog(base.withSixPoints(true), {}, {}) }
        rule.waitForIdle()
        assertFalse(shows("Suggest", substring = true))
        assertFalse(shows("suggest", substring = true))
        assertFalse(shows("Use 10:5"))
    }

    @Test fun theLineOverTheTuningScreenSaysAllSixTypes() {
        Strings.use("en")
        val line = tuningInfoLine(base.withSixPoints(true), 440.0)
        assertTrue(line, line.endsWith("6:3 | 6:3 | 4:2 | 2:1 | 4:1 | 4:1"))
        assertTrue(tuningInfoLine(base, 440.0).endsWith("6:3 | 4:2 | 4:1"))
    }
}
