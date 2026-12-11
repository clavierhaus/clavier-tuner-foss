package at.clavierhaus.claviertuner.app

import at.clavierhaus.claviertuner.i18n.noteName
import at.clavierhaus.claviertuner.ui.formatHz
import at.clavierhaus.claviertuner.i18n.t
import at.clavierhaus.claviertuner.i18n.K
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import at.clavierhaus.claviertuner.Brand
import at.clavierhaus.claviertuner.TuningController
import at.clavierhaus.claviertuner.settings.TunerSettings
import at.clavierhaus.claviertuner.tuning.Notes
import at.clavierhaus.claviertuner.tuning.TuningSession
import at.clavierhaus.claviertuner.ui.AcceptButton
import at.clavierhaus.claviertuner.ui.CornerBand
import at.clavierhaus.claviertuner.ui.ProbeButton
import at.clavierhaus.claviertuner.ui.PartialChips
import at.clavierhaus.claviertuner.ui.TuningPictureView
import at.clavierhaus.claviertuner.picture.TuningPicture
import at.clavierhaus.claviertuner.ui.DejaVuSerif
import at.clavierhaus.claviertuner.ui.DoneButton
import at.clavierhaus.claviertuner.ui.FitText
import at.clavierhaus.claviertuner.ui.TextBlock
import at.clavierhaus.claviertuner.ui.LINE
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import at.clavierhaus.claviertuner.ui.SamplingKeyboard
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/*
 * The sampling page (Peter, 4 Oct 2026): the start of a tuning has one
 * function — set this piano's A4, which is defined here and nowhere else
 * (the string's live reading to the tenth, with no reference to colour it;
 * once set, the reference itself, movable by a tenth, with the string as one
 * bell against it), define the temperament octave (A3–A4 by
 * default), and sample notes across the whole keyboard so the engine has the
 * piano's inharmonicity to compute the stretch from. No spectrum, no
 * partials to tap. Left, "Piano Sampling" and the short orders; right, A4,
 * the temperament, the key caught from the last strike with its Undo and its
 * Accept, the count and Done; along the bottom the piano's keyboard, every
 * sampled key green.
 *
 * Two screens, one file (Peter, 7 Oct 2026, 09:23: "this initial screen
 * serves only one purpose"). Before the session the page is the A4 screen:
 * the pitch chooser, the temperament, the picture of the string against the
 * pitch chosen, Done, and since 9 Nov 2026 the orders on the left; no keyboard.
 * From Done on it is the sampling page described above.
 *
 * The right side is the only interactive area (Peter, 5 Oct 2026). The
 * keyboard indicates the key and shows the progress and takes no touch: a key
 * is 17 dp wide on a 891 dp screen, so a tap on it could not be aimed, and
 * what it used to offer — a sample out of the sampling, or struck anew — is
 * the Undo button beside the caught key and striking that key again.
 */
