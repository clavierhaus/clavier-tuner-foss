package at.clavierhaus.claviertuner.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import at.clavierhaus.claviertuner.Brand
import at.clavierhaus.claviertuner.TuningController
import at.clavierhaus.claviertuner.i18n.K
import at.clavierhaus.claviertuner.i18n.Strings
import at.clavierhaus.claviertuner.i18n.noteName
import at.clavierhaus.claviertuner.i18n.t
import at.clavierhaus.claviertuner.measure.LivePartial
import at.clavierhaus.claviertuner.picture.TuningPicture
import at.clavierhaus.claviertuner.settings.StrobeMode
import at.clavierhaus.claviertuner.settings.TunerSettings
import at.clavierhaus.claviertuner.tuning.OctaveSuggestion
import at.clavierhaus.claviertuner.ui.CORNER_BAND
import at.clavierhaus.claviertuner.ui.CORNER_LEFT_WIDTH
import at.clavierhaus.claviertuner.ui.CORNER_RIGHT_WIDTH
import at.clavierhaus.claviertuner.ui.Corners
import at.clavierhaus.claviertuner.ui.FitText
import at.clavierhaus.claviertuner.tuning.TuningSession
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import at.clavierhaus.claviertuner.ui.OctaveBarsView
import at.clavierhaus.claviertuner.ui.PartialChips
import at.clavierhaus.claviertuner.ui.ProbeButton
import at.clavierhaus.claviertuner.ui.ProgressKeyboard
import at.clavierhaus.claviertuner.ui.TuningPictureView
import at.clavierhaus.claviertuner.ui.WordButton
import at.clavierhaus.claviertuner.ui.formatHz
import at.clavierhaus.claviertuner.ui.nowMs
import at.clavierhaus.claviertuner.ui.num

/*
 * The tuning screen of the restructured interface (Plus's of 21-23 Nov 2026, taken into the free app on Peter's word, 23 Nov
 * 2026, 16:34: "the interface restructuring is a winner. Please apply it to foss and Pro"). It puts nothing new on the
 * screen: every number is the engine's, drawn by the library's own parts (TuningPictureView, PartialChips, ProgressKeyboard,
 * StrobeChoice, OctaveBarsView), built into the frame exactly as BasicHub builds it (one place puts a number on the picture,
 * Amendment 3). What changes against BasicHub is where things stand:
 *
 *  - the edge: the info line becomes items, each a label over its value -- A4, the octave types, the strobe, and an
 *    edition's piano. A4 opens A4's window in the left panel, Octaves the octave types in the work's place, Strobe one strip
 *    over the work's foot with the strobe's three choices;
 *  - the three steps (A4, Sampling, Tuning) stand under the edge on the A4 and sampling pages and, since 20 Dec 2026, not
 *    here (Peter, 18:35-18:38: they "have no function. once we're done with sampling we have the tuning window and that's
 *    that"; "Te go and have no value and no switc in settings. Instea we have just created more screen estate for the
 *    strobe window in vertical size"): the work begins under the edge;
 *  - A4, the octave types and the strobe's choice on the edge, and the lines under the note, are each the tuner's to
 *    switch off (Settings › App › Tuning screen; TunerSettings.showA4, showOctaves, showStrobeChoice, showKeyInfo); with
 *    the lines off, and nothing else to hold, the left panel is not drawn and the place is the page's black (19:03: "the
 *    gray window can go too. We then have a black area and a completely uncluttered interface");
 *  - after the note's name the strobe's wait after a strike with − and + (19:01: it "goes to the tuning window, right
 *    to the note nam, position of - button starts where now the octaves are shown"; TunerSettings.attackS, showAttack);
 *    on the stripped screen, where an edition draws after the note's name, at the left of the row over the work, before
 *    A4's button (19:12: "sync with Plus and Pro");
 *  - no line under the note's name while the key is not followed (19:01: "The white line unter the note name needs to
 *    go"); the note's keyboard, a tap on the name away, still says whether the key is followed;
 *  - an edition may strip the screen ([stripped]): no items on the edge and no steps; the strobe's choice one button over
 *    the strobe's panel, and on the key A4 A4 one button over the left panel, which opens A4's pitch with a slider over the
 *    work's foot;
 *  - the keyboard stands at the foot in every state, the keys tuned green: the Progress button and its view go.
 */

/** The keyboard's share of the height, as on the sampling page (foss SamplingPage.KEYBOARD_SHARE, 0.28). */
internal const val FLOW_KEYBOARD_SHARE = 0.28f
/** The strip's height over the work's foot: three lines of the strobe's choices with their words. */
private val STRIP_HEIGHT = 150.dp

