package at.clavierhaus.claviertuner.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import at.clavierhaus.claviertuner.Brand
import at.clavierhaus.claviertuner.ui.TextBlock
import at.clavierhaus.claviertuner.i18n.K
import at.clavierhaus.claviertuner.i18n.noteName
import at.clavierhaus.claviertuner.i18n.t
import at.clavierhaus.claviertuner.settings.OctaveType
import at.clavierhaus.claviertuner.settings.StretchPoint
import at.clavierhaus.claviertuner.settings.TunerSettings
import at.clavierhaus.claviertuner.ui.Choices
import at.clavierhaus.claviertuner.ui.DejaVuSerif
import at.clavierhaus.claviertuner.ui.Stepper
import at.clavierhaus.claviertuner.ui.SwitchRow
import at.clavierhaus.claviertuner.ui.formatHz
import at.clavierhaus.claviertuner.ui.num

/*
 * The tuning's own settings, at a glance and one tap away (Peter, 23 Oct 2026): a line between the
 * gear and the name says what this tuning is tuned to -- A4, the temperament octave, the octave type
 * of the bass, the middle and the treble -- and a tap on it opens a window with exactly the settings
 * a tuner may want to change while tuning: each region's octave type and width, and the temperament
 * octave. Everything else stays in Settings. It shows the settings in force and holds none of its own.
 */

/** "A4 = 443,0 Hz · gleichstufig A3–A4 · Oktaven 6:3 | 4:2 | 4:2": bass, middle, treble, low to high. */
fun tuningInfoLine(s: TunerSettings, a4Hz: Double): String =
    t(K.tuning_info, formatHz(a4Hz), noteName(s.temperamentLowMidi) + "–" + noteName(s.temperamentHighMidi),
        (listOf(s.octaveBass) + s.stretchPoints.filter { it.midi < s.temperamentLowMidi }.sortedBy { it.midi }.map { it.type } + s.octaveMiddle +
            s.stretchPoints.filter { it.midi > s.temperamentHighMidi }.sortedBy { it.midi }.map { it.type } + s.octaveTreble).joinToString(" | ") { it.label })

/**
 * The window behind the line. [onChange] changes the settings in force; [onClose] closes it. From 10 Nov until 28 Dec 2026
 * its title's row said which octave type the sampling suggested for the bass, with a chip to take it; it names none since
 * (Peter, 28 Dec 2026, of 10:5 suggested on a small upright: "also stimmt unsere Bemessungsgrundlage nicht";
 * OctaveSuggestion's own note says what was measured). Since 2 Jan 2027 the switch "Bass on 10:5" stands beside the six
 * points' ([BassTenFiveRow]): the tuner's, off until he turns it on, and nothing the sampling says.
 */