@Composable
internal fun SamplingPage(
    controller: TuningController,
    view: TuningController.TuningView?,
    /**
     * The one picture, built by the hub for every state of the screen: before the session A4's
     * first partial against the pitch chosen; from the session on the engine's reading of the note
     * on screen, its partials placed from the measured B and its false beats claimed by the tally.
     * Until 6 Oct 2026 this page built a frame of its own here -- a synthetic partial 1 with the
     * false set hardcoded empty -- and could never show a false beat (Peter's word for "b").
     */
    picture: TuningPicture,
    /** Moves the temperament octave's low note (C3…A3); null when the app does not offer it. */
    onTemperamentLow: ((Int) -> Unit)?,
    onTemperamentHigh: ((Int) -> Unit)?,
    /** The recording being fed to the engine in place of the microphone, or null; see docs/PROBE.md. */
    feeding: String? = null,
    /** Opens the probe's file picker; null when the app does not offer the probe. */
    onPickRecording: (() -> Unit)? = null,
    /** Back to the microphone. */
    onUseMicrophone: () -> Unit = {},
    /** What an edition asks on the A4 page, under the orders on the left; nothing in the free app (14 Nov 2026). */
    a4Left: (@Composable () -> Unit)? = null,
) {
    val a4 by controller.referenceA4Hz.collectAsState()
    val hiddenA4 by controller.hiddenPartials.collectAsState()
    val audibleA4 by controller.liveAudible.collectAsState()
    val cfg by controller.settings.collectAsState()
    val white = Color(Brand.WHITE); val muted = Color(Brand.WHITE_MUTED); val orange = Color(Brand.ORANGE)
    val sampled = view?.sampled.orEmpty() + (view?.measured.orEmpty() - TuningSession.MIDI_A4)
    val low = cfg.temperamentLowMidi
    // A4 is what sounds: before the session there is nothing else for the hub's reader to be reading,
    // and after it the strike must have been caught as A4 -- the strike of any other key is that key's
    // and is never taken for this pitch (4 Oct 2026, 16:52, where 193.5 Hz stood here). Done and
    // Accept go by this; the picture itself is the hub's and already follows the note on screen.
    // A4 measured from its strike, as a sampled key is: Done opens once it is, and stays open in silence
    // and through the tap on the glass that used to close it (Peter, 24 Oct 2026)
    val a4State by controller.a4Status.collectAsState()

    // a line as tall as its type, not the theme's 24 sp at every size (24 Oct 2026: at the phone's largest
    // text the two lines of a label and its value stood taller than their row)
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.merge(TextStyle(lineHeight = LINE.em))) {
    val high = cfg.temperamentHighMidi
    // one note with − and +, as the temperament's start and end are set
    val stepRow: @Composable (String, Int, Boolean, Boolean, (Int) -> Unit) -> Unit = { label, note, canDown, canUp, set ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(36.dp)) {
            Text(label, color = muted, fontFamily = DejaVuSerif, fontSize = 14.sp, softWrap = false, modifier = Modifier.widthIn(min = 56.dp).padding(end = 4.dp))
            Text("−", color = if (canDown) white else Color(0xFF444444), fontSize = 22.sp, modifier = Modifier.clickable(enabled = canDown) { set(note - 1) }.padding(horizontal = 10.dp))
            Text(noteName(note), color = white, fontFamily = DejaVuSerif, fontSize = 20.sp)
            Text("+", color = if (canUp) white else Color(0xFF444444), fontSize = 22.sp, modifier = Modifier.clickable(enabled = canUp) { set(note + 1) }.padding(horizontal = 10.dp))
        }
    }
    // The temperament on the A4 page, heading its left side (Peter, 15 Nov 2026: "First line: Temperament, next line:
    // Start, below A3 with + and -, below that: End: A4 also with + and -. Default is A3-A4, but some tuners want to start
    // with F3"); the end from A4 to C5, A4 staying inside as the note the tuning is built from.
    val temperamentBlock: @Composable () -> Unit = {
        Column {
            Text(t(K.sampling_temperament), color = white, fontFamily = DejaVuSerif, fontSize = 15.sp, softWrap = false)
            stepRow(t(K.sampling_temperamentStart), low,
                onTemperamentLow != null && low > TunerSettings.MIN_TEMPERAMENT_LOW,
                onTemperamentLow != null && low < TunerSettings.MAX_TEMPERAMENT_LOW) { onTemperamentLow?.invoke(it) }
            stepRow(t(K.sampling_temperamentEnd), high,
                onTemperamentHigh != null && high > TunerSettings.TEMPERAMENT_HIGH,
                onTemperamentHigh != null && high < TunerSettings.MAX_TEMPERAMENT_HIGH) { onTemperamentHigh?.invoke(it) }
        }
    }
    // the sampling page's one row: the temperament as set, its start with − and +, and the probe
    val temperamentRow: @Composable (Boolean) -> Unit = { withProbe ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(36.dp)) {
            Text(t(K.sampling_temperament), color = muted, fontFamily = DejaVuSerif, fontSize = 14.sp, softWrap = false)
            Spacer(Modifier.width(12.dp))
            val canDown = onTemperamentLow != null && low > TunerSettings.MIN_TEMPERAMENT_LOW
            val canUp = onTemperamentLow != null && low < TunerSettings.MAX_TEMPERAMENT_LOW
            Text("−", color = if (canDown) white else Color(0xFF444444), fontSize = 22.sp, modifier = Modifier.clickable(enabled = canDown) { onTemperamentLow?.invoke(low - 1) }.padding(horizontal = 10.dp))
            Text("${noteName(low)}–${noteName(high)}", color = white, fontFamily = DejaVuSerif, fontSize = 20.sp)
            Text("+", color = if (canUp) white else Color(0xFF444444), fontSize = 22.sp, modifier = Modifier.clickable(enabled = canUp) { onTemperamentLow?.invoke(low + 1) }.padding(horizontal = 10.dp))
            // the probe at the row's end, the right side's one interactive area (Peter, 6 Oct 2026)
            if (withProbe && onPickRecording != null) {
                Spacer(Modifier.weight(1f))
                ProbeButton(feeding = feeding, onPick = onPickRecording, onStop = onUseMicrophone)
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // the keyboard's height, a share of the page's (docs/UI.md, law 1): at a fixed 116 dp a small
        // phone's work rows stood below its top edge (24 Oct 2026)
        val keyboardH = maxHeight * KEYBOARD_SHARE
        // The page is one band above the keyboard, and it is given its height rather than left to wrap
        // (Peter's screen recording of 4 Oct 2026, 16:52: the column grew past the pane and Caught with
        // its Accept and Sampled with its Done stood below the screen's edge, where they could not be
        // tapped). The work of the page — what was caught, how many are in — sits at the foot of that
        // band, pushed there by the spacer, so it is on the screen whatever stands above it.
        // Two screens share this file and are told apart by the session (Peter, 7 Oct 2026, 09:23):
        // before it, the page serves one purpose -- A4 set to the pitch the tuner wants -- with its orders on the left since
        // 9 Nov 2026 (until then no title and no orders, and a first-time tuner had nothing to go by), and no keyboard. From
        // Done on it is the sampling page, with its own orders on the left and the range along the bottom.
        val settingA4 = view == null
        Row(Modifier.fillMaxSize().padding(bottom = if (settingA4) 0.dp else keyboardH + 8.dp)) {
            run {
                // ---- left: what this page is for, and the orders, on the A4 screen too (Peter, 9 Nov 2026: every step
                // before tuning has clear instructions on the left; a tester could not tell what to do) ----
                // a share of the width, never a number of dp (docs/UI.md, law 1): at 380 dp the right side
                // was left too little on a small phone, and its buttons broke their words (24 Oct 2026)
                Column(Modifier.weight(if (settingA4) A4_LEFT_SHARE else LEFT_SHARE).fillMaxHeight()) {
                    CornerBand()
                    // on the A4 page the temperament comes first on the left, in the room the strobe gave (Peter, 15 Nov 2026:
                    // "Use the new screen estate to move the temperament setting to the left: First line: Temperament")
                    if (settingA4) temperamentBlock()
                    // the steps' line on the sampling page, where it leads back to A4; on the A4 page it said only what the
                    // orders under it say, and its room is the orders' (Peter, 14 Nov 2026: "The three info buttons are
                    // redundant, because the process is explained in the left box")
                    if (!settingA4) StepLine(2, onStep = { controller.backToA4() }, modifier = Modifier.fillMaxWidth())
                    // the subtitle ("Retrieve the piano's inharmonicity") left on 24 Oct 2026: at the phone's largest
                    // text it took two lines, and the orders, which say what to do, no longer fitted under it
                    Spacer(Modifier.height(6.dp))
                    // the orders: one element, one size of type, wrapping between words (Peter, 24 Oct 2026,
                    // 15:10); until then each line shrank alone to its width and the last fell off the card
                    Box(Modifier.fillMaxWidth().weight(1f, fill = false).border(1.dp, Color(Brand.RULE), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        TextBlock(if (settingA4) a4Orders() else orders(view?.samplesNeeded ?: 0), Modifier.fillMaxWidth(), size = 15.sp, color = white, gap = 4.dp)
                    }
                    if (settingA4 && a4Left != null) { Spacer(Modifier.height(8.dp)); a4Left() }
                }
                Spacer(Modifier.width(24.dp))
            }
            // ---- right: A4 and the temperament above, the work at the foot ----
            Column(Modifier.weight(1f - (if (settingA4) A4_LEFT_SHARE else LEFT_SHARE)).fillMaxHeight()) {
                CornerBand()
                // The pitch A4 is to be tuned to is chosen here, and the string is brought to it.
                // It starts at the engine's 440.0 Hz and the two steps move it by a tenth of a hertz;
                // until 5 Oct 2026 this page read the string and took it as the reference, which gave
                // the tuner nothing to aim at (Peter, 15:55: "we define the initial pitch for A4").
                val a4Now by rememberUpdatedState(a4)
                // On the A4 page the row is − pitch + and Done, the pitch taking what the buttons leave (14 Nov 2026: with the
                // strobe's side three tenths narrower, "A4", the pitch at its full size, the measuring word and Done no
                // longer fitted the Pixel 4's 375 dp, and the layout check failed on every phone); how far A4's strike is
                // measured stands on its own line under the slider. The page says what it is for; the label "A4" left it.
                if (view == null) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(44.dp).fillMaxWidth()) {
                    StepBox("−") { controller.setReference(tenths(a4Now - 0.1)) }
                    FitText(formatHz(a4), 30.sp, Modifier.weight(1f).padding(horizontal = 8.dp), color = white, align = TextAlign.Center)
                    StepBox("+") { controller.setReference(tenths(a4Now + 0.1)) }
                    Spacer(Modifier.width(12.dp))
                    DoneButton(onClick = { controller.acceptLive() }, enabled = a4State.ready)
                } else Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(44.dp)) {
                    Text("A4", color = muted, fontFamily = DejaVuSerif, fontSize = 14.sp, softWrap = false, modifier = Modifier.width(60.dp))
                    StepBox("−") { controller.setReference(tenths(a4Now - 0.1)) }
                    Text(
                        formatHz(a4),
                        color = white, fontFamily = DejaVuSerif, fontSize = 30.sp, softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    StepBox("+") { controller.setReference(tenths(a4Now + 0.1)) }
                    // "as it stands", the string's reading taken as the pitch by one tap (7 Oct 2026), left on
                    // 23 Oct 2026 (Peter): the tuner who keeps the pitch shown taps Done
                    Spacer(Modifier.weight(1f))
                }
                // Under − 440.0 +, the line that says how the pitch is set is the slider itself: a finger
                // drawn right along it raises A4 a tenth of a hertz every SLIDE_STEP_DP, drawn left lowers
                // it (Peter, 23 Oct 2026: on the number alone the slide was too small to find, and the
                // boxes took the touch). A strip of its own, so it reads as something to touch.
                if (view == null) Box(
                    Modifier.padding(top = 4.dp).fillMaxWidth(SLIDER_SHARE).heightIn(min = 30.dp)
                        .background(Color(Brand.CONTROL), RoundedCornerShape(6.dp))
                        .pointerInput(Unit) {
                            val stepPx = SLIDE_STEP_DP.dp.toPx()
                            var acc = 0f
                            detectHorizontalDragGestures(onDragStart = { acc = 0f }) { change, dx ->
                                change.consume()
                                acc += dx
                                val steps = (acc / stepPx).toInt()
                                if (steps != 0) { acc -= steps * stepPx; controller.setReference(tenths(a4Now + steps * 0.1)) }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // the hint wraps between its words inside the strip rather than being cut at its end (24 Oct 2026)
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("‹", color = muted, fontSize = 13.sp)
                        TextBlock(listOf(t(K.sampling_a4Hint)), Modifier.weight(1f).padding(horizontal = 8.dp), size = 13.sp, color = muted, align = TextAlign.Center)
                        Text("›", color = muted, fontSize = 13.sp)
                    }
                }
                // how far A4's strike is measured, in the sampling page's words, on its own line (14 Nov 2026)
                if (view == null) Box(Modifier.fillMaxWidth().heightIn(min = 22.dp).padding(top = 4.dp), contentAlignment = Alignment.CenterStart) {
                    when (a4State.measured) {
                        TuningController.Measured.MEASURING -> TextBlock(listOf(t(K.sampling_measuring)), Modifier.fillMaxWidth(), size = 14.sp, color = muted)
                        TuningController.Measured.MEASURED -> TextBlock(listOf(t(K.sampling_measured)), Modifier.fillMaxWidth(), size = 14.sp, color = Color(Brand.GO_GREEN))
                        else -> Unit
                    }
                }
                // the temperament: on the sampling page here; on the A4 page it heads the left side (15 Nov 2026)
                if (!settingA4) { Spacer(Modifier.height(8.dp)); temperamentRow(true) }
                else if (onPickRecording != null) Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Spacer(Modifier.weight(1f)); ProbeButton(feeding = feeding, onPick = onPickRecording, onStop = onUseMicrophone)
                }
                // The tuning session's own display, so that hitting the pitch here looks exactly as it
                // looks on every other note and green means the same thing (Peter, 15:56). It is given
                // the band between the temperament and the work, and so pushes the work to the foot as
                // the spacer used to.
                // The A4 page has the strobe, its partials together telling when A4 is exact. The sampling
                // page has no picture (Peter, 24 Oct 2026: "beim Vermessen können wir eigentlich grundsätzlich
                // auf das Stroboskop und Glocken verzichten"): a sample is measured, not tuned, and the page
                // says when the string is measured. Until then the strobe stood squeezed above the work, a few
                // millimetres high on a small phone, and a tester asked what it was for (Gregor, Clavio).
                if (settingA4) TuningPictureView(
                    picture, cfg.matchCents,
                    modifier = Modifier.fillMaxWidth().weight(1f), follows = false,
                    // measuring, not tuning: the stripes keep one colour here (Peter, 7 Oct 2026)
                    marks = false,
                    // A4: the strobe alone, over the full width (Peter, 22 Oct 2026)
                    twoPanels = false,
                    // what to do, over the strobe (Peter, 24 Oct 2026)
                    hint = t(K.sampling_a4Strobe),
                ) else Spacer(Modifier.weight(1f))
                // A4's partial buttons left with its other bands (15 Nov 2026): one band, partial 1, needs no choice
                if (view != null) {
                    // what the last strike caught, under its label, and the two answers to it; below, the count,
                    // how far the caught string's measurement has got, and Done. The status is an element of its
                    // own in the row with the room for it, and wraps between words; until 24 Oct 2026 it was
                    // given what Cancel and Accept left, and "gemessen" stood as "ge / me" on the Motorola edge
                    // 50 neo (Gregor, Clavio).
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = ROW_H)) {
                        val c = view.caught
                        Column {
                            Text(t(K.sampling_caughtLabel), color = muted, fontFamily = DejaVuSerif, fontSize = 13.sp, softWrap = false)
                            Text(
                                if (c != null) noteName(c) else t(K.sampling_strikeKey),
                                // the key kept stands green, as it does on the keyboard (Peter, 22 Oct 2026)
                                color = if (c == null) muted else if (view.caughtAccepted) Color(Brand.GO_GREEN) else orange,
                                fontFamily = DejaVuSerif, fontSize = if (c != null) 26.sp else 16.sp, softWrap = false,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        // Cancel and Accept, the two answers to a strike (Peter, 12 Oct 2026: the
                        // button names its act, the other says Cancel). Cancel drops what the strike
                        // caught -- its sample too, once taken -- and the page waits for a new strike
                        // and a new reading. The keyboard takes no touch — the right side of this page
                        // is the only interactive area (Peter, 5 Oct 2026).
                        if (c != null) {
                            Spacer(Modifier.width(8.dp))
                            Chip(t(K.app_cancel), selected = false, enabled = true) { controller.cancelCaught() }
                        }
                        Spacer(Modifier.width(8.dp))
                        AcceptButton(accepted = view.caughtAccepted, enabled = controller.acceptReady(), onClick = { controller.acceptLive() })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = ROW_H)) {
                        Column {
                            Text(t(K.sampling_sampledLabel), color = muted, fontFamily = DejaVuSerif, fontSize = 13.sp, softWrap = false)
                            Text(t(K.sampling_atLeast, view.samplesIn, view.samplesNeeded), color = white, fontFamily = DejaVuSerif, fontSize = 18.sp, softWrap = false)
                        }
                        Spacer(Modifier.width(12.dp))
                        // how far the caught string's measurement has got (18 Oct 2026: a tuner could not
                        // know that the string must ring on until it is measured; Pro docs/FINDINGS.md §29-30):
                        // measuring while more sound still changes it, measured once it does not, and
                        // short when the next strike came first
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                            // what Done still waits for, once the string caught is kept or before one is (16 Nov 2026):
                            // a key in the lowest octave and one in the top octave the sampling takes
                            // one key offered, never an order (Peter, 18 Nov 2026: "without making him feel he's on a
                            // leash"): C1 and a key of G#5-G6 first, Done waiting for them, then the widest gap; the
                            // keyboard outlines where the curve is still blind and dots the key offered
                            // since 29 Nov 2026 the keys the sampling still needs (TuningSession.missing), the lowest named
                            val next = view.missing.firstOrNull()
                            val ends = next != null
                            if (next != null && (view.caught == null || view.caughtAccepted)) {
                                TextBlock(listOf(t(K.sampling_next, noteName(next))), Modifier.fillMaxWidth(), size = 14.sp,
                                    color = if (ends) Color(Brand.ORANGE) else muted)
                            } else if (view.caught != null) {
                                val (word, colour) = when (view.caughtMeasured) {
                                    TuningController.Measured.MEASURING -> t(K.sampling_measuring) to muted
                                    TuningController.Measured.MEASURED -> t(K.sampling_measured) to Color(Brand.GO_GREEN)
                                    TuningController.Measured.SHORT -> t(K.sampling_short) to Color(Brand.MEASURED_SHORT)
                                }
                                TextBlock(listOf(word), Modifier.fillMaxWidth(), size = 14.sp, color = colour)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        DoneButton(onClick = { controller.finishSampling() }, enabled = view.samplingReady)
                    }
                }
            }
        }
        // ---- along the bottom: the whole keyboard, once there is a sampling to show on it ----
        if (!settingA4) SamplingKeyboard(
            lowestMidi = cfg.lowestKeyMidi,
            sampled = sampled,
            short = view?.sampledShort.orEmpty(),
            caught = view?.caught,
            referenceSet = true,
            temperament = low..high,
            missing = view?.missing.orEmpty(),
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(keyboardH),
        )
    }

    }
}