private val White = Color(Brand.WHITE)
private val Muted = Color(Brand.WHITE_MUTED)
private val Orange = Color(Brand.ORANGE)
internal val EdgeFill = Color(0xFF141414)
internal val EdgeRule = Color(0xFF3A3A3A)

/** Which partial bands the strobe shows: foss's rule (BasicHub.strobeSeats, internal there), the same lines. */
private fun flowSeats(offered: Int, tuned: Int, hidden: Set<Int>, count: Int, oneBand: Boolean): List<Int> {
    if (oneBand) return listOf(tuned)
    val all = ((1..offered).toSet() - hidden + tuned).sorted()
    if (count <= 0 || all.size <= count) return all
    val lowest = all.take(count)
    return if (tuned in lowest) lowest else (lowest.dropLast(1) + tuned).sorted()
}

@Composable
fun TuningScreen(
    controller: TuningController,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    /** An edition's piano, named on the edge (null: none chosen); the item shows only with [onPiano]. */
    piano: String? = null,
    /** An edition's pianos; null in the free app, which keeps no pianos, and the edge has no Piano. */
    onPiano: (() -> Unit)? = null,
    /** The strobe's pace as drawn, from the engine's: an edition's own slowing (Plus, 21 Nov 2026); the engine's as it is. */
    paceOf: (Double) -> Double = { it },
    onChangeSettings: ((TunerSettings) -> TunerSettings) -> Unit,
    onAutoNote: (Boolean) -> Unit,
    recordButton: (@Composable () -> Unit)? = null,
    feeding: String? = null,
    onPickRecording: (() -> Unit)? = null,
    onUseMicrophone: () -> Unit = {},
    leftPanel: (@Composable () -> Unit)? = null,
    afterNote: (@Composable () -> Unit)? = null,
    /**
     * What an edition draws at the right end of the stripped screen's row over the work, after the strobe's choice, which
     * is then centred in the room before it (23 Dec 2026); none in the open source app.
     */
    stripEnd: (@Composable () -> Unit)? = null,
    /** The octave types, drawn in the work's place while the edge's Octaves is open; [onOctavesStep] false closes them (Done). */
    octavesStep: Boolean = false,
    onOctavesStep: (Boolean) -> Unit = {},
    /** Keys an edition marks: a red dot on each, on the keyboard at the foot and on the note's keyboard. None in the free app. */
    marked: Set<Int> = emptySet(),
    /** What an edition's marks mean, over the note's keyboard while there are any. */
    markedLine: String? = null,
    /** Told when A4's window opens (true) and closes (false), for an edition that judges the key on screen: A4's window is not the key. */
    onA4Window: (Boolean) -> Unit = {},
    /**
     * The screen stripped, for an edition that asks for it (Peter, 7 Dec 2026: "When in actual tuning mode, we neither
     * revisit A4 nor sampling"; of the edge, "remove cruft that is static and provides no value ... The strobe selection is
     * something that should be visible as a button and bring up the window with the available options ... maybe centered
     * above the actual strobe window"): no items on the edge (A4, Octaves, Strobe, Piano) and no steps under it; in the
     * steps' place, centred over the strobe's panel, one button that names the strobe's choice and opens the strip with its
     * three choices, and centred over the left panel A4 (20:57, "hitting A4 brings up a small window that shows the current
     * frequency and a visible slider to change A4 and thus the offset of the whole tuning"), which opens [A4Window] in the
     * strip's place, while the key on screen is A4 and on no other (21:08, "Let's make this less obtrusive. The slider only
     * gets available when you actually visit A4"). The free app keeps the edge and the steps.
     */
    stripped: Boolean = false,
    /** An edition's own line over the two bars for what its rule draws (TuningController.octaveRule); null: the engine's. */
    octaveLine: ((TuningController.OctaveView) -> String?)? = null,
) {
    val partials by controller.livePartials.collectAsState()
    val audible by controller.liveAudible.collectAsState()
    val a4 by controller.referenceA4Hz.collectAsState()
    val tuning by controller.tuning.collectAsState()
    val shownTuning by controller.shownPartials.collectAsState()
    val hiddenTuning by controller.hiddenPartials.collectAsState()
    val targets by controller.targets.collectAsState()
    val cfg by controller.settings.collectAsState()
    val liveTarget by controller.targetHz.collectAsState()
    val reading by controller.reading.collectAsState()
    val octave by controller.octave.collectAsState()
    @Suppress("UNUSED_VARIABLE") val language by Strings.language.collectAsState()  // read so the screen recomposes on a change
    val pictureBuilder = remember { TuningPicture.Builder() }
    val t = tuning ?: return

    /**
     * Which edge item is open: "strobe" a strip; "a4" A4's pitch with its slider, on the stripped screen; null none. The
     * octave types are a step of their own (22 Nov 2026).
     */
    var open by remember { mutableStateOf<String?>(null) }
    var pickingNote by remember { mutableStateOf(false) }
    /**
     * A4's window (Peter, 22 Nov 2026: "Tapping on that should simply open the initial A4 window to either tune A4 correctly
     * or change the pitch to what A4 actually is. And this window should have an X to close it"): the screen goes to A4, its
     * strobe as always, and the left panel holds the pitch with − and + and its slide; X goes back to the key and the auto
     * note switching as they were.
     */
    var a4Open by remember { mutableStateOf(false) }
    var a4Back by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    fun openA4() {
        if (a4Open) return
        a4Back = t.midi to cfg.autoNote
        onOctavesStep(false); open = null; a4Open = true; onA4Window(true)
        onAutoNote(false); controller.selectNote(TuningSession.MIDI_A4)
    }
    fun closeA4() {
        a4Open = false; onA4Window(false)
        a4Back?.let { (midi, auto) -> controller.selectNote(midi); onAutoNote(auto) }
        a4Back = null
    }
    // the screen left with A4's window open (another screen, home, settings): the key and the auto note switching as they
    // were, as X gives them (22 Nov 2026, 19:21: "All of a sudden auto detection is completely broken!" -- the switch was
    // saved off whenever the window was left another way)
    val a4BackNow = androidx.compose.runtime.rememberUpdatedState(a4Back)
    val onA4WindowNow = androidx.compose.runtime.rememberUpdatedState(onA4Window)
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            a4BackNow.value?.let { (midi, auto) -> controller.selectNote(midi); onAutoNote(auto) }
            onA4WindowNow.value(false)
        }
    }

    val read = reading; val l = t.listening

    val picture = pictureBuilder.build(TuningPicture.Frame(
        note = noteName(t.midi), listened = read?.k ?: l.k, live = read?.live == true,
        listenedHz = read?.hz, listenedTargetHz = read?.targetHz ?: l.targetHz,
        partials = partials.associate { it.k to TuningPicture.Frame.Partial(it.hz, it.level, it.widthCents, it.overNoiseDb) },
        // every band against the engine's own place for it, the strike's and never a predicted one (LivePartial.places, 20 Dec 2026)
        targets = LivePartial.places(targets.associate { it.k to it.hz }, partials),
        falsePartials = read?.falsePartials?.toSet() ?: emptySet(), dropped = emptySet(),
        matchCents = cfg.matchCents, nowMs = nowMs(),
        seats = flowSeats(controller.highestPartial(liveTarget), read?.k ?: l.k, hiddenTuning,
            if (cfg.strobeMode == StrobeMode.LIMIT) cfg.strobeCount else 0, cfg.strobeOne),
        pace = paceOf(t.pace),
    ))
    // the strobe's wait after a strike, − and + beside the note's name: the tuner finds his value with the strobe before
    // him (20 Dec 2026, 19:01). After the note's name; on the stripped screen, whose editions draw there, in the row
    // over the work.
    val attackStepper: (@Composable () -> Unit)? = if (cfg.showAttack) {
        {
            at.clavierhaus.claviertuner.ui.Stepper(
                num(cfg.attackS, 2) + " s",
                canDecrease = cfg.attackS > TunerSettings.MIN_ATTACK_S + 1e-9,
                canIncrease = cfg.attackS < TunerSettings.MAX_ATTACK_S - 1e-9,
                onDecrease = { onChangeSettings { it.copy(attackS = TunerSettings.attackStepped(it.attackS, -1)) } },
                onIncrease = { onChangeSettings { it.copy(attackS = TunerSettings.attackStepped(it.attackS, +1)) } },
                valueMin = 64.dp,
            )
        }
    } else null
    // the stripped screen's A4 is there on the key A4 alone (21:08): another key, and its window closes with it
    val onA4 = t.midi == TuningSession.MIDI_A4
    LaunchedEffect(onA4) { if (!onA4 && open == "a4") open = null }
    // what the tuner switched off is not left open behind him (Settings › App › Tuning screen, 20 Dec 2026)
    LaunchedEffect(cfg.showOctaves, cfg.showStrobeChoice, cfg.showA4) {
        if (!cfg.showOctaves && !stripped && octavesStep) onOctavesStep(false)
        if (!cfg.showStrobeChoice && open == "strobe") open = null
        if (!cfg.showA4 && open == "a4") open = null
    }
    // the steps' strip stands on the stripped screen alone, where it holds A4's and the strobe's buttons; here the work
    // begins under the edge (20 Dec 2026)
    val stripHeight = if (stripped) FLOW_STEP_STRIP else 0.dp

    Box(Modifier.fillMaxSize().background(Color(Brand.BLACK)).safeDrawingPadding()) {
        Corners(onSettings = onSettings, onHome = onHome)
        // ---- the edge, between the corners ----
        Row(
            Modifier.fillMaxWidth().height(CORNER_BAND).padding(start = CORNER_LEFT_WIDTH, end = CORNER_RIGHT_WIDTH + 8.dp).padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            // the widths since 25 Nov 2026 (Peter: the six types of the six points showed three, "Steinway B" lost its B): the
            // room of "complete", which left the edge, to the octaves, the strobe and the piano
            if (!stripped) {
                // each item the tuner's to switch off; an item off leaves its room empty, the others where they stand
                if (cfg.showA4) EdgeItem("A4", formatHz(a4), a4Open, Modifier.weight(0.8f)) { if (a4Open) closeA4() else openA4() }
                else Spacer(Modifier.weight(0.8f))
                // the temperament left the tuning screen's edge (Peter, 21 Nov 2026: it is set before the tuning); its room is the octaves'
                if (cfg.showOctaves) EdgeItem(t(K.edge_octaves), octaveLine(cfg), octavesStep, Modifier.weight(3.4f)) { open = null; onOctavesStep(!octavesStep) }
                else Spacer(Modifier.weight(3.4f))
                if (cfg.showStrobeChoice) EdgeItem(t(K.edge_strobe), strobeWord(cfg), open == "strobe", Modifier.weight(1.5f)) { open = if (open == "strobe") null else "strobe" }
                else Spacer(Modifier.weight(1.5f))
                if (onPiano != null) EdgeItem(t(K.edge_piano), piano ?: t(K.edge_noPiano), false, Modifier.weight(1.9f)) { open = null; onPiano() }
            } else Spacer(Modifier.weight(1f))
            // "complete" left the edge (Peter, 25 Nov 2026: "irrelevant, one can immediately see when it's complete"): the
            // keyboard under the work is all green
            recordButton?.let { Spacer(Modifier.width(6.dp)); it() }
            onPickRecording?.let { pick -> ProbeButton(feeding = feeding, onPick = pick, onStop = onUseMicrophone) }
        }

        // ---- the work and the keyboard under it ----
        // ---- no steps on the tuning screen since 20 Dec 2026: their room is the work's ----
        if (stripped) Row(
            // stripped: in the steps' place A4 centred over the left panel and the strobe's choice centred over the strobe's
            // panel (TuningPictureView puts the panel at 0.52-1.00 of the width the work and this row share)
            Modifier.fillMaxWidth().padding(top = CORNER_BAND + 2.dp, start = 12.dp, end = 12.dp).height(FLOW_STEP_STRIP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(0.52f), verticalAlignment = Alignment.CenterVertically) {
              attackStepper?.invoke()
              Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (onA4 && cfg.showA4) WordButton(
                    "A4",
                    fill = Color(if (open == "a4") Brand.ORANGE else 0xFF333333),
                    textColor = Color(if (open == "a4") Brand.BLACK else Brand.WHITE),
                    enabled = true, onClick = { open = if (open == "a4") null else "a4" },
                    size = 14.sp, minSize = 10.sp, padding = 18.dp, minPadding = 6.dp, height = FLOW_STEP_STRIP - 4.dp,
                )
              }
            }
            Row(Modifier.weight(0.48f), verticalAlignment = Alignment.CenterVertically) {
              Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (cfg.showStrobeChoice) WordButton(
                    strobeWord(cfg),
                    fill = Color(if (open == "strobe") Brand.ORANGE else 0xFF333333),
                    textColor = Color(if (open == "strobe") Brand.BLACK else Brand.WHITE),
                    enabled = true, onClick = { open = if (open == "strobe") null else "strobe" },
                    size = 14.sp, minSize = 10.sp, padding = 18.dp, minPadding = 6.dp, height = FLOW_STEP_STRIP - 4.dp,
                )
              }
              stripEnd?.invoke()
            }
        }
        // an open strip or window closes by a tap anywhere outside it, the edge and the buttons above the work included
        // (Peter, 9 Dec 2026, 18:22: the strobe's window "cannot be closed. Should be either by an obvious X or a tap
        // outside the window"): this layer lies over the edge, the one in the work's box below over the work
        if (open == "strobe" || (open == "a4" && onA4))
            Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { open = null })
        BoxWithConstraints(Modifier.fillMaxSize().padding(top = CORNER_BAND + stripHeight + 6.dp, start = 12.dp, end = 12.dp, bottom = 6.dp)) {
            val keyboardH = maxHeight * FLOW_KEYBOARD_SHARE
            Column(Modifier.fillMaxSize()) {
                if (octavesStep) {
                    // the sampling's suggestion from the sampled strings only (Rule 9), as the stretch window computed it
                    val sampledDone = !t.sampling
                    val suggestion = remember(sampledDone, cfg.temperamentLowMidi) {
                        if (!sampledDone) null else controller.snapshot()?.let { snap ->
                            val keys = snap.basis?.keys
                            OctaveSuggestion.bass(snap.measurements.filter { keys == null || it.midi in keys }, cfg.temperamentLowMidi)
                        }
                    }
                    OctavesWork(cfg, onChangeSettings, suggestion, onStart = { onOctavesStep(false) }, modifier = Modifier.weight(1f).fillMaxWidth())
                } else {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    TuningPictureView(
                        // no line under the note's name (20 Dec 2026, 19:01); and no panel on the left with nothing to hold
                        // (19:03): A4's window, the lines under the note or an edition's own panel
                        picture, matchCents = cfg.matchCents, modifier = Modifier.fillMaxSize(),
                        left = if (!a4Open && !cfg.showKeyInfo && leftPanel == null) null else {
                          {
                            if (a4Open) A4Panel(controller, a4, onClose = { closeA4() })
                            else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                // what the key is tuned to, with its width, and the partner as measured against the curve:
                                // the check, never the source (Law 5); gone with BasicHub's info line on 23 Nov, back on
                                // Peter's word (25 Nov 2026: "Fix partner check and display offset")
                                // the tuner's to switch off (TunerSettings.showKeyInfo, 20 Dec 2026)
                                if (cfg.showKeyInfo) at.clavierhaus.claviertuner.ui.TextBlock(targetLines(l, a4, cfg), Modifier.fillMaxWidth(),
                                    size = 14.sp, minSize = 10.sp, color = Muted)
                                leftPanel?.let { panel -> Box(Modifier.weight(1f).fillMaxWidth()) { panel() } }
                            }
                          }
                        },
                        together = cfg.strobeTogether, afterNote = afterNote ?: attackStepper.takeIf { !stripped },
                        strobe = octave?.takeIf { it.midi == t.midi }?.let { o -> @Composable { OctaveBarsView(o, octaveLine?.invoke(o)) } },
                        marks = false,
                        // a tap opens the keyboard, whatever the switch says (22 Nov 2026); the switch is in it
                        onNoteTap = { pickingNote = true },
                    )
                }
                PartialChips(
                    a4Hz = a4, baseHz = liveTarget, count = controller.highestPartial(liveTarget),
                    shown = if (cfg.strobeOne) read?.usedPartials?.toSet()?.takeIf { it.isNotEmpty() } ?: setOf(l.k) else shownTuning,
                    falseMarked = emptySet(),
                    tappable = (targets.map { it.k }.toSet() + audible) - l.k,
                    onTap = { k -> controller.tapPartial(k) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
                }
                Box(Modifier.fillMaxWidth().height(keyboardH)) {
                    ProgressKeyboard(
                        done = t.tuned, current = t.midi, deviations = t.deviations, curve = t.curve, lowestMidi = t.lowestMidi,
                        marked = marked, modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            // ---- the strip: one, over the work's foot, a tap outside closing it ----
            if (open == "strobe") {
                Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { open = null })
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = keyboardH).fillMaxWidth().height(STRIP_HEIGHT)
                        .background(Color(0xF20B0B0B), RoundedCornerShape(8.dp)).border(1.dp, EdgeRule, RoundedCornerShape(8.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                        .padding(10.dp),
                ) {
                    // no line about the pin's pace over the choices (23 Dec 2026): with it the strip, which is as high as the
                    // three choices, cut the third one off on a key where the strobe runs at the pin's pace
                    StrobeChoice(cfg, onChangeSettings, Modifier.fillMaxSize().padding(end = 48.dp))
                    // and an X that says so, in the strip's corner (18:22)
                    Box(
                        Modifier.align(Alignment.TopEnd).size(48.dp)
                            .clickable { open = null }
                            .semantics { contentDescription = t(K.crash_close) },
                        contentAlignment = Alignment.Center,
                    ) { Text("✕", color = Color(Brand.WHITE), fontSize = 22.sp) }
                }
            }
            // A4's window in the same place, as high as it needs and never past the work's top, on the key A4 alone; its
            // strobe beside the window shows A4 move as its pitch is moved
            if (open == "a4" && onA4) {
                Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { open = null })
                A4Window(controller, a4,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = keyboardH).fillMaxWidth().heightIn(max = maxHeight - keyboardH))
            }
        }

        if (pickingNote) FlowNotePicker(
            lowMidi = t.stepLowMidi, highMidi = t.stepHighMidi, current = t.midi, autoNote = cfg.autoNote,
            marked = marked, markedLine = markedLine.takeIf { marked.isNotEmpty() },
            onPick = { midi -> controller.selectNote(midi); onAutoNote(false); pickingNote = false },
            onAutoNote = { on -> onAutoNote(on); if (on) pickingNote = false },
            onDismiss = { pickingNote = false },
        )
    }
}