@Composable
fun TuningInfoDialog(
    s: TunerSettings,
    onChange: ((TunerSettings) -> TunerSettings) -> Unit,
    onClose: () -> Unit,
    onStep: ((Int) -> Unit)? = null,
) {
    // the widest region's choices lay out the heading's column; each region offers its own (30 Oct 2026)
    val octaves = widestOctaves
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.92f).background(Color(Brand.NEAR_BLACK), RoundedCornerShape(10.dp)).padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t(K.tuning_infoTitle), color = Color(Brand.WHITE), fontSize = 18.sp)
                Spacer(Modifier.width(16.dp))
                Spacer(Modifier.weight(1f))
                Chip(t(K.app_done), selected = true, enabled = true, onClick = onClose)
            }
            // the way back, here where the sampling has just ended, until a note has been tuned (Peter, 9 Nov 2026)
            if (onStep != null) { Spacer(Modifier.height(4.dp)); StepLine(3, onStep, Modifier.fillMaxWidth(0.6f)) }
            Spacer(Modifier.height(8.dp))
            // what this window is for, said once (Peter, 9 Nov 2026: every step before tuning has its instruction). The
            // switch for a grand of 210 cm or longer stood here until that day: the sampling is the piano's measure
            TextBlock(listOf(t(K.tuning_infoOrders)), Modifier.fillMaxWidth(), size = 14.sp, color = Color(Brand.WHITE_MUTED))
            Spacer(Modifier.height(4.dp))
            // the two switches share one row, so the window is no taller than it was: at its fullest, with the way back and
            // the six places in it, it has to fit the smallest phone (LayoutCheckTest's "info six")
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    SwitchRow(t(K.settings_sixPoints), s.hasPlaces, info = t(K.settings_note_sixPoints)) { on -> onChange { it.withSixPoints(on) } }
                }
                BassTenFiveRow(s, onChange, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            // with the six points on, the six places themselves stand here, where the three regions stood (Peter, 9 Nov
            // 2026: "it must be obvious for a tuner"): a switch alone left the table looking as it had
            if (s.hasPlaces) StretchPlaces(s, onChange) else {
            // a table: the columns say "octave type" and "width" once, each region is a row of its name
            // and its two controls (24 Oct 2026: the name of the width, said three times, left the width
            // itself no room, and "schwebungsfrei" was cut)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                // each heading stands over its column at that column's own width: the control is laid out
                // unseen beneath it and takes the width, so heading and column cannot drift apart
                Box(contentAlignment = Alignment.Center) {
                    Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Choices(octaves.map { it.label }, -1) {} }
                    Text(t(K.settings_octaveType), color = Color(Brand.WHITE_MUTED), fontFamily = DejaVuSerif, fontSize = 13.sp, softWrap = false)
                }
                Spacer(Modifier.width(16.dp))
                Box(contentAlignment = Alignment.Center) {
                    Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Stepper(t(K.settings_beatless), true, true, {}, {}) }
                    Text(t(K.settings_octaveWidth), color = Color(Brand.WHITE_MUTED), fontFamily = DejaVuSerif, fontSize = 13.sp, softWrap = false)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                region(t(K.settings_page_bass), TunerSettings.BASS_OCTAVES, s.octaveBass, s.widthBass,
                    { o -> onChange { it.copy(octaveBass = o) } }, { w -> onChange { it.copy(widthBass = w) } })
                region(t(K.settings_page_middle), TunerSettings.MIDDLE_OCTAVES, s.octaveMiddle, s.widthMiddle,
                    { o -> onChange { it.copy(octaveMiddle = o) } }, { w -> onChange { it.copy(widthMiddle = w) } })
                region(t(K.settings_page_treble), TunerSettings.TREBLE_OCTAVES, s.octaveTreble, s.widthTreble,
                    { o -> onChange { it.copy(octaveTreble = o) } }, { w -> onChange { it.copy(widthTreble = w) } })
            }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t(K.settings_temperamentOctave), color = Color(Brand.WHITE), fontFamily = DejaVuSerif, fontSize = 15.sp, softWrap = false)
                Spacer(Modifier.width(16.dp))
                Stepper(
                    noteName(s.temperamentLowMidi) + "–" + noteName(s.temperamentHighMidi),
                    canDecrease = s.temperamentLowMidi > TunerSettings.MIN_TEMPERAMENT_LOW,
                    canIncrease = s.temperamentLowMidi < TunerSettings.MAX_TEMPERAMENT_LOW,
                    onDecrease = { onChange { it.copy(temperamentLowMidi = it.temperamentLowMidi - 1) } },
                    onIncrease = { onChange { it.copy(temperamentLowMidi = it.temperamentLowMidi + 1) } },
                )
            }
        }
    }
}