/** The keyboard's share of the page's height along its foot; the band above it is what is left. */
private const val KEYBOARD_SHARE = 0.28f

/**
 * The orders, short (Peter, 24 Oct 2026): no key is named -- the tuner samples where he likes -- and
 * the count says the minimum and what gives the best result. Until then they named the lowest note,
 * the bichords, the first plain trichord and C7, and a tuner who leaves out A0-B0 by habit read them as
 * an instruction to sample A0 (Gregor, Clavio, 24 Oct 2026).
 */
private fun orders(needed: Int): List<String> = listOf(
    t(K.sampling_order_why), t(K.sampling_order_strings), t(K.sampling_order_count, needed), t(K.sampling_order_accept),
)

/** What to do on the A4 screen, in the order it is done. */
private fun a4Orders(): List<String> = listOf(t(K.sampling_a4_mute), t(K.sampling_a4_pitch), t(K.sampling_a4_tune), t(K.sampling_a4_done))

/**
 * The left side's share of the width; the right side, with the controls, has the rest. 0.42 until 20 Nov 2026, when the count
 * line, longer since 18 Nov by C1 and the key from G#5 to G6, pushed the last order out of its box in German at text x1.3 on
 * the 890 x 406 dp phone (LayoutCheckTest.largestTextGerman); Peter chose the wider box over shorter words. 0.46 still cut the
 * last order by a line; 0.50 is the share that check drew whole, run in the session that day.
 */