/** One item of the edge: a small label over its value, a box of its own, 48 dp to touch; outlined orange while open. */
@Composable
internal fun EdgeItem(label: String, value: String, open: Boolean, modifier: Modifier, onTap: () -> Unit) {
    Column(
        modifier.fillMaxHeight()
            .background(EdgeFill, RoundedCornerShape(6.dp))
            .border(if (open) 2.dp else 1.dp, if (open) Orange else EdgeRule, RoundedCornerShape(6.dp))
            .clickable(onClick = onTap).padding(horizontal = 6.dp, vertical = 1.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        FitText(label, 10.sp, Modifier.fillMaxWidth(), color = Muted, minSize = 8.sp)
        // never under the layout check's 10 sp (25 Nov 2026: "Un stroboscope", "0 · mindestens 8" stood at 9 at text x1.3)
        FitText(value, 15.sp, Modifier.fillMaxWidth(), color = White, minSize = 10.sp)
    }
}

/** The octave types low to high, bass to treble, the six places' among them: as the info line said them. */
internal fun octaveLine(s: TunerSettings): String =
    (listOf(s.octaveBass) + s.stretchPoints.filter { it.midi < s.temperamentLowMidi }.sortedBy { it.midi }.map { it.type } + s.octaveMiddle +
        s.stretchPoints.filter { it.midi > s.temperamentHighMidi }.sortedBy { it.midi }.map { it.type } + s.octaveTreble).joinToString(" | ") { it.label }

/**
 * What the key on screen is tuned to, in the engine's own terms ([TuningSession.Listening]): the reference, the temperament
 * on A4, or the octave type to its partner with the width; and, once the partner is measured, how far it stands from where
 * the curve puts it ([TuningSession.Listening.checkCents]: the check, never the source, Law 5). The words are those of
 * BasicHub's info line, without A4, which the edge shows. Nothing is computed here: every figure is the engine's.
 */
internal fun targetLines(l: TuningSession.Listening, a4: Double, cfg: TunerSettings): List<String> {
    fun width(c: Double) = when {
        c > 0.0 -> t(K.origin_wide, num(c, 1))
        c < 0.0 -> t(K.origin_narrow, num(-c, 1))
        else -> t(K.origin_beatless)
    }
    val source = when (l.source) {
        TuningSession.Source.REFERENCE -> t(K.origin_reference)
        // an edition's named temperament by its name; the free app is equal temperament only (23 Nov 2026)
        TuningSession.Source.TEMPERAMENT -> if (cfg.temperament == at.clavierhaus.claviertuner.tuning.NamedTemperament.EQUAL)
            t(K.origin_temperament, formatHz(a4)) else t(K.origin_named, temperamentName(cfg.temperament), formatHz(a4))
        TuningSession.Source.OCTAVE -> t(K.origin_octave, l.type!!.label, noteName(l.refMidi!!)) + width(l.widthCents)
        TuningSession.Source.PARTNER_UNTUNED -> t(K.origin_untuned, noteName(l.refMidi!!))
        TuningSession.Source.CURVE -> t(K.origin_curve, l.type!!.label, noteName(l.refMidi!!)) + width(l.widthCents)
    }
    // its own line under the source: the table's words begin with the info line's separator, which a line of its own drops
    val check = l.checkCents?.let { c ->
        t(K.origin_check, noteName(l.refMidi!!), num(kotlin.math.abs(c), 1), t(if (c >= 0.0) K.origin_wideWord else K.origin_narrowWord))
            .trimStart(' ', '·')
    }
    return listOfNotNull(source, check)
}

/** The strobe's mode in the words of its three choices. */
private fun strobeWord(s: TunerSettings): String = when (s.strobeMode) {
    StrobeMode.ONE -> t(K.tuning_strobeOne)
    StrobeMode.LIMIT -> t(K.tuning_strobeLimit) + " " + s.strobeCount
    StrobeMode.ALL -> t(K.tuning_strobeAll)
}

/**
 * A4's window, in the tuning screen's left panel: the pitch A4 is tuned to, with − and + a tenth of a hertz at a time (held to
 * run on) and the slide under them, as on the A4 page; the strobe beside it is the engine's reading of A4 as on any key. It
 * measures nothing: the pitch is the engine's reference ([TuningController.setReference]); a change moves every target,
 * the keys tuned with them, which the line says.
 */
@Composable
private fun A4Panel(controller: TuningController, a4: Double, onClose: () -> Unit) {
    val a4Now by androidx.compose.runtime.rememberUpdatedState(a4)
    Column(Modifier.fillMaxSize().padding(4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            FitText("A4", 18.sp, Modifier.weight(1f), color = White, minSize = 12.sp)
            Box(Modifier.width(48.dp).height(48.dp).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Text("\u2715", color = White, fontSize = 22.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(48.dp).fillMaxWidth()) {
            HoldStepBox("−") { controller.setReference(a4Tenths(a4Now - 0.1)) }
            FitText(formatHz(a4), 26.sp, Modifier.weight(1f).padding(horizontal = 8.dp), color = White, minSize = 12.sp,
                align = androidx.compose.ui.text.style.TextAlign.Center)
            HoldStepBox("+") { controller.setReference(a4Tenths(a4Now + 0.1)) }
        }
        Box(
            Modifier.fillMaxWidth().height(30.dp).background(Color(Brand.CONTROL), RoundedCornerShape(6.dp))
                .pointerInput(Unit) {
                    val stepPx = A4_SLIDE_DP.dp.toPx()
                    var acc = 0f
                    detectHorizontalDragGestures(onDragStart = { acc = 0f }) { change, dx ->
                        change.consume(); acc += dx
                        val steps = (acc / stepPx).toInt()
                        if (steps != 0) { acc -= steps * stepPx; controller.setReference(a4Tenths(a4Now + steps * 0.1)) }
                    }
                },
            contentAlignment = Alignment.Center,
        ) { androidx.compose.material3.Text("‹   ›", color = Muted, fontSize = 13.sp) }
        at.clavierhaus.claviertuner.ui.TextBlock(listOf(t(K.a4_window)), Modifier.fillMaxWidth(), size = 13.sp, minSize = 10.sp, color = Muted)
    }
}

/**
 * A4's window on the stripped screen (Peter, 7 Dec 2026, 20:57: "hitting A4 brings up a small window that shows the current
 * frequency and a visible slider to change A4 and thus the offset of the whole tuning"): the pitch A4 is tuned to, with − and
 * + a tenth of a hertz at a time (held to run on), and under it [A4Slider], the reference's whole range with the pitch a knob
 * at its place. It is there on the key A4 alone (21:08: "The slider only gets available when you actually visit A4"), so the
 * strobe beside it is A4's: tune the string to the pitch, or set the pitch to where the string stands. It measures nothing:
 * the pitch is the engine's reference ([TuningController.setReference]), and a change moves every target, the keys tuned
 * with them, which the line says (A4's window's own line, [K.a4_window]).
 */
@Composable
internal fun A4Window(controller: TuningController, a4: Double, modifier: Modifier = Modifier) {
    val a4Now by androidx.compose.runtime.rememberUpdatedState(a4)
    Column(
        modifier.background(Color(0xF20B0B0B), RoundedCornerShape(8.dp)).border(1.dp, EdgeRule, RoundedCornerShape(8.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(48.dp).fillMaxWidth()) {
            FitText("A4", 18.sp, Modifier.weight(0.3f), color = White, minSize = 12.sp)
            HoldStepBox("−") { controller.setReference(a4Tenths(a4Now - 0.1)) }
            FitText(formatHz(a4), 26.sp, Modifier.weight(1f).padding(horizontal = 8.dp), color = White, minSize = 12.sp,
                align = androidx.compose.ui.text.style.TextAlign.Center)
            HoldStepBox("+") { controller.setReference(a4Tenths(a4Now + 0.1)) }
            Spacer(Modifier.weight(0.3f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            FitText(num(TuningController.MIN_REFERENCE_HZ, 0), 13.sp, Modifier.weight(0.07f), color = Muted, minSize = 10.sp,
                align = androidx.compose.ui.text.style.TextAlign.End)
            A4Slider(controller, a4, Modifier.weight(0.86f).padding(horizontal = 8.dp))
            FitText(num(TuningController.MAX_REFERENCE_HZ, 0), 13.sp, Modifier.weight(0.07f), color = Muted, minSize = 10.sp)
        }
        at.clavierhaus.claviertuner.ui.TextBlock(listOf(t(K.a4_window)), Modifier.fillMaxWidth(), size = 13.sp, minSize = 10.sp, color = Muted)
    }
}

/**
 * A4's slider: the reference's range, [TuningController.MIN_REFERENCE_HZ] to [TuningController.MAX_REFERENCE_HZ] (the
 * engine's, no range of its own), as a track, and the pitch [a4] a knob at its place on it. A tap or a drag puts the knob
 * under the finger and A4 at the pitch there, to the tenth of a hertz; − and + over it set the tenths one by one.
 */
@Composable
private fun A4Slider(controller: TuningController, a4: Double, modifier: Modifier) {
    val lo = TuningController.MIN_REFERENCE_HZ
    val hi = TuningController.MAX_REFERENCE_HZ
    val knob = 24.dp
    BoxWithConstraints(
        modifier.height(48.dp)
            .pointerInput(Unit) {
                fun at(x: Float) {
                    val k = knob.toPx()
                    val f = ((x - k / 2) / (size.width - k)).coerceIn(0f, 1f)
                    controller.setReference(a4Tenths(lo + f * (hi - lo)))
                }
                detectTapGestures { at(it.x) }
            }
            .pointerInput(Unit) {
                fun at(x: Float) {
                    val k = knob.toPx()
                    val f = ((x - k / 2) / (size.width - k)).coerceIn(0f, 1f)
                    controller.setReference(a4Tenths(lo + f * (hi - lo)))
                }
                detectHorizontalDragGestures(onDragStart = { at(it.x) }) { change, _ -> change.consume(); at(change.position.x) }
            },
    ) {
        val f = ((a4 - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f)
        Box(Modifier.align(Alignment.CenterStart).padding(horizontal = knob / 2).fillMaxWidth().height(6.dp)
            .background(Color(Brand.CONTROL), RoundedCornerShape(3.dp)))
        Box(Modifier.align(Alignment.CenterStart).offset(x = (maxWidth - knob) * f).size(knob)
            .background(Orange, androidx.compose.foundation.shape.CircleShape))
    }
}

/**
 * The keyboard behind the note's name (NotePicker's keys, 22 Nov 2026), with the switch Auto note switching over them, the
 * same switch as in the settings. A tap on a key goes there and turns the switch off; the switch turned on closes the
 * keyboard and the screen switches to each note struck again.
 */
@Composable
private fun FlowNotePicker(
    lowMidi: Int, highMidi: Int, current: Int, autoNote: Boolean,
    /** An edition's marked keys, a red dot on each, and what they mean over the keys (TuningScreen.marked). */
    marked: Set<Int> = emptySet(), markedLine: String? = null,
    onPick: (Int) -> Unit, onAutoNote: (Boolean) -> Unit, onDismiss: () -> Unit,
) {
    val lowOctave = lowMidi / 12 - 1
    val highOctave = highMidi / 12 - 1
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize(0.92f).background(Color(Brand.NEAR_BLACK), RoundedCornerShape(10.dp)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            at.clavierhaus.claviertuner.ui.SwitchRow(t(K.settings_followKey), autoNote) { on -> onAutoNote(on) }
            if (markedLine != null) FitText(markedLine, 15.sp, color = Muted)
            for (octave in lowOctave..highOctave) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (pc in 0 until 12) {
                        val midi = (octave + 1) * 12 + pc
                        val inRange = midi in lowMidi..highMidi
                        val isCurrent = midi == current
                        val black = pc in setOf(1, 3, 6, 8, 10)
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .background(
                                    when {
                                        !inRange -> Color.Transparent
                                        isCurrent -> Color(Brand.ORANGE)
                                        black -> Color(Brand.KEY_BLACK)
                                        else -> Color(Brand.KEY_WHITE)
                                    },
                                    RoundedCornerShape(6.dp),
                                )
                                .then(if (isCurrent) Modifier.border(2.dp, Color(Brand.WHITE), RoundedCornerShape(6.dp)) else Modifier)
                                .clickable(enabled = inRange, onClick = { onPick(midi) }),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (inRange && midi in marked) Box(
                                Modifier.align(Alignment.TopEnd).padding(5.dp).size(10.dp)
                                    .background(Color(Brand.ALERT_RED), androidx.compose.foundation.shape.CircleShape),
                            )
                            if (inRange) FitText(
                                noteName(midi), 16.sp,
                                color = Color(if (black && !isCurrent) Brand.WHITE else Brand.BLACK),
                                fontWeight = if (isCurrent) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal,
                                align = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