/**
 * The switch "Bass on 10:5 (grands over 200 cm)", wherever the octave types are set: this window, the octave types in the
 * tuning screen's work, and Settings › Stretch (Peter, 2 Jan 2027, 09:42: "sollten 6:3 als default im Bass wählen, aber
 * vielleicht wieder den Switch mit Flügel >200cm aund 10:5 als Empfehlung dafür angeben"; 09:47, to the switch as it
 * stands here: "Ja"). It shows [TunerSettings.bassOnTenFive] and sets [TunerSettings.withBassOnTenFive]: the bass's octave
 * type seen another way, with no state of its own, so the type chosen at the bass's place and this switch cannot say two
 * things.
 *
 * It is named by what it does, and says whom it is for in its name: the switch "Grand 210 cm or longer" of 31 Oct 2026 left
 * on 9 Nov because a tester read its line as the app's idea of his upright. Off until the tuner turns it on; no window
 * opens with it by itself, and the sampling changes nothing. What it says is Peter's experience on grands of that length,
 * which no measurement we hold contradicts; it is not read from the strings.
 */
@Composable
fun BassTenFiveRow(s: TunerSettings, onChange: ((TunerSettings) -> TunerSettings) -> Unit, modifier: Modifier = Modifier) {
    // one child of its parent, the row and the line under it together: a column that spaces its children leaves them whole
    Column(modifier) {
        SwitchRow(t(K.settings_bassTenFive), s.bassOnTenFive, info = t(K.settings_note_bassTenFive)) { on -> onChange { it.withBassOnTenFive(on) } }
    }
}

@Composable
private fun region(
    name: String, octaves: List<OctaveType>, type: OctaveType, width: Double,
    onType: (OctaveType) -> Unit, onWidth: (Double) -> Unit,
) {
    // one row a region, low to high: its name, its octave type, its width
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = Color(Brand.WHITE), fontFamily = DejaVuSerif, fontSize = 15.sp, softWrap = false)
        // the regions offer different choices (30 Oct 2026): each sits in a box as wide as the widest row's, unseen
        // beneath, so that the width column stands straight
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Choices(widestOctaves.map { it.label }, -1) {} }
            Choices(octaves.map { it.label }, octaves.indexOf(type)) { onType(octaves[it]) }
        }
        Spacer(Modifier.width(16.dp))
        Stepper(
            widthLabel(width),
            canDecrease = width > TunerSettings.MIN_WIDTH_CENTS,
            canIncrease = width < TunerSettings.MAX_WIDTH_CENTS,
            onDecrease = { onWidth(tenths(maxOf(TunerSettings.MIN_WIDTH_CENTS, width - WIDTH_STEP))) },
            onIncrease = { onWidth(tenths(minOf(TunerSettings.MAX_WIDTH_CENTS, width + WIDTH_STEP))) },
        )
    }
}

/**
 * The six places of the six-point stretch, low to high, each with its octave type and extra stretch: the bass side and
 * the temperament octave on the left, the treble on the right. The same table in the window behind the info line and in
 * Settings, so there is one picture of them; [onChange] says which settings it changes.
 */
@Composable
fun StretchPlaces(s: TunerSettings, onChange: ((TunerSettings) -> TunerSettings) -> Unit) {
    val bass = TunerSettings.BASS_OCTAVES
    val treble = TunerSettings.TREBLE_OCTAVES
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            placesHeading(bass)
            place(noteName(s.lowestKeyMidi), bass, bass, s.octaveBass, s.widthBassFar ?: s.widthBass,
                { o -> onChange { it.copy(octaveBass = o) } }, { w -> onChange { it.copy(widthBassFar = w) } })
            s.stretchPoints.filter { it.midi < s.temperamentLowMidi }.sortedBy { it.midi }.forEach { pointRow(it, bass, onChange) }
            place(noteName(s.temperamentLowMidi) + "–" + noteName(s.temperamentHighMidi), TunerSettings.MIDDLE_OCTAVES, bass, s.octaveMiddle, s.widthMiddle,
                { o -> onChange { it.copy(octaveMiddle = o) } }, { w -> onChange { it.copy(widthMiddle = w) } })
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            placesHeading(treble)
            s.stretchPoints.filter { it.midi > s.temperamentHighMidi }.sortedBy { it.midi }.forEach { pointRow(it, treble, onChange) }
            place("C8", treble, treble, s.octaveTreble, s.widthTrebleFar ?: s.widthTreble,
                { o -> onChange { it.copy(octaveTreble = o) } }, { w -> onChange { it.copy(widthTrebleFar = w) } })
        }
    }
}