private const val LEFT_SHARE = 0.50f

/**
 * The same on the A4 screen, whose right side holds the picture of the string. 0.30 until 14 Nov 2026, when the strobe gave
 * up three tenths of its width to the left (Peter: "for screen estate purposes you could basically cut the strobe window by
 * 30 % or more"): 0.70 of the width to 0.49.
 */
private const val A4_LEFT_SHARE = 0.51f

/** The A4 hint's strip, as a share of the right side under − 440.0 +. */
private const val SLIDER_SHARE = 0.75f

/** The height of the rows of the work: the key caught, and the count. */
private val ROW_H = 50.dp

/** A pitch to the tenth of a hertz, within the reference's range. */
private fun tenths(hz: Double): Double =
    (kotlin.math.round(hz * 10) / 10).coerceIn(TuningController.MIN_REFERENCE_HZ, TuningController.MAX_REFERENCE_HZ)

/** A step of the reference: a box with its sign, to the left of the number it moves. */
@Composable
private fun StepBox(label: String, blocked: () -> Boolean = { false }, onClick: () -> Unit) {
    // A tap steps once. A finger held steps again after STEP_HOLD_MS and then every STEP_REPEAT_MS
    // until it lifts: 439.2 from 440.0 was eight taps. Not too fast, but visible (Peter, 7 Oct 2026,
    // 10:18): about six tenths a second, so a hertz takes a little under two seconds and the eye
    // can stop it on the tenth it wants.
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onClick)
    Box(
        Modifier.size(width = 40.dp, height = 34.dp)
            .background(Color(Brand.CONTROL), RoundedCornerShape(6.dp))
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    step()
                    val running = scope.launch {
                        delay(STEP_HOLD_MS)
                        while (isActive && !blocked()) { step(); delay(STEP_REPEAT_MS) }
                    }
                    tryAwaitRelease()
                    running.cancel()
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color(Brand.WHITE), fontSize = 20.sp)
    }
}

/** A finger slid this far along the strip under − 440.0 + moves A4 a tenth of a hertz, dp. */
private const val SLIDE_STEP_DP = 8
/** A held step box waits this long before it runs, ms. */
private const val STEP_HOLD_MS = 450L
/** ... and then steps this often, ms: a tenth of a hertz every 160 ms. */
private const val STEP_REPEAT_MS = 160L