@Composable
private fun pointRow(p: StretchPoint, offered: List<OctaveType>, onChange: ((TunerSettings) -> TunerSettings) -> Unit) {
    place(noteName(p.midi), offered, offered, p.type, p.widthCents,
        { o -> onChange { it.withPoint(p.copy(type = o)) } }, { w -> onChange { it.withPoint(p.copy(widthCents = w)) } })
}

/** The narrow stepper's width in the six places: room for "+3.5 c" and "−10.5 c". */
private val PLACE_VALUE = 58.dp

@Composable
private fun placesHeading(column: List<OctaveType>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Choices(column.map { it.label }, -1) {} }
            Text(t(K.settings_octaveType), color = Color(Brand.WHITE_MUTED), fontFamily = DejaVuSerif, fontSize = 13.sp, softWrap = false)
        }
        Spacer(Modifier.width(8.dp))
        // the heading 48 dp high where the stepper alone is lower: two lines of it at text x1.3 did not fit the stepper's own height
        // (layout check, 25 Nov 2026: "Zusätzliche Spreizung" cut at 829 x 392, 890 x 406 and 1280 x 800)
        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Stepper("+3.5 c", true, true, {}, {}, valueMin = PLACE_VALUE) }
            // over the stepper's width, on two lines where one does not hold it ("Zusätzliche Spreizung", text x1.3, 25 Nov 2026)
            TextBlock(listOf(t(K.settings_octaveWidth)), Modifier.matchParentSize(), size = 13.sp, minSize = 10.sp,
                color = Color(Brand.WHITE_MUTED), align = TextAlign.Center, gap = 0.dp)
        }
    }
}

/** One place: its key, its octave type, its extra stretch. Nought is written as nought here: "none (pure)" is too wide for half a window. */
@Composable
private fun place(
    name: String, octaves: List<OctaveType>, column: List<OctaveType>, type: OctaveType, width: Double,
    onType: (OctaveType) -> Unit, onWidth: (Double) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = Color(Brand.WHITE), fontFamily = DejaVuSerif, fontSize = 15.sp, softWrap = false)
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Choices(column.map { it.label }, -1) {} }
            Choices(octaves.map { it.label }, octaves.indexOf(type)) { onType(octaves[it]) }
        }
        Spacer(Modifier.width(8.dp))
        // as wide as the heading's, laid out unseen beneath it, so that "0 c" leaves the column of octave types straight
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Stepper("+3.5 c", true, true, {}, {}, valueMin = PLACE_VALUE) }
            Stepper(
                if (width == 0.0) "0 c" else widthLabel(width),
                canDecrease = width > TunerSettings.MIN_WIDTH_CENTS,
                canIncrease = width < TunerSettings.MAX_WIDTH_CENTS,
                onDecrease = { onWidth(tenths(maxOf(TunerSettings.MIN_WIDTH_CENTS, width - WIDTH_STEP))) },
                onIncrease = { onWidth(tenths(minOf(TunerSettings.MAX_WIDTH_CENTS, width + WIDTH_STEP))) },
                valueMin = PLACE_VALUE,
            )
        }
    }
}

/** The region whose octave-type choices lay out widest; the info window's column is as wide as they are. */
private val widestOctaves: List<OctaveType> = listOf(TunerSettings.BASS_OCTAVES, TunerSettings.MIDDLE_OCTAVES, TunerSettings.TREBLE_OCTAVES)
    .maxBy { o -> o.sumOf { it.label.length + 2 } }

/** A width as the tuner reads it: none, so many cents wide, or so many narrow (signed since 8 Nov 2026). */
fun widthLabel(width: Double): String = when {
    width == 0.0 -> t(K.settings_beatless)
    width > 0.0 -> t(K.settings_cWide, num(width, 1))
    else -> t(K.settings_cNarrow, num(-width, 1))
}

private fun tenths(x: Double) = kotlin.math.round(x * 10) / 10
private const val WIDTH_STEP = 0.5
