package at.clavierhaus.claviertuner

import at.clavierhaus.claviertuner.audio.AudioSource
import at.clavierhaus.claviertuner.measure.BandPlaces
import at.clavierhaus.claviertuner.measure.LivePartial
import at.clavierhaus.claviertuner.measure.ReadingSpread
import at.clavierhaus.claviertuner.measure.PartialFinder
import at.clavierhaus.claviertuner.measure.CleanReading
import at.clavierhaus.claviertuner.measure.FalseBeat
import at.clavierhaus.claviertuner.measure.FalseBeatTally
import at.clavierhaus.claviertuner.measure.PhaseReader
import at.clavierhaus.claviertuner.measure.StringMeasure
import at.clavierhaus.claviertuner.persistence.SessionSnapshot
import at.clavierhaus.claviertuner.settings.SettingsModel
import at.clavierhaus.claviertuner.settings.Stretch
import at.clavierhaus.claviertuner.settings.TunerSettings
import at.clavierhaus.claviertuner.tuning.EqualTemperament
import at.clavierhaus.claviertuner.tuning.Inharmonicity
import at.clavierhaus.claviertuner.tuning.MeasuredPartial
import at.clavierhaus.claviertuner.tuning.KeyIdentifier
import at.clavierhaus.claviertuner.tuning.NoteMeasurement
import at.clavierhaus.claviertuner.tuning.OctaveBars
import at.clavierhaus.claviertuner.tuning.OctaveRule
import at.clavierhaus.claviertuner.tuning.StrikePitch
import at.clavierhaus.claviertuner.tuning.Notes
import at.clavierhaus.claviertuner.tuning.PredictedPartial
import at.clavierhaus.claviertuner.tuning.Temperament
import at.clavierhaus.claviertuner.tuning.TuningSession
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.Volatile

/**
 * The tuning engine behind the one main screen (docs/ENGINE.md). Platform
 * UIs observe the StateFlows and call the functions; no platform types in
 * here.
 *
 * Every hop of input (1024 samples, 21 ms at 48 kHz) goes to one
 * [PhaseReader] set on the partial being listened to, and into a ring of
 * the last [RING_S] seconds. On the hub the reader is set on the A4 string
 * wherever [PartialFinder] places it; on the tuning screen it is set on the
 * target of the note's listened partial ([TuningSession.listening]), and
 * the finder only says how far off a string is while it lies outside the
 * reader's band. Done measures the string from the ring ([StringMeasure]).
 */
class TuningController(
    private val audioSource: AudioSource,
    /** Wall clock for measurement timestamps, ms. */
    private val clock: () -> Long = { 0L },
) {
    companion object {
        const val MIN_REFERENCE_HZ = 415.0
        const val MAX_REFERENCE_HZ = 450.0
        const val DEFAULT_REFERENCE_HZ = 440.0
        const val HOP = 1024
        /** What the ring keeps: a strike and two seconds of its decay, with room. */
        const val RING_S = 3.0
        /** The finder runs every this many hops, over the last [FINDER_SAMPLES]. */
        const val FINDER_EVERY = 8
        const val FINDER_SAMPLES = 16384
        /** On the hub, the reader moves to the A4 string when the finder places it this far from where it reads. */
        const val HUB_RETARGET_CENTS = 12.0
        /** How far either side of the target the finder looks for a string that is off: less than half the distance between neighbouring partials at k ≤ 6. */
        const val COARSE_CENTS = 120.0
        /** The level bar: silence below this (−72 dBFS)... */
        const val SILENCE_RMS = 0.00025
        /** ... and full height at the strike's peak, falling to zero over this. */
        const val LEVEL_RANGE_DB = 48.0
        /** Partials shown at once in Full Spectrum: what the readout column has room for. */
        const val MAX_SHOWN = 6
        /** The key struck is named on this many samples ([KeyIdentifier]) ... */
        const val DETECT_SAMPLES = 16384
        /**
         * ... from this many hops after the strike to this many (1.5 s) ... Four hops (85 ms) since 30 Oct 2026, eight
         * (half the window) before: on every key of the 225 (22 Sept, 193 recordings; Pro docs/FINDINGS.md §35) the key is
         * named at 171 ms median instead of 256, a wrong key named first on 1 recording as before, none fewer named.
         * Asked every hop, or two in a row instead of three, it named the key sooner still and a wrong key first on 5-17 % of them.
         */
        const val DETECT_FROM_HOPS = 4L
        const val DETECT_UNTIL_HOPS = 70L
        /** ... every other hop, and the same key this many times in a row. */
        const val DETECT_EVERY = 2L
        /**
         * How long a reading stands after the partial was last read. Longer
         * and a decayed partial's last number sits on the screen looking like
         * a measurement; shorter and the display flickers between the hops
         * the gate skips. Derived from the hop, not written as a count: a
         * changed hop or sample rate would break a constant silently.
         */
        const val HOLD_S = 0.5

        /** After a strike, the ring holds enough of it to measure the string's partials. */
        const val LIVE_PARTIALS_S = 1.5

        fun livePartialsHops(sampleRate: Int): Long =
            (LIVE_PARTIALS_S * sampleRate / HOP).toLong().coerceAtLeast(1L)

        fun holdHops(sampleRate: Int): Long = (HOLD_S * sampleRate / HOP).toLong().coerceAtLeast(1L)

        /**
         * Whether [hop] still falls in the tuner's wait after the strike heard at [strikeHop]
         * ([TunerSettings.attackS], 20 Dec 2026): while it does, the tuning screen is handed no reading of that
         * strike. What it showed before the strike stands for [HOLD_S] at most, as a reading is held through a
         * reader's own settling, and then nothing, until the wait is over. Nothing is averaged, computed or kept
         * for it, and nothing but the picture is touched: the readers read, and a key is recorded, as before.
         */
        fun inAttack(hop: Long, strikeHop: Long, attackS: Double, sampleRate: Int): Boolean =
            strikeHop > 0 && hop >= strikeHop && (hop - strikeHop) * HOP < attackS * sampleRate
        const val DETECT_RUN = 3
        /** After this many hops (half a second) only a lower key may replace the key named: a decaying strike never becomes a higher note. */
        const val DETECT_SETTLED_HOPS = 24L
        /** Nothing is named once the level has fallen this far below the strike: what is left is the room. */
        const val DETECT_DECAY_DB = 30.0
        /** A strike's own rising hops are the same strike: a new one is at least this many hops on. */
        const val STRIKE_HOPS = 3L
        /**
         * Sampling: the key struck is decided once per strike, on a long window
         * past the hammer's thump ([SAMPLE_LONG_SAMPLES] from [SAMPLE_LONG_AT_S]
         * after the strike) or, for the treble that is gone before it fills,
         * on a short window at the onset — the better fit decides, the onset
         * only for a key above [SAMPLE_EARLY_MIN_HZ].
         */
        const val SAMPLE_LONG_SAMPLES = 32768
        const val SAMPLE_LONG_AT_S = 0.15
        const val SAMPLE_EARLY_SAMPLES = 16384
        const val SAMPLE_EARLY_AT_S = 0.02
        const val SAMPLE_EARLY_MIN_HZ = 1500.0
        /**
         * The caught string is measured when its key is decided and again every this many hops, a
         * quarter second, as the sound comes in, until more sound no longer changes it (Peter,
         * 18 Oct 2026, 15:52: "Why hard-code a fixed value at all? A note is done when the software
         * can say: I have captured all measurable partials"). Until then it was measured once more
         * at a fixed 2.5 s, and an Accept followed by the next strike sooner kept the measurement of
         * the decision: in the bass B 10.6 % off the full one (median of 209 recordings), where a
         * string's strikes agree to 1.3 % (Pro docs/FINDINGS.md §29).
         */
        const val SAMPLE_STEP_HOPS = 12L
        /**
         * Complete: [SAMPLE_STILL_HOPS] more sound (half a second, a choice, not a measurement)
         * moved the partial the string's octaves meet on (the octave type's higher partial, 6 for
         * 6:3, 4 for 4:2) by less than [SAMPLE_STILL_CENTS]. On the 209 recordings this completes the
         * middle at 1.4 s, the bass at 1.9 s, the top at 2.4 s, where the measurement's own decay
         * window ends it, with B as close to the 2.5 s measurement as the string's strikes are to
         * each other -- in C3-B4 0.7 % against 0.3 %, 0.04 c at the octave's partial (§30). A
         * criterion on the fit's own uncertainty was tried beside it and failed: it called the
         * middle complete at the decision with B 1.5 % off.
         */
        const val SAMPLE_STILL_HOPS = 24L
        /** One string's strike-to-strike repeat at its partials, cents: the floor under [TuningSession.MATCH_CENTS]. */
        const val SAMPLE_STILL_CENTS = 0.1
    }

    // ---- Reference and settings ----

    private val _referenceA4Hz = MutableStateFlow(DEFAULT_REFERENCE_HZ)
    val referenceA4Hz: StateFlow<Double> = _referenceA4Hz.asStateFlow()

    private val _temperament = MutableStateFlow<Temperament>(EqualTemperament)
    val temperament: StateFlow<Temperament> = _temperament.asStateFlow()

    fun setReference(hz: Double) {
        _referenceA4Hz.value = hz.coerceIn(MIN_REFERENCE_HZ, MAX_REFERENCE_HZ)
        val s = session ?: return
        s.a4Hz = _referenceA4Hz.value
        publish(s)
    }

    private val _settings = MutableStateFlow(TunerSettings())
    /** The settings in force: the app's ([applySettings]) with the tuning's own stretch ([changeTuning]) over them. */
    val settings: StateFlow<TunerSettings> = _settings.asStateFlow()

    /** The settings as the app holds them: for a tuning, the defaults of its stretch. */
    private var defaults = TunerSettings()

    /**
     * The tuning's own stretch ([Stretch], 5 Nov 2026): taken from the defaults when the tuning begins, saved and
     * continued with it, changed only by [changeTuning]. Null without a tuning.
     */
    private var tuningStretch: Stretch? = null

    /**
     * Called by the app whenever the settings change. A tuning under way keeps its own stretch, so a change to the
     * defaults of the stretch moves none of its targets (Rule 9); everything else re-targets it as before.
     */
    fun applySettings(s: TunerSettings) {
        defaults = s
        inForce()
    }

    /**
     * Changes the stretch of the tuning under way, and of it only (the hub's window, the sampling page's temperament
     * octave). False without a tuning: then the change is the app's, to its defaults.
     */
    fun changeTuning(change: (TunerSettings) -> TunerSettings): Boolean {
        if (session == null) return false
        tuningStretch = change(_settings.value).stretch()
        inForce()
        onSessionChanged?.let { save -> snapshot()?.let(save) }
        return true
    }

    /**
     * A change made on the tuning screen. What is the tuning's own, its stretch, goes to the tuning under way; the rest,
     * what the strobe shows, is the app's and goes to [model], and from there into force like every setting. Without a
     * tuning the whole change is the app's. From 5 Nov 2026 the rest was dropped during a tuning, so the strobe's buttons
     * did nothing (Peter at the piano, 9 Nov 2026).
     */
    fun changeInForce(model: SettingsModel, change: (TunerSettings) -> TunerSettings) {
        val tuning = changeTuning(change)
        model.update { if (tuning) change(it).withStretch(it.stretch()) else change(it) }
    }

    /** Puts the defaults with the tuning's stretch over them in force, and re-targets the tuning. */
    private fun inForce() {
        val s = tuningStretch?.let { defaults.withStretch(it) } ?: defaults
        _settings.value = s
        val session = session ?: return
        session.settings = s
        if (session.current !in session.notes) session.select(session.notes.last())
        publish(session)
    }

    /** Highest partial worth offering for a note whose first partial is at [targetHz] (frequency cap from the settings). */
    fun highestPartial(targetHz: Double): Int =
        TuningSession.highestUsefulPartial(targetHz, TuningSession.targetF1(_settings.value.highestPartialMidi, _referenceA4Hz.value))

    // ---- What the screen shows ----

    private val _live = MutableStateFlow(false)
    val live: StateFlow<Boolean> = _live.asStateFlow()

    private val _liveHz = MutableStateFlow<Double?>(null)
    /**
     * The reading of the partial listened to — on the hub the A4 string's
     * first partial — held after the tone dies; null until the first reading
     * that could be shown.
     */
    val liveHz: StateFlow<Double?> = _liveHz.asStateFlow()

    private val _liveLevel = MutableStateFlow(0.0)
    /** Loudness 0..1 relative to the last strike's peak; 0 in silence. */
    val liveLevel: StateFlow<Double> = _liveLevel.asStateFlow()

    /**
     * The reading on the tuning screen: partial [k] of the note, read at
     * [hz] (the last reading that could be shown, held), against [targetHz].
     * [live]: shown now — the partial stands above the noise beside it and
     * no strike is settling. [coarseCents]: the string lies outside the
     * reader's band, this far from the target by the finder; null when it
     * is inside or nothing is found.
     */
    data class Reading(
        val k: Int,
        val hz: Double?,
        val targetHz: Double,
        val live: Boolean,
        val settling: Boolean,
        val coarseCents: Double?,
        /** The partials the reading is made of when the clean partials are read together; empty when [k] alone is read. */
        val usedPartials: List<Int> = emptyList(),
        /** Partials present but beating on their own, left out of the reading. */
        val falsePartials: List<Int> = emptyList(),
    ) {
        /** Deviation from target, cents: of the clean partials together, or of [k] alone. */
        val cents: Double? get() = hz?.let { TuningSession.centsOff(it, targetHz) }
        val combined: Boolean get() = usedPartials.isNotEmpty()
    }

    private val _reading = MutableStateFlow<Reading?>(null)
    val reading: StateFlow<Reading?> = _reading.asStateFlow()

    private val _livePartials = MutableStateFlow<List<LivePartial>>(emptyList())
    /** Partials of the sounding string, placed by the finder (Full Spectrum only). */
    val livePartials: StateFlow<List<LivePartial>> = _livePartials.asStateFlow()

    private val _liveAudible = MutableStateFlow<Set<Int>>(emptySet())
    /** Partials the finder hears on the sounding string (Full Spectrum only). */
    val liveAudible: StateFlow<Set<Int>> = _liveAudible.asStateFlow()

    private val _fullSpectrum = MutableStateFlow(false)
    /** false = the listened partial only, true = all audible partials. */
    val fullSpectrum: StateFlow<Boolean> = _fullSpectrum.asStateFlow()

    private val _hiddenPartials = MutableStateFlow<Set<Int>>(emptySet())
    /**
     * Partials the tuner has switched off: on the hub's Full Spectrum, and on the tuning screen, where a
     * partial taken off stays off through every strike of the note until a tap brings it back (Peter,
     * 22 Oct 2026: "Tapping a partial button is a deliberate choice and should not automagically be
     * changed back"). Since 1 Nov 2026 each note keeps its own: a partial taken off a note is still off when the
     * tuner comes back to that note (Peter: "this deactivation for the note must stay"); another note has its own,
     * and a new tuning starts with none.
     */
    val hiddenPartials: StateFlow<Set<Int>> = _hiddenPartials.asStateFlow()

    /** The partials taken off each note of this tuning, by key: the tuner's choice, kept until the tuning ends. */
    private val hiddenByNote = mutableMapOf<Int, Set<Int>>()

    /** The tuning screen's hidden partials set, and kept for the note on screen. */
    private fun hideOnNote(hidden: Set<Int>) {
        _hiddenPartials.value = hidden
        // what a tap took off, without the partials left out of the reading: those are kept with the tuning, and
        // come back when the tuner brings them back
        _tuning.value?.let { t -> val taps = hidden - excludedAt(t.midi); if (taps.isEmpty()) hiddenByNote.remove(t.midi) else hiddenByNote[t.midi] = taps }
    }

    // ---- the microphone lent, partials left out, an edition's lines kept with the tuning (12 Nov 2026) ----
    // Hooks for an edition, as the engine keeps the keys below A0: the free app uses none of them. An edition may lend
    // the microphone to a listener of its own, leave partials the tuner takes out of a key's reading out, and keep lines
    // of its own with the tuning.

    @Volatile private var lent: ((FloatArray) -> Unit)? = null

    /**
     * The microphone lent to [listener] from the next buffer on: while it is lent, nothing else of the engine hears
     * (no sample, no note recorded as tuned). Null gives it back.
     */
    fun lend(listener: ((FloatArray) -> Unit)?) { lent = listener }

    private val _leftOut = MutableStateFlow<Map<Int, Set<Int>>>(emptyMap())
    /** The partials left out of a key's reading, by key: not read, no band on the tuning screen. Kept with the tuning. */
    val leftOut: StateFlow<Map<Int, Set<Int>>> = _leftOut.asStateFlow()

    private fun excludedAt(midi: Int): Set<Int> = _leftOut.value[midi].orEmpty()

    /** Partial [k] of [midi] out of its reading, or back in: the tuner's choice. */
    fun excludePartial(midi: Int, k: Int, out: Boolean) {
        val now = excludedAt(midi).let { if (out) it + k else it - k }
        _leftOut.value = if (now.isEmpty()) _leftOut.value - midi else _leftOut.value + (midi to now)
        applyExclusions()
        saveSession()
    }

    /** Every partial of [midi] left out, back in. */
    fun bringBack(midi: Int) {
        _leftOut.value = _leftOut.value - midi
        applyExclusions()
        saveSession()
    }

    private val _editionLines = MutableStateFlow<List<String>>(emptyList())
    /** Lines an edition keeps with the tuning, written and read back as they are (SessionSnapshot.editionLines). */
    val editionLines: StateFlow<List<String>> = _editionLines.asStateFlow()

    /** The edition's lines, replaced, and the tuning saved with them. */
    fun keepEditionLines(lines: List<String>) {
        _editionLines.value = lines
        saveSession()
    }

    private fun saveSession() { onSessionChanged?.let { save -> snapshot()?.let(save) } }

    /** The partial a note is read on: its listened one, unless the tuner took that out, then the lowest left in. */
    private fun readOn(midi: Int, listened: Int): Int {
        val out = excludedAt(midi)
        if (listened !in out) return listened
        return _targets.value.map { it.k }.filter { it !in out }.minOrNull() ?: listened
    }

    /** The note on screen with its partials taken out as the checks say, at once. */
    private fun applyExclusions() {
        val t = _tuning.value ?: return
        val lk = readOn(t.midi, t.listening.k)
        _hiddenPartials.value = hiddenByNote[t.midi].orEmpty() + excludedAt(t.midi)
        _shownPartials.value = if (_settings.value.strobeOne) setOf(lk)
            else (_targets.value.map { it.k } + lk).toSet() - (_hiddenPartials.value - lk)
        setActive(if (_activePartial.value in excludedAt(t.midi)) lk else _activePartial.value)
        wantShown()
    }

    private val _shownPartials = MutableStateFlow(setOf(1))
    /** Partials displayed on the tuning screen's Full Spectrum; the listened one is always among them. */
    val shownPartials: StateFlow<Set<Int>> = _shownPartials.asStateFlow()

    private val _activePartial = MutableStateFlow(1)
    /** The partial being read: the note's listened partial, or one the tuner tapped for this note. */
    val activePartial: StateFlow<Int> = _activePartial.asStateFlow()

    private val _suggested = MutableStateFlow<Int?>(null)
    /** The note's listened partial: what the partial row points to. */
    val suggested: StateFlow<Int?> = _suggested.asStateFlow()

    private val _targetHz = MutableStateFlow(DEFAULT_REFERENCE_HZ)
    /** The first partial's place when the note is on target (on the hub: the reference). */
    val targetHz: StateFlow<Double> = _targetHz.asStateFlow()

    private val _targets = MutableStateFlow<List<PredictedPartial>>(emptyList())
    /** Where the current note's partials sit when it is on target. */
    val targets: StateFlow<List<PredictedPartial>> = _targets.asStateFlow()

    fun toggleFullSpectrum() {
        _fullSpectrum.value = !_fullSpectrum.value
        _hiddenPartials.value = emptySet()
        val t = _tuning.value ?: return
        val k = t.listening.k
        // what fits the readout column: the listened partial and the lowest of the rest
        _shownPartials.value = if (_fullSpectrum.value) (_targets.value.map { it.k }.filter { it != k }.take(MAX_SHOWN - 1) + k).toSet() else setOf(k)
        setActive(k)
        wantShown()
    }

    fun tapPartial(k: Int) {
        val t = _tuning.value
        if (t == null) {
            // the A4 page: every partial the strike showed is drawn, and a tap takes one out or brings it
            // back; partial 1 is the pitch itself and always stays (Peter, 22 Oct 2026)
            val hidden = _hiddenPartials.value
            if (k != 1 && k in _liveAudible.value) _hiddenPartials.value = if (k in hidden) hidden - k else hidden + k
            return
        }
        val listened = t.listening.k
        val shown = _shownPartials.value
        when {
            // the listened partial is always shown; a tap only makes it active
            k == listened -> setActive(k)
            // one tap adds a partial and reads it ...
            k !in shown -> {
                val available = _targets.value.map { it.k }.toSet() + _liveAudible.value
                if (k !in available) return
                hideOnNote(_hiddenPartials.value - k)
                _shownPartials.value = shown + k
                setActive(k)
                wantShown()
            }
            // ... and one tap removes it again, and it stays off: the next strike builds the shown
            // partials less the hidden ones (until 22 Oct 2026 it came back with the next strike)
            else -> {
                hideOnNote(_hiddenPartials.value + k)
                _shownPartials.value = shown - k
                if (_activePartial.value == k) setActive(listened)
                wantShown()
            }
        }
    }

    /** Readout column: the tapped line's partial becomes the one read. */
    fun activatePartial(k: Int) {
        if (k in _shownPartials.value) { setActive(k); wantShown() }
    }

    /**
     * Full Spectrum: every shown partial is read by its own phase reader on
     * its own target (docs/ENGINE.md §2) — never by the finder, whose place
     * for a partial jumps by tenths of a hertz from one window to the next
     * on three unmuted strings. The finder only says which partials are
     * there to be tapped.
     */
    /**
     * The shown partials: what each aims at ([targets]) and where its reader
     * listens ([listen]). The two are the same until the strike says the
     * string stands somewhere else — see [heardHz].
     */
    private class WantedSet(val targets: Map<Int, Double>, val generation: Int, val listen: Map<Int, Double> = targets)
    @Volatile private var wantedSet: WantedSet? = null
    private var shownGen = 0

    private fun wantShown() {
        val t = _tuning.value ?: run { wantedSet = null; return }
        val active = _activePartial.value
        val map = _shownPartials.value.filter { it != active }.associateWith { targetOf(t, it) }
        wantedSet = WantedSet(map, ++shownGen, map.mapValues { (k, hz) -> heardHz[k] ?: hz })
    }

    private fun setActive(k: Int) {
        _activePartial.value = k
        val t = _tuning.value ?: return
        val target = targetOf(t, k)
        wanted = Wanted(target, k, ++generation, heardHz[k] ?: target)
    }

    /**
     * Where this note's partials were last heard to stand, by k — not what
     * they are tuned to. A reader has to listen where the string is or it
     * hears nothing: at 45 cents below its target a string lies outside every
     * reader's band, and the screen had nothing to draw but the coarse word
     * "flat" (Peter at the piano, 4 Oct 2026, 17:11). This is a place to
     * listen and never a reading: what the tuner sees is read from the sound
     * now sounding, and these places are forgotten when the note changes.
     */
    private var heardHz: Map<Int, Double> = emptyMap()

    /**
     * Which partials of this note have been heard beating, and on how many
     * separate strikes. A single strike's judgement is not a false beat
     * (FalseBeatTally): emptied when the note changes.
     */
    private val falseBeats = FalseBeatTally()
    /** The tally's claims as last kept on the note's measurement, so a claim is written once when it appears. */
    private var keptClaims: List<FalseBeat> = emptyList()
    /** The note [keptClaims] are of. */
    private var keptClaimsMidi = -1

    /**
     * The string being tuned sounds alone, its partners muted: a beat it makes is its own, and the
     * tuning screen tallies its false beats as sampling does and keeps them with the note. Set by
     * an edition that knows (23 Oct 2026); off, a beat while tuning may be another string's of the
     * key and nothing is tallied (FALSE-BEATS §15).
     */
    @Volatile var referenceAlone: Boolean = false

    /**
     * The string's false beats as sampling has claimed them so far, for [midi] when it is the
     * note the tally is kept on; nothing for any other.
     */
    private fun factsOf(midi: Int): List<FalseBeat> =
        if (_tuning.value?.midi == midi) falseBeats.claims() else emptyList()

    /**
     * The claims made while sampling become the string's facts the moment they are made. The
     * caught string's measurement carries them (Accept keeps it), and a note the session already
     * holds -- an accepted sample, or A4 the reference, which the strikes do not re-measure --
     * is kept again with them on its own f1 and B. Nothing else of the measurement changes.
     */
    private fun keepFacts(s: TuningSession, midi: Int, claims: List<FalseBeat>) {
        keptClaimsMidi = midi
        caught?.takeIf { it.midi == midi }?.let { c -> c.measurement = c.measurement?.copy(falseBeats = claims) }
        s.measurements[midi]?.let { s.keep(it.copy(falseBeats = claims)) }
        onSessionChanged?.let { save -> snapshot()?.let(save) }
    }

    /**
     * The predicted partials moved bodily so that partial [k] lands on [targetHz]:
     * the string's own partial ratios kept, the note placed where it is being tuned.
     * Scaling every partial by one factor keeps the ratios exact, which is what a
     * string is; recomputing them from a shifted f1 would not.
     */
    private fun anchored(partials: List<PredictedPartial>, k: Int, targetHz: Double): List<PredictedPartial> {
        val at = partials.firstOrNull { it.k == k }?.hz ?: return partials
        if (at <= 0.0 || targetHz <= 0.0) return partials
        val factor = targetHz / at
        if (abs(1200.0 * kotlin.math.ln(factor) / kotlin.math.ln(2.0)) < 0.001) return partials
        return partials.map { it.copy(hz = it.hz * factor) }
    }

    /** The target of partial [k] of the note on screen: the listened partial's own, any other placed by the string's model. */
    /**
     * Where partial [k] of the note on screen ([t]) stands on its target, Hz: the partial listened to at the
     * target, a shown partial at its own target, any other from the target f1 and the string's B. Public since
     * 5 Nov 2026 so that a screen beside the strobe reads the engine's rule rather than repeating it
     * (Amendment 3: two places that work out the same number, one of them wrong one day).
     */
    fun targetOf(t: TuningView, k: Int): Double =
        if (k == t.listening.k) t.listening.targetHz
        else _targets.value.firstOrNull { it.k == k }?.hz ?: (k * t.targetHz * Inharmonicity.ratio(k, t.b))

    // ---- The session ----

    /** What the tuning screen shows for the current note. */
    data class TuningView(
        val midi: Int,
        /** What is listened to and where it must sit. */
        val listening: TuningSession.Listening,
        /** The first partial's place when the note is on target, Hz. */
        val targetHz: Double,
        /** The inharmonicity the other partials are placed with. */
        val b: Double,
        /** Lowest note of the session. */
        val lowestMidi: Int,
        /** Notes already measured: sampled or tuned. */
        val measured: Set<Int>,
        /** Notes tuned ([TuningSession.tuned]): A4 and what was recorded after the sampling; the progress's green. */
        val tuned: Set<Int> = emptySet(),
        /**
         * Every tuned note's first partial, as cents from equal
         * temperament on this session's A4: the tuning as executed.
         */
        val deviations: Map<Int, Double>,
        /** The curve this piano's measured inharmonicity asks for: every key, cents from equal temperament. */
        val curve: Map<Int, Double> = emptyMap(),
        /** True once the temperament octave is tuned throughout. */
        val temperamentComplete: Boolean,
        /**
         * True when A4 was measured from the piano in this session. False means the
         * reference is DEFAULT_REFERENCE_HZ, assumed, and every target on the screen
         * stands wherever that assumption puts it -- on a piano at 439.4 Hz, 2.3
         * cents sharp of the instrument, which is of the order a tuner is working
         * to. An assumed reference is not a measurement and the screen must say so.
         */
        val referenceMeasured: Boolean = false,
        /** Lowest and highest note the arrows may reach. */
        val stepLowMidi: Int,
        val stepHighMidi: Int,
        /** True once every note of the session is tuned. */
        val complete: Boolean,
        /** Sampling: single strings across the range, before tuning. */
        val sampling: Boolean = false,
        /** Whether an earlier step can still be gone back to ([TuningSession.canStepBack]). */
        val canStepBack: Boolean = false,
        /**
         * Sampling: how many strings besides A4 are in, how many keys the sampling takes and how many of them are in, and
         * whether Done may end it (TuningSession.required, 29 Nov 2026).
         */
        val samplesIn: Int = 0,
        val samplesNeeded: Int = 0,
        val requiredIn: Int = 0,
        val samplingReady: Boolean = false,
        /** Sampling: the keys the sampling takes, and those of them not sampled yet, red until each is in. */
        val required: List<Int> = emptyList(),
        val missing: List<Int> = emptyList(),
        /** Sampling: the key caught from the last strike, and whether Accept has kept it. */
        val caught: Int? = null,
        val caughtAccepted: Boolean = false,
        /** Sampling: how far the caught string's measurement has got (TuningController.SAMPLE_STEP_HOPS). */
        val caughtMeasured: Measured = Measured.MEASURING,
        /** Sampling: kept strings whose measurement the next strike cut short. */
        val sampledShort: Set<Int> = emptySet(),
        /** True once the curve stands on enough strings for computed targets. */
        val curveReady: Boolean = false,
        /** The strings sampled so far (for the sampling screen's row). */
        val sampled: Set<Int> = emptySet(),
        /** The strobe's pace at this key: 1, or under it in the treble, where the bands move at the pin's pace (PinPace). */
        val pace: Double = 1.0,
        /**
         * The key the last catch made green, and how many catches this tuning has had (25 Nov 2026): a key struck and caught
         * again is green already, so an edition that waits for the catch (Plus's red dots) is told by the count, not the set.
         */
        val lastTuned: Int? = null,
        val tunedStrikes: Long = 0,
    )

    private var session: TuningSession? = null

    /**
     * The two bars above C6 (OctaveBars, an experiment, 16 Nov 2026): the key on screen, the key an octave below, that key
     * as read now while it sounds alone ([refHz], null when it does not), the target it is read against, and whether a
     * strike of it has set the key's target ([taken]). Each bar shows one pitch per strike, held after the sound (StrikePitch,
     * 18 Nov 2026): the key's partial [keyK] against [keyTargetHz] ([held]), and the key below's partial 1 against
     * [refTargetHz] ([refHeld]).
     */
    data class OctaveView(
        val midi: Int, val refMidi: Int, val refHz: Double?, val refTargetHz: Double, val taken: Boolean,
        val held: StrikePitch.Value? = null, val keyTargetHz: Double = 0.0, val keyK: Int = 1,
        val refHeld: StrikePitch.Value? = null,
        /** Whether the key below sets the key's target under the edition's rule ([octaveRule]); else drawn to compare only. */
        val referenced: Boolean = true,
        /** The bars' place on a key the rule gives no bars, nothing read ([OctaveRule.placeOnly]). */
        val placeOnly: Boolean = false,
        /**
         * The key below as it was tuned in this session: its partial 1 as recorded when its strobe stood still, the stiff
         * left bar, and the source of the key's target (Peter, 18 Nov 2026, 21:19: "a fixed place that represents the tuned
         * note ... The constant is a measured value, so we can make it a stiff bar that represents what was tuned before").
         * Null while the key below is not tuned; then a strike of it sets the target, as from 16 Nov.
         */
        val refTunedHz: Double? = null,
    )

    private val _octave = MutableStateFlow<OctaveView?>(null)

    /** An edition's rule for the two bars ([OctaveRule]); the bars as they came on 16 Nov 2026 until one is handed in. */
    var octaveRule: OctaveRule = OctaveRule.Default
    /** Null below C#6, while sampling, or with the two bars switched off. */
    val octave: StateFlow<OctaveView?> = _octave.asStateFlow()

    /** The key below [note], read alone over [refHz], sets [note]'s target (OctaveBars). */
    private fun takeOctaveReference(note: Int, refHz: Double) {
        val s = session ?: return
        if (s.sampling || s.current != note || !octaveRule.referenced(note)) return
        val ref = OctaveBars.refOf(note)
        val asked = s.curveTargetF1(ref) * 2.0.pow((s.editionOffset(ref) + s.temperamentCents(ref)) / 1200.0)
        s.octaveShiftCents = s.octaveShiftCents + (note to TuningSession.centsOff(refHz, asked))
        publish(s)
    }

    private val _tuning = MutableStateFlow<TuningView?>(null)
    /** Null on the hub, before A4 is set; the note being tuned after. */
    val tuning: StateFlow<TuningView?> = _tuning.asStateFlow()

    /** The session's measurements so far (A4 first). */
    fun measurements(): Map<Int, NoteMeasurement> = session?.measurements ?: emptyMap()

    /** Called whenever the session changes (Done, a step, a new A4); the app saves it. */
    var onSessionChanged: ((SessionSnapshot) -> Unit)? = null

    /** The session as it stands, or null on the hub before A4 is set. */
    fun snapshot(): SessionSnapshot? {
        val s = session ?: parked ?: return null
        return SessionSnapshot(
            savedAtMs = clock(),
            a4Hz = _referenceA4Hz.value,
            currentMidi = s.current,
            measurements = s.measurements.values.toList(),
            sampling = s.sampling,
            basis = s.frozenBasis,
            offsets = s.targetOffsetCents,
            tuned = s.tuned,
            stretch = tuningStretch,
            leftOut = _leftOut.value,
            editionLines = _editionLines.value,
        )
    }

    /**
     * Lays an offset in cents per key over the targets (TuningSession.targetOffsetCents): the strobe then
     * stands still where the edition asks, on every note it names. An empty map takes them off. The free
     * edition never calls this; Pro's pitch raise does (24 Oct 2026).
     */
    fun setTargetOffsets(offsets: Map<Int, Double>) {
        val s = session ?: return
        s.targetOffsetCents = offsets
        publish(s)
    }

    /**
     * The first partial [midi] is to have when tuned, as the stretch computes it from the sampling, without
     * any offset; null while sampling or without a session. Pro's pitch raise measures how far each sampled
     * string stands from it (24 Oct 2026).
     */
    fun computedTargetF1(midi: Int): Double? {
        val s = session ?: return null
        if (s.sampling || !s.curve.ready) return null
        return s.curveTargetF1(midi)
    }

    /**
     * Where partial [k] of [midi] stands when the key is on its computed target, with the inharmonicity that target
     * was computed with (the sampling's, Rule 9); null while sampling or without a session. Pro's aural companion
     * takes an interval's beat on target from two keys' partials here (2 Nov 2026), so that no second B stands
     * beside the engine's.
     */
    fun computedPartialHz(midi: Int, k: Int): Double? {
        val s = session ?: return null
        if (s.sampling || !s.curve.ready) return null
        return s.targetPartialHz(midi, k)
    }

    /** The offsets in force over the targets, cents by key; empty without a session or an edition's offsets. */
    fun targetOffsets(): Map<Int, Double> = session?.targetOffsetCents ?: emptyMap()

    /**
     * "New Tuning": no session; the next Done on the hub defines A4 afresh. [keepLeftOut]: the partials left out and the
     * edition's lines made before this tuning began go with it (made from the hub with nothing to continue); a tuning
     * replaced takes its own.
     */
    fun resetSession(keepLeftOut: Boolean = false) {
        if (!keepLeftOut) { _leftOut.value = emptyMap(); _editionLines.value = emptyList() }
        parked = null
        hubA4 = null
        a4Kept = null
        _a4Status.value = A4Status(null, false)
        shortSamples.clear()
        tuningStretch = null
        _settings.value = defaults
        leaveSession()
    }

    /** The screen emptied of the session it was showing. */
    private fun leaveSession() {
        caught = null
        session = null
        _tuning.value = null
        _reading.value = null
        _octave.value = null
        _liveHz.value = null
        _shownPartials.value = setOf(1)
        _activePartial.value = 1
        _fullSpectrum.value = false
        _hiddenPartials.value = emptySet()
        hiddenByNote.clear()
        _suggested.value = null
        _targets.value = emptyList()
        _targetHz.value = _referenceA4Hz.value
        wanted = null
        wantedSet = null
        generation++
    }

    /**
     * The session stepped back from, while the tuner is on the A4 step ([backToA4]): every sample and the tuning's
     * stretch wait in it, and Done on that step takes it up again. Saved with the session in the meantime ([snapshot]).
     */
    @Volatile private var parked: TuningSession? = null

    /**
     * From the tuning back to the sampling, every sample kept (Peter, 9 Nov 2026), until a note has been tuned
     * ([TuningSession.canStepBack]). False when it cannot.
     */
    fun backToSampling(): Boolean {
        val s = session ?: return false
        if (!s.reopenSampling()) return false
        caught = null
        publish(s)
        return true
    }

    /**
     * Back to the A4 step, from the sampling or, until a note has been tuned, from the tuning: nothing measured is lost
     * and A4 may be set to another pitch (a sample's inharmonicity does not depend on it). Until 9 Nov 2026 setting A4
     * again threw every sample away. A4's last measurement stays, so Done is open without a new strike. False when it cannot.
     */
    fun backToA4(): Boolean {
        val s = session ?: return false
        if (!s.sampling && !s.reopenSampling()) return false
        a4Kept = s.measurements[TuningSession.MIDI_A4] ?: a4Kept
        hubA4 = null
        _a4Status.value = A4Status(null, a4Kept != null)
        parked = s
        leaveSession()
        return true
    }

    /** Continues a saved session: A4, every measured note, the note the tuner was on. */
    fun restore(snap: SessionSnapshot) {
        session = null
        parked = null
        _leftOut.value = snap.leftOut
        _editionLines.value = snap.editionLines
        shortSamples.clear()
        setReference(snap.a4Hz)
        // the stretch saved with the tuning; a file from before 5 Nov 2026 has none and takes the defaults in force,
        // which it keeps from then on
        tuningStretch = snap.stretch ?: defaults.stretch()
        _settings.value = defaults.withStretch(tuningStretch!!)
        val s = TuningSession(_referenceA4Hz.value, _settings.value)
        for (m in snap.measurements) if (m.midi in s.notes) s.record(m)
        // the basis saved with the session; a file from before 11 Oct 2026 has none, and its
        // measurements, tuned notes among them, become the basis -- the best that file can say
        if (!snap.sampling) s.finishSampling(snap.basis)
        // the notes tuned; a file from before 25 Oct 2026 does not say, and the notes measured outside
        // the sampling's basis are taken for them -- a sampled note tuned since is recorded when struck again.
        // A file saved while sampling has nothing tuned but A4: until 27 Oct 2026 such a file, which has no
        // basis yet, had every sampled key taken for a tuned one
        s.restoreTuned(snap.tuned ?: if (snap.sampling) emptySet() else (s.measurements.keys - snap.basis.orEmpty().keys))
        s.targetOffsetCents = snap.offsets
        val resume = snap.currentMidi.takeIf { s.selectable(it) }
            ?: s.next()?.takeIf { s.selectable(it) }
            ?: TuningSession.MIDI_A4
        s.select(resume)
        session = s
        publish(s)
    }

    /** Tuning screen: tune [midi] next (any note of the session, A4 included). */
    fun selectNote(midi: Int) {
        val s = session ?: return
        if (!s.selectable(midi) || midi == s.current) return
        s.select(midi)
        publish(s)
    }

    /** Arrows: one semitone down (-1) or up (+1), within the range. */
    fun stepNote(delta: Int) {
        val s = session ?: return
        val to = s.stepped(delta)
        if (to == s.current) return
        s.select(to)
        publish(s)
    }

    /** After Done: the next note of the walk. */
    private fun advance(s: TuningSession) {
        s.next()?.let { s.select(it) }
        publish(s)
    }

    /**
     * The reader goes where the string is: a string as it stands may lie
     * outside the band around the place its target asks for, and a reader
     * aimed at the target then hears nothing at all.
     *
     * While sampling there is no target — the string is what is being
     * measured — so the whole aim moves to it. While tuning the target
     * stands, because the target is what the tuner is pulling the string
     * towards, and only the place the readers listen at moves; the cents on
     * screen are worked out from the two absolute frequencies and so say how
     * far the string is from its target, however far away it stands. Every
     * partial of a string standing this far flat stands that far flat
     * (Rule 1: a bell is not pitch dependent), so they are all moved by the
     * one ratio, and the strike's own measured series replaces these places
     * with where it actually heard each partial as soon as it arrives. A
     * place to listen is not a reading and never reaches the screen.
     *
     * Earned at the piano, 4 Oct 2026, 17:11 (Peter): "In the beginning
     * there was nothing except 'flat'. Only when tuning up did the bells
     * appear" — a string 45 cents below its target was outside every one of
     * the ±25 cent bands, so the picture had nothing to draw.
     */
    private fun followCoarse(w: Wanted, coarseCents: Double) {
        val t = _tuning.value ?: return
        val f = 2.0.pow(coarseCents / 1200.0)
        if (t.sampling) {
            val hz = w.hz * f
            wanted = Wanted(hz, w.k, ++generation)
            _reading.value = Reading(w.k, null, hz, live = false, settling = false, coarseCents = null)
            return
        }
        // and only once the engine has named the sounding key as the note on screen.
        // COARSE_CENTS is 120, wider than a semitone, so a peak that far from the target is
        // as likely to be the neighbouring key sounding as this string standing flat: left
        // to follow it the reader locks onto the neighbour, reads it as this note
        // (Amendment 3), and the screen stops following to the key actually struck, because
        // it follows only while the note on screen is not being read. The key identifier is
        // what tells the two apart, so nothing moves until it has positively named this
        // note. Measured on the 22 Sept walk across the range: 79 of 80 keys followed
        // before 4 Oct, 65 with the readers following any coarse peak, 79 again with this.
        if (_heardMidi.value != session?.current) return
        val place = w.hz * f
        // already listening where the string is: nothing to move, and moving every hop
        // would restart the readers' memory for as long as the string stood off its target
        if (abs(TuningSession.centsOff(place, w.listenHz)) <= PhaseReader.DEFAULT_BAND_CENTS / 2) return
        heardHz = (_shownPartials.value + w.k).associateWith { targetOf(t, it) * f }
        wanted = Wanted(w.hz, w.k, ++generation, place)
        wantShown()
    }

    /**
     * A note recorded from the still strobe reaches the view -- measured, its deviation, the
     * range complete or not -- without a publish: a publish would mint a generation and place
     * this note's targets from its own measured B while the tuner is still on it, moving the
     * listened partial's target by the B difference (8.5 c on the F3 of the test) and resetting
     * the shown readers mid-strike. The measured B takes effect when the note is next selected,
     * as every measured note's does.
     */
    private fun recorded(s: TuningSession) {
        lastTuned = _tuning.value?.midi; tunedStrikes++
        _tuning.value = _tuning.value?.copy(
            lastTuned = lastTuned, tunedStrikes = tunedStrikes,
            measured = s.measurements.keys.toSet(),
            tuned = s.tuned,
            deviations = deviationsOf(s),
            complete = s.nextUntuned() == null,
        )
        onSessionChanged?.let { save -> snapshot()?.let(save) }
    }

    /** The tuned notes' first partials, cents from equal temperament: the piano as tuned, never as sampled (25 Oct 2026). */
    private fun deviationsOf(s: TuningSession): Map<Int, Double> =
        s.measurements.filterKeys { it in s.tuned }.mapValues { (m, v) -> TuningSession.centsOff(v.f1Hz, TuningSession.targetF1(m, s.a4Hz)) }

    /** The strobe's mode the shown partials were last set for ([publish]). */
    private var shownMode: at.clavierhaus.claviertuner.settings.StrobeMode? = null

    /** [TuningView.lastTuned] and [TuningView.tunedStrikes]. */
    private var lastTuned: Int? = null
    private var tunedStrikes = 0L

    private fun publish(s: TuningSession) {
        val midi = s.current
        val listening = s.listening(midi)
        val b = s.predictedB(midi)
        val f1 = s.targetF1Of(midi, b)
        val noteChanged = midi != _tuning.value?.midi
        val view = TuningView(
            midi = midi,
            listening = listening,
            targetHz = f1,
            b = b,
            lowestMidi = s.lowMidi,
            measured = s.measurements.keys.toSet(),
            tuned = s.tuned,
            deviations = deviationsOf(s),
            // The tuning this piano's own inharmonicity asks for, every key of the
            // range, in cents from equal temperament. It is the curve the targets
            // are already taken from -- built from the B of the strings that were
            // sampled, not from a stretch table -- and until now it was computed for
            // every note and shown for none, while Progress drew only how far the
            // notes measured so far stand from equal temperament, which is a result
            // and not a target. Empty until the curve has enough samples to stand on.
            curve = if (!s.curve.ready) emptyMap() else
                (s.lowMidi..TuningSession.MIDI_C8).associateWith { m ->
                    TuningSession.centsOff(s.curveTargetF1(m), TuningSession.targetF1(m, s.a4Hz)) + s.temperamentCents(m)
                },
            temperamentComplete = s.temperamentComplete,
            referenceMeasured = s.measurements.containsKey(TuningSession.MIDI_A4),
            lastTuned = lastTuned, tunedStrikes = tunedStrikes,
            stepLowMidi = s.stepLowMidi,
            stepHighMidi = s.stepHighMidi,
            complete = s.nextUntuned() == null,
            sampling = s.sampling,
            canStepBack = s.canStepBack,
            samplesIn = s.samplesIn,
            samplesNeeded = s.samplesNeeded,
            requiredIn = s.requiredIn,
            samplingReady = s.samplingReady,
            required = s.required,
            missing = s.missing,
            caught = caught?.midi,
            caughtAccepted = caught?.accepted == true,
            caughtMeasured = caught?.state ?: Measured.MEASURING,
            sampledShort = shortSamples.filter { it in s.measurements }.toSet(),
            curveReady = s.curve.ready,
            sampled = s.measurements.keys.filter { it != TuningSession.MIDI_A4 }.toSet(),
            pace = at.clavierhaus.claviertuner.picture.PinPace.of(midi) { m -> s.predictedB(m) },
        )
        _targetHz.value = f1
        // Every partial of the note is placed from the one being tuned, not from the
        // curve's f1 for the note. The two are not the same number: the listened
        // partial's target comes from the interval it must make (a beatless 4:2 to
        // the octave below, say), the curve's f1 from the note's own place on the
        // curve, and they differ by the width the tuner asked for. Left unanchored
        // the table contradicted the bell -- partial 4 shown 0.8 Hz from the target
        // it was actually being tuned to -- and the partials of one clean string
        // scattered over 2.5 cents (30 Sept 2026).
        _targets.value = anchored(
            s.predictedPartials(midi, highestPartial(f1).coerceAtLeast(listening.k)),
            listening.k, listening.targetHz,
        )
        _tuning.value = view
        _suggested.value = listening.k
        // the strobe's mode changed beside the strobe (StrobeMode, 31 Oct 2026): the note on screen takes it at once.
        // Until then the shown partials were set only when the note changed, and switching to one band left the
        // note on screen with every strobe until the next note
        val modeChanged = _settings.value.strobeMode != shownMode
        shownMode = _settings.value.strobeMode
        // the partial read: the listened one, unless the tuner left it out (10 Nov 2026)
        val lk = readOn(midi, listening.k)
        if (modeChanged && !noteChanged) {
            _shownPartials.value = if (_settings.value.strobeOne) setOf(lk)
                else (_targets.value.map { it.k } + lk).toSet() - _hiddenPartials.value
        }
        if (noteChanged) {
            _liveHz.value = null
            _fullSpectrum.value = false
            // the note's own partials taken off, if the tuner took any off it before (1 Nov 2026), and the partials
            // left out of its reading (10 Nov 2026)
            _hiddenPartials.value = hiddenByNote[midi].orEmpty() + excludedAt(midi)
            // every partial the note can carry is read, on every note: the tuning screen is
            // one picture of them all (docs/UI.md), not a mode that shows one and a mode that
            // shows six. Until 3 Oct 2026 only the listened partial was read outside Full
            // Spectrum, and the picture of a sounding string stood empty.
            // one band (TunerSettings.strobeOne): the octave's partial alone; a tap still adds another
            _shownPartials.value = if (_settings.value.strobeOne) setOf(lk) else (_targets.value.map { it.k } + lk).toSet() - (_hiddenPartials.value - lk)
            _activePartial.value = lk
        } else if (_activePartial.value !in _targets.value.map { it.k } && _activePartial.value != lk) {
            _activePartial.value = lk
        }
        val k = _activePartial.value
        if (noteChanged) { heardHz = emptyMap(); falseBeats.clear(); keptClaims = emptyList() }
        val target = targetOf(view, k)
        wanted = Wanted(target, k, ++generation, heardHz[k] ?: target)
        _reading.value = Reading(k, null, target, live = false, settling = false, coarseCents = null)
        if (noteChanged) { _livePartials.value = emptyList(); _liveAudible.value = emptySet(); levels = emptyMap() }
        wantShown()
        onSessionChanged?.let { save -> snapshot()?.let(save) }
    }

    // ---- Done and leaving ----

    /*
     * Leaving a key records nothing (Peter, 25 Nov 2026: "Tone is measured and the moment it's 'caught' it should
     * disappear"; "They need to turn green the moment they are caught. Right now one has to move to the next note").
     * From 22 Sept a key left was kept as done when its partial had been read within 30 c of target in the last 3 s:
     * green came late, on leaving, and without the tuner's tolerance. A key turns green only when it is caught -- the
     * strobe still within the tolerance, or above C6 the strike's pitch within it -- or by Done.
     */

    /**
     * "Done".
     *
     * On the hub: the A4 string's reading, to 0.1 Hz, becomes the reference;
     * the string is measured and kept, and the session moves on. Returns the
     * reference.
     *
     * While tuning: only while the partial read matches its target. The
     * string is measured and kept; the session moves to the next note.
     * Returns the reading, or null if refused.
     */
    fun acceptLive(): Double? {
        val t = _tuning.value
        if (t == null) {
            // the A4 string as its last strike measured it in full, sounding now or not (HubA4); nothing
            // until one is measured
            val m = a4Kept ?: return null
            // stepped back to this step: the session is taken up again, its samples and its stretch as they were
            parked?.let { s ->
                parked = null
                s.a4Hz = _referenceA4Hz.value
                s.record(m)
                session = s
                advance(s)
                return _referenceA4Hz.value
            }
            // the reference is the pitch the tuner chose on the sampling page and tuned the string to,
            // not the string as it happens to stand: until 5 Oct 2026 this overwrote his choice with
            // the reading, so there was never a pitch to aim at (Peter, 15:55)
            // a new tuning takes its stretch from the defaults (5 Nov 2026)
            tuningStretch = defaults.stretch()
            _settings.value = defaults.withStretch(tuningStretch!!)
            val s = TuningSession(_referenceA4Hz.value, _settings.value)
            s.record(m)
            session = s
            advance(s)
            return _referenceA4Hz.value
        }
        val s = session ?: return null
        if (s.sampling) {
            // Accept: the string caught from the last strike, as it was measured, is kept
            val c = caught ?: return null
            if (c.state != Measured.MEASURED) return null
            val m = c.measurement ?: return null
            if (!s.record(m)) return null
            c.accepted = true
            if (c.state == Measured.SHORT) shortSamples += c.midi else shortSamples -= c.midi
            publish(s)
            return c.f1
        }
        if (!matchedNow()) return null
        val r = _reading.value ?: return null
        val hz = r.hz ?: return null
        measureNote(t, r.k, hz)?.let { if (s.record(it)) { lastTuned = t.midi; tunedStrikes++ } }
        advance(s)
        return hz
    }

    /**
     * Undo of a sampled note (the sampling page's keyboard): its measurement
     * leaves the session; struck again, the key is caught afresh and Accept
     * keeps it. A4, the reference, is not taken back here. True when a
     * sample was removed.
     */
    fun forgetSample(midi: Int): Boolean {
        val s = session ?: return false
        if (!s.forget(midi)) return false
        if (caught?.midi == midi) caught = null
        publish(s)
        return true
    }

    /**
     * Cancel on the sampling page (Peter, 12 Oct 2026: "cancel automatically resets data caught by
     * a strike and requires new strike and new reading"): what the last strike caught is dropped --
     * its sample too, once Accept had taken it or a sampled key struck again had replaced its own
     * (A4, the reference, is never taken back here) -- and the false-beat tally of that note with
     * it, so the page waits for a new strike and a new reading. True when something was dropped.
     */
    fun cancelCaught(): Boolean {
        val s = session ?: return false
        if (!s.sampling) return false
        val c = caught ?: return false
        if (c.accepted && c.midi != TuningSession.MIDI_A4) s.forget(c.midi)
        caught = null
        falseBeats.clear(); keptClaims = emptyList()
        publish(s)
        return true
    }

    private val _samplingDone = MutableStateFlow(0)
    /**
     * How many times the sampling was ended with Done in this run: the tuning screen opens the window of the
     * tuning's settings when it moves (Peter, 29 and 31 Oct 2026: after A4 and the samples, the piano's size and
     * the octave types it recommends). A tuning restored past its sampling does not move it.
     */
    val samplingDone: StateFlow<Int> = _samplingDone.asStateFlow()

    /** Done while sampling: the sampling ends, the curve stands on what is in, the tuning begins. */
    fun finishSampling() {
        val s = session ?: return
        if (!s.sampling || !s.samplingReady) return
        s.finishSampling()
        caught = null
        publish(s)
        _samplingDone.value += 1
    }

    /** Done can be tapped: while tuning a live match, while sampling once enough strings are in. */
    fun doneReady(): Boolean {
        val s = session ?: return _liveHz.value != null
        if (s.sampling) return s.samplingReady
        return matchedNow()
    }

    /** Accept can be tapped: while sampling, a key caught and not yet kept. */
    fun acceptReady(): Boolean {
        val s = session ?: return false
        // once the string is measured, not before (Peter, 24 Oct 2026: a tester could accept a key a few
        // milliseconds after it was caught, before anything of it was measured)
        return s.sampling && caught?.let { it.measurement != null && !it.accepted && it.state == Measured.MEASURED } == true
    }

    /** Whether the partial read matches its target now (what Done asks). */
    fun matchedNow(): Boolean {
        val r = _reading.value ?: return false
        return r.live && TuningSession.matched(r.hz, r.targetHz, _settings.value.matchCents)
    }

    /**
     * The partials of the string that was just struck, placed where this strike
     * puts them, with the partial being tuned on its own target.
     *
     * The ratios between a string's partials are a property of the string and
     * are measured; they are not carried over from an earlier strike, an
     * earlier session, or the sampling pass. A stored table lets a strike made
     * hours ago furnish today's targets, and the screen then shows agreement or
     * disagreement that has nothing to do with the string now sounding.
     *
     * Measured on the 30 September recordings: the ratios repeat from strike to
     * strike on one string to within 0.04-0.11 cents over all twelve partials,
     * so deriving them afresh each time costs nothing in steadiness. Against
     * them a clean string's partials stand on one line, which is what the
     * display is for; against a table from another strike they scattered by
     * more than two cents.
     *
     * Returns null when the strike cannot be measured, and the caller then
     * leaves the model's prediction standing — an unmeasured string is read
     * against the model, as it always was.
     */
    private fun livePartials(t: TuningView): List<PredictedPartial>? {
        val k = t.listening.k
        val target = t.listening.targetHz
        if (target <= 0.0) return null
        val f1Guess = target / (k * Inharmonicity.ratio(k, t.b))
        val m = StringMeasure.measure(ringSnapshot(), audioSource.sampleRateHz, t.midi, f1Guess, t.b, timeMs = clock())
            ?: return null
        val list = m.partials.mapNotNull { p -> m.partialHz(p.k)?.let { PredictedPartial(p.k, it, p.levelDb) } }
        if (list.none { it.k == k }) return null
        return list
    }

    /**
     * The string of the note on screen, measured from the ring, with its
     * partial [k] as it was just read at [hz]: that partial was tuned, and
     * the reading is what the notes linked to it are tuned against. Null
     * when not even the first partial can be placed.
     *
     * In the bass section (the Stretch settings' bass page, below the temperament octave) partial 1 is not read
     * and the fundamental is placed from partials 2 and 3 ([StringMeasure.measure]'s readFundamental; Peter,
     * 12 Dec 2026, 16:14: "Drop the fundamental in reading, take p2 and p3"), unless partial 1 is the one tuned.
     */
    private fun measureNote(t: TuningView, k: Int, hz: Double, upToHop: Long = hops): NoteMeasurement? {
        val f1Guess = hz / (k * Inharmonicity.ratio(k, t.b))
        val all = ringSnapshot()
        val cut = ((hops - upToHop).coerceAtLeast(0) * HOP).coerceAtMost(all.size.toLong()).toInt()
        val readFundamental = _settings.value.regionOf(t.midi) != 0
        val m = StringMeasure.measure(all.copyOfRange(0, all.size - cut), audioSource.sampleRateHz, t.midi, f1Guess, t.b, timeMs = clock(), readFundamental = readFundamental)
        val f1 = m?.f1Hz ?: f1Guess
        val own = MeasuredPartial(k, TuningSession.centsOff(hz, k * f1), 0.0, 0.0)
        if (m == null) {
            val partials = if (k == 1 || !readFundamental) listOf(own) else listOf(MeasuredPartial(1, 0.0, 0.0, 0.0), own)
            return NoteMeasurement(t.midi, f1, t.b, 0.0, partials, clock())
        }
        val level = m.partials.firstOrNull { it.k == k }?.levelDb ?: 0.0
        // the reference string tuned alone: what the tally has claimed of it goes with it (referenceAlone)
        // and a note recorded again with the key's other strings sounding keeps what its string alone was found to do
        val facts = if (referenceAlone && keptClaimsMidi == t.midi) keptClaims else session?.measurements?.get(t.midi)?.falseBeats ?: m.falseBeats
        return m.copy(partials = (m.partials.filter { it.k != k } + own.copy(levelDb = level)).sortedBy { it.k }, falseBeats = facts)
    }

    // ---- Live input ----

    private val _heardMidi = MutableStateFlow<Int?>(null)
    /**
     * The key struck, as the note detector names it in the first moments of
     * a strike (the whole comb of partials, docs/ENGINE.md §5); null in
     * silence. The screen follows it ([TunerSettings.autoNote]) or names it.
     */
    val heardMidi: StateFlow<Int?> = _heardMidi.asStateFlow()

    /** What the reader is to be set on: [hz] of partial [k]; [generation] changes with every note or partial. */
    /** The partial being read: [hz] is what it is tuned to, [listenHz] where its reader listens for it. */
    private class Wanted(val hz: Double, val k: Int, val generation: Int, val listenHz: Double = hz)

    @Volatile private var wanted: Wanted? = null
    @Volatile private var generation = 0

    private class Shown(val hz: Double, val targetHz: Double, val k: Int, val hop: Long, val generation: Int)

    /**
     * Sampling: the string caught from the last strike — the key as the
     * identifier fitted it ([f1], [b]), measured from the ring
     * ([measurement], again once the decay is in), kept by Accept
     * ([accepted]). Struck again, the same key replaces its measurement and
     * stays accepted; another key starts afresh.
     */
    private class Caught(val midi: Int, val f1: Double, val b: Double, val strikeHop: Long, var measurement: NoteMeasurement?, var accepted: Boolean) {
        /** B of every measurement of this strike, a quarter second apart: whether more sound still changes it. */
        val history = ArrayList<Double>()
        var state = Measured.MEASURING
    }

    /** How far the caught string's measurement has got: still measuring, measured, or cut short by the next strike. */
    enum class Measured { MEASURING, MEASURED, SHORT }

    /** Sampled keys whose kept measurement was cut short by the next strike (shown so, until struck again in full). */
    private val shortSamples = HashSet<Int>()

    @Volatile private var caught: Caught? = null

    /**
     * A4 on the hub, measured from its strike as a sampled key is (Peter, 24 Oct 2026: Done stays green
     * once A4 is measured, the string sounding or not). Until then Done took the live reading at the
     * moment of the tap, and the tap on the glass is itself a strike to the microphone: the reading
     * restarted, stood empty for about 0.2 s, and a tap released inside it did nothing (a 5 ms transient
     * laid into the 225's A4, Boesendorfer_A4-C-s1, 22 Sept: no reading from 2.05 to 2.13 s).
     */
    private class HubA4(val strikeHop: Long, val f1: Double) {
        var measurement: NoteMeasurement? = null
        val history = ArrayList<Double>()
        var state = Measured.MEASURING
    }
    @Volatile private var hubA4: HubA4? = null
    /** The last A4 strike measured in full: what Done keeps. A strike after it replaces it only once measured itself. */
    @Volatile private var a4Kept: NoteMeasurement? = null

    /** A4 on the hub: how far the measurement of the last strike has got (null: none yet), and whether Done can keep one. */
    data class A4Status(val measured: Measured?, val ready: Boolean)
    private val _a4Status = MutableStateFlow(A4Status(null, false))
    val a4Status: StateFlow<A4Status> = _a4Status.asStateFlow()

    /** The hub's A4 strike measured again, a quarter second on; measured by the same rule as a sampled key ([stepCaught]). */
    private fun stepHubA4(a: HubA4, since: Long) {
        val sr = audioSource.sampleRateHz
        StringMeasure.measure(ringSnapshot(), sr, TuningSession.MIDI_A4, a.f1, timeMs = clock())?.let { m ->
            a.measurement = m
            a.history += m.b
        }
        val k = _settings.value.octaveTypeFor(TuningSession.MIDI_A4).low
        val back = (SAMPLE_STILL_HOPS / SAMPLE_STEP_HOPS).toInt()
        val still = a.history.size > back &&
            1200.0 / ln(2.0) * (k * k - 1) / 2.0 * abs(a.history.last() - a.history[a.history.size - 1 - back]) < SAMPLE_STILL_CENTS
        val windowFull = since * HOP >= (StringMeasure.SKIP_S + StringMeasure.LENGTH_S) * sr
        if (still || windowFull) {
            a.state = Measured.MEASURED
            a4Kept = a.measurement ?: NoteMeasurement(TuningSession.MIDI_A4, a.f1, 0.0, 0.0, listOf(MeasuredPartial(1, 0.0, 0.0, 0.0)), clock())
        }
        _a4Status.value = A4Status(a.state, a4Kept != null)
    }

    /**
     * What the hop decided and must publish, done at its end (18 Oct 2026). A publish mints a
     * generation, and the rest of the hop it falls in returns at the generation check (the note
     * may have changed): the clean partials and the bells then missed that hop of sound, and their
     * readers lost their phase across it. Sampling published twice per strike that way, at the catch
     * and at the remeasure, so a false beat standing at the detector's line on its first strike was
     * claimed or not by whether a hop was lost. Sampling's catch and its remeasure are published here.
     */
    private val afterHop = ArrayList<() -> Unit>()

    private fun runAfterHop() {
        if (afterHop.isEmpty()) return
        val todo = afterHop.toList()
        afterHop.clear()
        for (f in todo) f()
    }

    /** The key decided for a strike while sampling: caught, or the accepted key's measurement replaced. */
    private fun catchKey(fit: KeyIdentifier.Fit, strikeHop: Long) {
        val s = session ?: return
        if (!s.sampling || !s.selectable(fit.midi)) return
        // above G6 a string is not sampled: its B does not repeat there (TunerSettings.SAMPLE_HIGHEST_MIDI)
        if (fit.midi > TunerSettings.SAMPLE_HIGHEST_MIDI) return
        // a key already sampled, struck again: its new measurement replaces the sample and it stays accepted
        // (A4 is the hub's reference and is only replaced by hand)
        val c = Caught(fit.midi, fit.f1, fit.b, strikeHop, null, accepted = fit.midi != TuningSession.MIDI_A4 && fit.midi in s.measurements)
        c.measurement = measureCaught(c)
        c.measurement?.let { c.history += it.b }
        shortSamples -= c.midi
        caught = c
        if (c.accepted) c.measurement?.let { s.record(it) }
        if (s.current != fit.midi) s.select(fit.midi)
        publish(s)
    }

    /** The caught string measured from the ring, from its strike ([StringMeasure]); at least its fundamental as the fit read it. */
    private fun measureCaught(c: Caught, ring: FloatArray = ringSnapshot()): NoteMeasurement =
        (StringMeasure.measure(ring, audioSource.sampleRateHz, c.midi, c.f1, c.b, timeMs = clock())
            ?.takeIf { Notes.nearestMidi(it.f1Hz, _referenceA4Hz.value) == c.midi }
            ?: NoteMeasurement(c.midi, c.f1, c.b, 0.0, listOf(MeasuredPartial(1, 0.0, 0.0, 0.0)), clock()))
            .copy(falseBeats = factsOf(c.midi))

    /**
     * The caught string measured again, a quarter second on ([SAMPLE_STEP_HOPS]); an accepted one is
     * kept anew. Measured once half a second more sound has moved the partial its octaves meet on
     * by less than a strike repeats ([SAMPLE_STILL_CENTS]), or once the measurement's own decay
     * window is full ([StringMeasure.SKIP_S] + [StringMeasure.LENGTH_S]).
     */
    private fun stepCaught(since: Long) {
        val s = session ?: return
        val c = caught ?: return
        if (!s.sampling || c.state != Measured.MEASURING) return
        val m = measureCaught(c)
        c.measurement = m
        c.history += m.b
        val k = s.settings.octaveTypeFor(c.midi).low
        val back = (SAMPLE_STILL_HOPS / SAMPLE_STEP_HOPS).toInt()
        val still = c.history.size > back &&
            1200.0 / ln(2.0) * (k * k - 1) / 2.0 * abs(m.b - c.history[c.history.size - 1 - back]) < SAMPLE_STILL_CENTS
        val windowFull = since * HOP >= (StringMeasure.SKIP_S + StringMeasure.LENGTH_S) * audioSource.sampleRateHz
        if (still || windowFull) c.state = Measured.MEASURED
        if (c.accepted) {
            s.record(m)
            if (c.state == Measured.MEASURED) shortSamples -= c.midi
        }
        // the measurement reaches the targets once, when it is complete, as the one remeasure at
        // 2.5 s did; the steps before only tell the page. A publish mints a generation and places
        // the note's partials anew, which four times a second in the middle of a strike would do
        // for nothing (and, mid-hop, it cost the clean partials a hop of sound until the publishes
        // moved to the hop's end the same day)
        if (c.state == Measured.MEASURED) publish(s) else caughtChanged(s)
    }

    /** The caught string's measurement, and the samples it changes, reach the page without a publish (see [recorded]). */
    private fun caughtChanged(s: TuningSession) {
        _tuning.value = _tuning.value?.copy(
            measured = s.measurements.keys.toSet(),
            tuned = s.tuned,
            deviations = deviationsOf(s),
            samplesIn = s.samplesIn,
            samplesNeeded = s.samplesNeeded,
            requiredIn = s.requiredIn,
            samplingReady = s.samplingReady,
            required = s.required,
            missing = s.missing,
            caughtAccepted = caught?.accepted == true,
            caughtMeasured = caught?.state ?: Measured.MEASURING,
            sampled = s.measurements.keys.filter { it != TuningSession.MIDI_A4 }.toSet(),
            sampledShort = shortSamples.filter { it in s.measurements }.toSet(),
            curveReady = s.curve.ready,
        )
        if (caught?.accepted == true) onSessionChanged?.let { save -> snapshot()?.let(save) }
    }

    /**
     * The next strike came while the caught string was still being measured: it is measured once
     * more from everything heard up to that strike -- the ring less the hop the strike falls in --
     * and called short, so the page can say that a strike again gives the full measurement.
     */
    private fun cutCaught(strikeHopSamples: Int) {
        val s = session ?: return
        val c = caught ?: return
        if (!s.sampling || c.state != Measured.MEASURING) return
        val all = ringSnapshot()
        if (all.size <= strikeHopSamples) return
        c.measurement = measureCaught(c, all.copyOfRange(0, all.size - strikeHopSamples))
        c.state = Measured.SHORT
        if (c.accepted) { c.measurement?.let { s.record(it) }; shortSamples += c.midi }
        caughtChanged(s)
    }
    @Volatile private var lastShown: Shown? = null
    @Volatile private var hops = 0L

    private val ring = FloatArray((RING_S * audioSource.sampleRateHz).toInt())
    @Volatile private var ringPos = 0
    @Volatile private var ringFilled = 0

    /**
     * The last [RING_S] seconds, oldest first. Read while the capture thread
     * writes: at worst the oldest hop is already the next one, which lies
     * before the strike a measurement uses.
     */
    private fun ringSnapshot(): FloatArray {
        val n = ringFilled
        val pos = ringPos
        val out = FloatArray(n)
        if (n < ring.size) { ring.copyInto(out, 0, 0, n); return out }
        ring.copyInto(out, 0, pos, ring.size)
        ring.copyInto(out, ring.size - pos, 0, pos)
        return out
    }

    private fun toRing(chunk: FloatArray) {
        var pos = ringPos
        for (x in chunk) {
            ring[pos] = x
            if (++pos == ring.size) pos = 0
        }
        ringPos = pos
        ringFilled = minOf(ring.size, ringFilled + chunk.size)
    }

    /**
     * Every buffer the microphone delivers while the screen is live, as it
     * arrives: for a recorder that keeps the session. The array is the
     * source's and is reused; copy or write it before returning.
     */
    @Volatile
    var tap: ((FloatArray) -> Unit)? = null

    /** The audio source, for tests that queue strikes. */
    fun audioSourceForTest(): AudioSource = audioSource

    /**
     * Starts listening. Returns false if the input could not be opened
     * (e.g. microphone permission not yet granted); safe to call again.
     */
    fun startLive(): Boolean {
        if (_live.value) return true
        val sr = audioSource.sampleRateHz
        var reader: PhaseReader? = null
        var readerGeneration = -1
        val shownReaders = HashMap<Int, PhaseReader>()
        var shownGeneration = -1
        // the A4 page: the A4 string's partials 2 and up, each by its own reader at the place the strike
        // put it, which is the only lawful place before a B is measured (Rule 0; Peter, 22 Oct 2026)
        val hubReaders = HashMap<Int, PhaseReader>()
        var hubPlaces: Map<Int, Double> = emptyMap()
        var hubPlace1 = 0.0
        val hubHeld = HashMap<Int, PhaseReader.Reading>()
        val hubAt = HashMap<Int, Long>()
        var hubStrike = -1L
        // the clean partials read together (CleanReading): targets follow the note, readings the strike
        val clean = CleanReading(sr, memoryS = _settings.value.readingMemoryS, holdHops = holdHops(sr))
        var cleanGeneration = -1
        // the still strobe: since which hop the listened partial has read inside the match window,
        // which strike was recorded for it, and for which note (a change of either starts over)
        var stillSince = -1L; var stillRecorded = -1L; var stillNote = -1
        // the string and the anchor partial the clean window was last built for; a change of either resets it
        var cleanMidi = -1; var cleanK = -1
        var memoryInForce = _settings.value.readingMemoryS
        var cleanStrike = -1L
        val shownHeld = HashMap<Int, PhaseReader.Reading>()
        // when each shown partial was last actually read: a reading not refreshed within
        // HOLD_HOPS is stale and is dropped rather than stood there looking live (30 Sept
        // 2026: numbers still on screen seconds after the sound had died)
        val shownAt = HashMap<Int, Long>()
        // how well each shown partial is read: the spread of its last half second, cleared
        // at a strike and dropped with the partial (the bell's width, docs/UI.md)
        val shownSpread = HashMap<Int, ReadingSpread>()
        // where the other bands stand: each partial's ratio to the tuned one as read since this strike (BandPlaces)
        val places = BandPlaces()
        var placesStrike = -1L; var placesMidi = -1
        var peakDb = -200.0
        val recent = DoubleArray(PhaseReader.ONSET_LOOKBACK) { -200.0 }
        var coarse: Double? = null
        // the keys the identifier chooses from: the instrument's range, nothing below it
        var identifierLow = -1
        var identifier = KeyIdentifier(sr, DETECT_SAMPLES)
        var identifierLong = KeyIdentifier(sr, SAMPLE_LONG_SAMPLES)
        var strikeHop = -1_000_000L
        // the two bars above C6 (OctaveBars): the key below's reader, the key it serves, and its readings while it sounds
        var octaveReader: PhaseReader? = null
        var octaveNote = -1
        // one pitch per strike on each bar, held after the sound (StrikePitch, 18 Nov 2026)
        val keyPitch = StrikePitch()
        val refPitch = StrikePitch()
        var refTaken = true
        var octaveTunedHz: Double? = null
        var keyRecorded = false
        var livePartialsStrike = -1L
        var strikePeakDb = -200.0
        var candidate: Int? = null
        var run = 0
        var followed = false
        var early: KeyIdentifier.Fit? = null
        var decided = false
        val earlyHop = ((SAMPLE_EARLY_AT_S * sr + SAMPLE_EARLY_SAMPLES) / HOP).toLong() + 1
        val longHop = ((SAMPLE_LONG_AT_S * sr + SAMPLE_LONG_SAMPLES) / HOP).toLong() + 1
        _live.value = true
        return try {
            audioSource.start(HOP) { chunk -> try {
                if (!_live.value) return@start
                tap?.invoke(chunk)
                // the microphone lent has it to itself (12 Nov 2026; a string checked alone, 10 Nov)
                lent?.let { l -> l(chunk); return@start }
                toRing(chunk)
                val hop = ++hops

                // the level bar: relative to the strike's peak
                var ss = 0.0
                for (x in chunk) ss += x.toDouble() * x
                val rms = kotlin.math.sqrt(ss / chunk.size)
                val db = 20 * log10(maxOf(rms, 1e-12))
                val loudest = recent.max()
                // a strike; the attack's own rising hops are the same strike, not new ones
                val strike = db - loudest >= PhaseReader.ONSET_DB && rms >= SILENCE_RMS && hop - strikeHop > STRIKE_HOPS
                // a strike before the caught string's measurement is complete: it is measured from all it had
                if (strike) cutCaught(chunk.size)
                if (strike) { strikeHop = hop; strikePeakDb = db; candidate = null; run = 0; followed = false; early = null; decided = false; _heardMidi.value = null; shownSpread.values.forEach { it.clear() }; stillSince = -1L }
                if (strike || db > peakDb) peakDb = db
                if (db > strikePeakDb) strikePeakDb = db
                recent[(hop % recent.size).toInt()] = db
                _liveLevel.value = if (rms < SILENCE_RMS) 0.0 else (1.0 + (db - peakDb) / LEVEL_RANGE_DB).coerceIn(0.0, 1.0)

                val finderDue = hop % FINDER_EVERY == 0L && ringFilled >= FINDER_SAMPLES
                val finder = if (finderDue) PartialFinder(lastSamples(FINDER_SAMPLES), sr) else null
                val w = wanted
                if (w == null) {
                    // the hub: the reader goes where the finder places the A4 string
                    val centre = (MIN_REFERENCE_HZ * MAX_REFERENCE_HZ).let { kotlin.math.sqrt(it) }
                    val span = 1200 * ln(MAX_REFERENCE_HZ / centre) / ln(2.0) + 5
                    finder?.near(centre, span)?.let { p ->
                        val r = reader
                        if (r == null || abs(TuningSession.centsOff(p.hz, r.targetHz)) > HUB_RETARGET_CENTS) {
                            if (r == null) reader = PhaseReader(sr, p.hz, memoryS = _settings.value.readingMemoryS, window = true) else r.retarget(p.hz)
                        }
                    }
                    readerGeneration = -1
                    // the A4 string as it sounds now, and nothing once it is gone (Law 3): a shown reading or none
                    reader?.push(chunk)?.let { rd -> _liveHz.value = if (rd.shown) rd.hz else null }
                    // A4 measured from its strike: caught once the strike gives a reading of the A4 string, then
                    // measured again every quarter second until more sound no longer changes it (HubA4)
                    val f1Now = _liveHz.value
                    if (strikeHop > 0 && f1Now != null && hubA4?.strikeHop != strikeHop) {
                        hubA4 = HubA4(strikeHop, f1Now)
                        _a4Status.value = A4Status(Measured.MEASURING, a4Kept != null)
                    }
                    hubA4?.let { a -> if (a.state == Measured.MEASURING && (hop - a.strikeHop) % SAMPLE_STEP_HOPS == 0L) stepHubA4(a, hop - a.strikeHop) }
                    if (_fullSpectrum.value && finder != null) hubSpectrum(finder, _liveHz.value ?: _referenceA4Hz.value)
                    // the A4 string's other partials as strobes, so a false beat shows before a string is
                    // chosen as the reference (Peter, 22 Oct 2026: "No bells on A4, just strobe. Strobe
                    // shows false beats"): once the ring holds enough of the strike, the strike says where
                    // they stand, and each is read there; a partial gone quiet is dropped (Rule 3)
                    if (strikeHop > 0 && hop - strikeHop == livePartialsHops(sr) && hubStrike != strikeHop) {
                        hubStrike = strikeHop
                        reader?.targetHz?.let { f1 -> StringMeasure.measure(ringSnapshot(), sr, TuningSession.MIDI_A4, f1, timeMs = clock()) }?.let { m ->
                            hubPlaces = m.partials.filter { it.k >= 2 }.mapNotNull { p -> m.partialHz(p.k)?.let { p.k to it } }.toMap()
                            hubPlace1 = m.partialHz(1) ?: m.f1Hz
                            _liveAudible.value = hubPlaces.keys + 1
                            hubReaders.keys.retainAll(hubPlaces.keys)
                            for ((k, hz) in hubPlaces) {
                                val r = hubReaders[k]
                                if (r == null) hubReaders[k] = PhaseReader(sr, hz, memoryS = _settings.value.readingMemoryS)
                                else if (abs(TuningSession.centsOff(hz, r.targetHz)) > PhaseReader.DEFAULT_BAND_CENTS / 2) r.retarget(hz)
                            }
                        }
                    }
                    for ((k, r) in hubReaders) r.push(chunk)?.let { if (it.shown) { hubHeld[k] = it; hubAt[k] = hop } }
                    hubAt.entries.removeAll { (k, at) -> if (hop - at > holdHops(sr)) { hubHeld.remove(k); true } else false }
                    // each partial against the pitch chosen, by the ratio this strike measured between it and
                    // partial 1: the string's partials move together (Law 1), so an A4 standing flat shows
                    // flat on every strobe, and a false partial beats against the others (Peter, 22 Oct 2026:
                    // partial 1 moved, the others stood still against their own places, which made no sense)
                    val top = hubHeld.values.maxOfOrNull { it.levelDbfs }
                    val hidden = _hiddenPartials.value
                    _livePartials.value = hubHeld.entries.filter { it.key !in hidden }.sortedBy { it.key }.mapNotNull { (k, r) ->
                        val place = hubPlaces[k] ?: return@mapNotNull null
                        if (hubPlace1 <= 0.0) return@mapNotNull null
                        LivePartial(k, r.hz, TuningSession.centsOff(r.hz, _referenceA4Hz.value * place / hubPlace1),
                            (1.0 + (r.levelDbfs - (top ?: r.levelDbfs)) / LEVEL_RANGE_DB).coerceIn(0.0, 1.0), null, r.levelDbfs - r.noiseDbfs)
                    }
                    return@start
                }

                // a changed reading memory remakes every reader (on the next hop, not mid-strike)
                if (_settings.value.readingMemoryS != memoryInForce) {
                    memoryInForce = _settings.value.readingMemoryS
                    reader = null; readerGeneration = -1
                    shownReaders.clear(); shownHeld.clear(); shownSpread.clear(); shownGeneration = -1
                    clean.memoryS = memoryInForce; cleanGeneration = -1; cleanMidi = -1
                }
                // the tuning screen: the reader is set on the partial listened to
                if (readerGeneration != w.generation) {
                    val r = reader
                    // a new generation at the same place leaves the reader alone: a retarget starts
                    // its memory afresh, and the note recorded from a still strobe is published
                    // without the place moving (7 Oct 2026) -- the reading must not blink for that
                    // the strobe's reader reads through its window (PhaseReader.window, 17 Oct 2026): up
                    // as soon as the window is clear of the strike, and a move to a newly named key
                    // reads again what the window has heard instead of starting afresh
                    if (r == null) reader = PhaseReader(sr, w.listenHz, memoryS = _settings.value.readingMemoryS, window = true)
                    else if (r.targetHz != w.listenHz) r.retarget(w.listenHz)
                    readerGeneration = w.generation
                    coarse = null
                }
                val rd = reader!!.push(chunk)
                if (rd != null && rd.shown) {
                    lastShown = Shown(rd.hz, w.hz, w.k, hop, w.generation)
                    coarse = null
                } else if (finder != null && _liveLevel.value > 0.0) {
                    val off = finder.near(w.hz, COARSE_CENTS)?.let { TuningSession.centsOff(it.hz, w.hz) }
                    coarse = off?.takeIf { abs(it) > PhaseReader.DEFAULT_BAND_CENTS }
                    // the reader is sent to the string also when the string stands within the band of its target but out
                    // of the band where the reader listens (12 Nov 2026, the 225's A3: a string 29 c flat moved the reader
                    // there, the next one, 23 c sharp, stood 52 c from it and the screen stayed dark for its whole ring;
                    // the reader reads a partial to 25 c from where it listens, measured that day: 98 % at 25 c, 0 at 28)
                    val away = off != null && abs(TuningSession.centsOff(w.hz * 2.0.pow(off / 1200.0), w.listenHz)) > PhaseReader.DEFAULT_BAND_CENTS
                    if (coarse != null || away) followCoarse(w, off!!)
                } else if (_liveLevel.value == 0.0) coarse = null
                // which key was struck: named within the first moments of a strike,
                // and followed when the note on screen is not what sounds
                val since = hop - strikeHop
                val low = session?.lowMidi ?: 21
                if (low != identifierLow) {
                    identifier = KeyIdentifier(sr, DETECT_SAMPLES, low, TuningSession.MIDI_C8)
                    identifierLong = KeyIdentifier(sr, SAMPLE_LONG_SAMPLES, low, TuningSession.MIDI_C8)
                    identifierLow = low
                }
                if (since in DETECT_FROM_HOPS..DETECT_UNTIL_HOPS && hop % DETECT_EVERY == 0L && ringFilled >= DETECT_SAMPLES && strikePeakDb - db < DETECT_DECAY_DB) {
                    val all = ringSnapshot()
                    // what sounded before the strike — the room, a note still ringing — is not the strike
                    val key = identifier.detectIn(all, _referenceA4Hz.value, backgroundEnd = (all.size - since * HOP).toInt())
                    if (key != null && key == candidate) run++ else { candidate = key; run = if (key != null) 1 else 0 }
                    val h = _heardMidi.value
                    if (run >= DETECT_RUN && h != candidate && (h == null || since <= DETECT_SETTLED_HOPS || candidate!! < h)) _heardMidi.value = candidate
                }
                if (_liveLevel.value == 0.0) _heardMidi.value = null
                val heard = _heardMidi.value
                val s = session
                // Above C6 the two bars (OctaveBars, an experiment, 16 Nov 2026): the key an octave below, struck alone and
                // named by the identifier, is read on its partial 1 against its own target, and the screen stays on the key
                // it serves. Its one pitch for the strike (StrikePitch, 18 Nov 2026; the mean of its readings until then),
                // once it stops, moves that key's target. Nothing of it reaches the key's own reading: the key below's
                // partial 2 lies where the key on screen is read. Each bar holds its strike's pitch after the sound, until
                // the next strike (Law 3 set aside here, an experiment; Peter, 18 Nov 2026, 21:09).
                val oNote = if (s != null && !s.sampling && s.curve.ready && OctaveBars.on(_settings.value, s.current, octaveRule)) s.current else -1
                // the bars' place with nothing read, where the edition's rule asks for it: nothing recorded there either
                val placeOnly = s != null && !s.sampling && s.curve.ready && _settings.value.octaveBars && oNote < 0 && octaveRule.placeOnly(s.current)
                val refSounding = oNote > 0 && heard == OctaveBars.refOf(oNote)
                if (oNote > 0 && s != null) {
                    val ref = OctaveBars.refOf(oNote)
                    // the key below as tuned: what it was recorded at when its strobe stood still, partial 1
                    val refTunedHz = if (ref in s.tuned) s.measurements[ref]?.let { it.partialHz(1) ?: it.f1Hz } else null
                    if (oNote != octaveNote) {
                        octaveNote = oNote
                        octaveReader = PhaseReader(sr, s.targetF1(ref), memoryS = _settings.value.readingMemoryS)
                        keyPitch.reset(); refPitch.reset(); refTaken = true; octaveTunedHz = null
                    }
                    // the stiff left bar sets the key's target from the key below as tuned, once for each value it holds
                    if (refTunedHz != null && refTunedHz != octaveTunedHz) {
                        octaveTunedHz = refTunedHz; val n = oNote; afterHop += { takeOctaveReference(n, refTunedHz) }
                    }
                    val hopS = HOP.toDouble() / sr
                    if (strike) { keyPitch.strike(); refPitch.strike(); keyRecorded = false }
                    val refRead = octaveReader!!.push(chunk)
                    val refShown = refRead?.takeIf { refSounding && it.shown }
                    val refHzNow = refShown?.hz
                    refPitch.push(refHzNow, refShown?.levelDbfs ?: -400.0, hopS)
                    // the key below's strike, once its sound has ended, sets the key's target: its one pitch, read for no
                    // less than the reading's memory (as the mean of its readings did, 16-18 Nov 2026)
                    val rv = refPitch.value
                    if (rv?.sounding == true) refTaken = false
                    if (refTunedHz == null && !refTaken && rv != null && !rv.sounding && rv.readS >= _settings.value.readingMemoryS) {
                        refTaken = true; val n = oNote; val hz = rv.hz; afterHop += { takeOctaveReference(n, hz) }
                    }
                    // the key's own strike: its listened partial, by the strobe's reader, while the key below is not what
                    // sounds; a strike named as the key below after its first readings gives nothing to the key
                    // a key the edition's rule takes nowhere gives nothing to the key either
                    if (refSounding || (heard != null && octaveRule.follow(heard) == null)) keyPitch.cancel()
                    else keyPitch.push(rd?.takeIf { it.shown && (heard == null || heard == oNote) }?.hz, rd?.levelDbfs ?: -400.0, hopS)
                    // the key is tuned when its strike's one pitch stands within the match window: recorded as the strike
                    // ends, not when the next key is struck (Peter, 21 Nov 2026: "key should turn green when it's actually
                    // caught, not waiting for the next strike ... there is no next strike after C8"). The still strobe's
                    // half second inside the window cannot come from a string that rings half a second; a rough strike, read
                    // too briefly to be firm, is not a verdict
                    val kv = keyPitch.value
                    if (!keyRecorded && !refSounding && kv != null && !kv.sounding && !kv.rough && keyPitch.readThisStrike &&
                        TuningSession.matched(kv.hz, w.hz, _settings.value.matchCents)) {
                        keyRecorded = true; val k = w.k; val hz = kv.hz; val n = oNote
                        afterHop += {
                            val tv = _tuning.value
                            if (tv != null && tv.midi == n) measureNote(tv, k, hz)?.let { m -> if (s.record(m)) recorded(s) }
                        }
                    }
                    _octave.value = OctaveView(oNote, ref, refHzNow, s.targetF1(ref), s.octaveShiftCents.containsKey(oNote),
                        held = keyPitch.value, keyTargetHz = w.hz, keyK = w.k, refHeld = refPitch.value, refTunedHz = refTunedHz,
                        referenced = octaveRule.referenced(oNote))
                } else {
                    if (octaveNote != -1) { octaveNote = -1; octaveReader = null; keyPitch.reset(); refPitch.reset(); refTaken = true; octaveTunedHz = null }
                    _octave.value = if (placeOnly && s != null) OctaveView(s.current, OctaveBars.refOf(s.current), null, 0.0, false, placeOnly = true) else null
                }
                // sampling: the key of this strike, decided once — at the onset for the treble, past the thump for the rest
                if (s != null && s.sampling && !decided && strikeHop > 0) {
                    val bgEnd = { all: FloatArray -> (all.size - since * HOP).toInt() }
                    if (since == earlyHop && ringFilled >= SAMPLE_EARLY_SAMPLES) {
                        val all = ringSnapshot()
                        early = identifier.identify(all, _referenceA4Hz.value, all.size - SAMPLE_EARLY_SAMPLES, bgEnd(all))?.takeIf { it.f1 >= SAMPLE_EARLY_MIN_HZ }
                    }
                    if (since == longHop && ringFilled >= SAMPLE_LONG_SAMPLES) {
                        val all = ringSnapshot()
                        val long = identifierLong.identify(all, _referenceA4Hz.value, all.size - SAMPLE_LONG_SAMPLES, bgEnd(all))
                        val e = early
                        val pick = if (long == null) e else if (e != null && e.score > long.score) e else long
                        decided = true
                        // at the hop's end: a publish in the middle of it would cost the clean partials this
                        // hop of sound (the generation check below), and with it their phase
                        pick?.let { p -> val at = strikeHop; afterHop += { catchKey(p, at) } }
                    }
                }
                if (s != null && s.sampling && since > longHop && (since - longHop) % SAMPLE_STEP_HOPS == 0L && caught?.strikeHop == strikeHop) { val n = since; afterHop += { stepCaught(n) } }
                // the partials of this strike, once the ring holds enough of it: the
                // targets of every shown partial come from the string now sounding
                val tv = _tuning.value
                if (tv != null && s != null && !s.sampling && strikeHop > 0 &&
                    since == livePartialsHops(sr) && livePartialsStrike != strikeHop
                ) {
                    livePartialsStrike = strikeHop
                    livePartials(tv)?.let { heardSeries ->
                        // where this strike put the partials: the readers listen there from now on, so a
                        // string standing far from its target is still read and drawn — but only when it is
                        // this note's string that sounds, never a neighbour's (see followCoarse)
                        if (_heardMidi.value == s.current) heardHz = heardSeries.associate { it.k to it.hz }
                        val series = anchored(heardSeries, tv.listening.k, tv.listening.targetHz)
                        _targets.value = series
                        // the strike said which partials the string carries: read them all, up to
                        // the highest the tuner's setting offers, less what he hid
                        val cap = highestPartial(tv.targetHz)
                        _shownPartials.value = if (_settings.value.strobeOne) (_shownPartials.value.filter { it in series.map { p -> p.k } } + tv.listening.k).toSet()
                            else (series.map { it.k }.filter { it <= cap } + tv.listening.k).toSet() - _hiddenPartials.value
                        wantShown()
                        // and the clean partials are read against that series from here on, not the
                        // model's: until 3 Oct 2026 they kept the model's placing for the whole strike,
                        // and a partial standing in for the one being tuned carried the model's error
                        clean.target(series.filter { it.k <= CleanReading.PARTIALS }.associate { it.k to it.hz }, reset = false)
                    }
                }
                // The screen follows the key the identifier has positively named, and nothing else
                // holds it back (Peter, 7 Oct 2026, 16:29: after sampling, auto note detection must
                // fully work without restrictions -- the A3-A4 sequence is a suggestion, and a pro
                // tuner's order is not our business). Two restrictions left here that day: the
                // temperament-first gate, and the wait for the note on screen to stop reading, which
                // held the screen on the last key while it still rang. Never while sampling: the
                // string just kept is still ringing when the screen moves on.
                // With the bars switched on, the edition's rule says where a struck key takes the screen (OctaveRule.follow;
                // the key itself under the default): a key on screen in the bars' place, struck again, may go on too.
                val goTo = heard?.let { h -> if (s != null && s.curve.ready && _settings.value.octaveBars) octaveRule.follow(h) else h }
                if (!followed && heard != null && goTo != null && s != null && (heard != s.current || placeOnly) && goTo != s.current &&
                    !refSounding && _settings.value.autoNote && !s.sampling && s.selectable(goTo)) {
                    followed = true
                    selectNote(goTo)
                }
                if (w.generation != generation) return@start      // the note changed meanwhile
                val held = lastShown?.takeIf { it.generation == w.generation && hop - it.hop <= holdHops(sr) }?.hz
                val t = _tuning.value
                // the clean partials together: only on the partial being tuned (a tapped partial is read alone),
                // and only when the setting says so. While sampling as well as while tuning: this is also
                // the detector that feeds the false-beat tally, and the sampling pass is where the string's
                // false beats are measured (Peter, 6 Oct 2026, 10:26: "in measurement we only measure
                // inharmonicity and partial truth/false beats"). It ran "only while tuning" from 28 Sept
                // (dfe615a, written about the combined hz, before the sampling page had a picture to put a
                // false beat on), and so the page could never mark one, and a string's false beat found while
                // sampling had nowhere on the screen to be said.
                // Nothing kept depends on the reading here: while sampling, Accept keeps the strike's own
                // StringMeasure and the key is caught by the identifier, not read from _liveHz.
                var combinedHz: Double? = null
                var used: List<Int> = emptyList()
                var falseOnes: List<Int> = emptyList()
                // the clean partials are read together when the tuner asks for it, and always for one band, whose motion is
                // their average (StrobeMode.ONE, 31 Oct 2026)
                if ((_settings.value.cleanPartials || _settings.value.strobeOne) && t != null && w.k == t.listening.k && s != null) {
                    if (cleanGeneration != w.generation) {
                        // A new generation resets the window only when it is a different string or a
                        // different anchor partial; the same string published again keeps what it has
                        // read, said against the new targets (CleanReading.target's own shift). While
                        // sampling, a strike is published twice -- caught, then remeasured with the
                        // decay in -- and each publish minted a generation; with reset on every one the
                        // window was wiped mid-strike, a false partial left the
                        // presence gate before a window could stand again, and no false beat was ever
                        // tallied in sampling (the probe of 6 Oct 2026: k3 spread 0.19 c at 2.1 s,
                        // gone at 3.0 s on every strike; partial 1 tallied on 2 strikes of 3 where it
                        // reaches 0.56-0.65 c on all three read without the resets).
                        val sameString = cleanMidi == t.midi && cleanK == w.k
                        clean.target(_targets.value.filter { it.k <= CleanReading.PARTIALS }.associate { it.k to it.hz }, reset = !sameString)
                        cleanGeneration = w.generation
                        cleanMidi = t.midi; cleanK = w.k
                        if (!sameString) cleanStrike = strikeHop
                    } else if (cleanStrike != strikeHop) { clean.strike(); cleanStrike = strikeHop }
                    // What the tuner left out (10 Nov 2026) stays out of the reading. Until then the false beats
                    // sampling had claimed did, and stood violet on the tuning screen: on a key struck three times
                    // while sampling and on no other, which the tuner could make no sense of (Peter, 10 Nov 2026).
                    val out = excludedAt(t.midi)
                    val alone = s.sampling || referenceAlone
                    val cr = clean.push(chunk, w.k, combine = s.isMeasured(), alone = alone, known = out)
                    used = cr.used
                    if (referenceAlone && !s.sampling) {
                        // An edition that tunes the string alone says so (referenceAlone), so a beat
                        // heard is the string's own. A false beat is claimed only
                        // when it repeats across strikes at one rate, never from one (FalseBeatTally,
                        // and the recordings rule of three strikes): what this strike hears is evidence
                        // towards the claim; the claim is what the screen is told and, the moment it
                        // is made, what the note's measurement keeps.
                        for (k in cr.falseBeating) {
                            val b = cr.partials.firstOrNull { it.k == k }?.beat
                            falseBeats.heard(k, strikeHop, b?.rateHz ?: 0.0, b?.fit ?: 0.0, b?.depthDb ?: 0.0)
                        }
                        val claims = falseBeats.claims()
                        falseOnes = claims.map { it.k }
                        if (claims != keptClaims) { keptClaims = claims; keepFacts(s, t.midi, claims) }
                    } else {
                        // Nothing is tallied while sampling or tuning: a beat heard with more than one string
                        // sounding cannot be told for the string's own (FALSE-BEATS §15). What is out of the reading is
                        // what the tuner left out.
                        falseOnes = out.sorted()
                    }
                    // one band (StrobeMode.ONE) shows the clean partials together, as every mode does with them on: Peter,
                    // 31 Oct 2026, "one strobe only with an average display". From 28 Oct until then it was the octave's
                    // partial as its own reader had it
                    cr.cents?.let { combinedHz = w.hz * 2.0.pow(it / 1200.0) }
                }
                // the tuner's wait after a strike (TunerSettings.attackS, 20 Dec 2026): the strike's attack sound is not drawn.
                // Never while sampling, whose page shows the strike it catches.
                val attack = s != null && !s.sampling && inAttack(hop, strikeHop, _settings.value.attackS, sr)
                val attackPastHold = attack && hop - strikeHop > holdHops(sr)
                if (attackPastHold) _reading.value = Reading(w.k, null, w.hz, live = false, settling = true, coarseCents = null)
                else if (attack) Unit
                else _reading.value = if (refSounding) Reading(w.k, null, w.hz, live = false, settling = false, coarseCents = null)
                else Reading(
                    w.k, combinedHz ?: held, w.hz,
                    live = if (combinedHz != null) true else rd?.shown == true,
                    settling = combinedHz == null && rd?.settling == true,
                    coarseCents = coarse, usedPartials = used, falsePartials = falseOnes,
                )
                _liveHz.value = if (refSounding) null else combinedHz ?: held
                // The still strobe is the tuner's verdict, and the engine notices it. The listened
                // partial read inside the match window for HOLD_S without a break, and the note is
                // measured from this strike and recorded -- once per strike, the next strike still
                // again replacing it -- with no Done to tap: "it's done when the strobe is still, and
                // that's for the tuner to decide" (Peter at the piano, 7 Oct 2026, 16:20). The screen
                // does not move: with the key followed, the next strike is the next note. A string
                // left flat on purpose is never still inside the window and is never recorded by this.
                if (t != null && s != null && !s.sampling && !refSounding && !placeOnly) {
                    if (stillNote != t.midi) { stillNote = t.midi; stillSince = -1L; stillRecorded = -1L }
                    if (matchedNow()) {
                        if (stillSince < 0) stillSince = hop
                        else if (hop - stillSince >= holdHops(sr) && stillRecorded != strikeHop) {
                            _reading.value?.hz?.let { hz -> measureNote(t, w.k, hz) }?.let { m ->
                                if (s.record(m)) { stillRecorded = strikeHop; recorded(s) }
                            }
                        }
                    } else stillSince = -1L
                }
                // the other shown partials, each by its own reader
                val ws = wantedSet
                if (ws != null && ws.generation != shownGeneration) {
                    shownGeneration = ws.generation
                    shownReaders.keys.retainAll(ws.targets.keys)
                    shownHeld.keys.retainAll(ws.targets.keys)
                    shownAt.keys.retainAll(ws.targets.keys)
                    shownSpread.keys.retainAll(ws.targets.keys + w.k)
                    for ((k, target) in ws.targets) {
                        val hz = ws.listen[k] ?: target
                        val r = shownReaders[k]
                        // a reader is remade only when its target leaves the band it reads in: a
                        // retarget starts its memory afresh, and the strike's own series arriving a
                        // few cents from the model must not make every bell swing mid-strike
                        if (r == null) shownReaders[k] = PhaseReader(sr, hz, memoryS = _settings.value.readingMemoryS)
                        else if (abs(TuningSession.centsOff(hz, r.targetHz)) > PhaseReader.DEFAULT_BAND_CENTS / 2) { r.retarget(hz); shownSpread[k]?.clear() }
                    }
                }
                for ((k, r) in shownReaders) r.push(chunk)?.let { if (it.shown) { shownHeld[k] = it; shownAt[k] = hop; shownSpread.getOrPut(k) { ReadingSpread() }.push(it.cents) } }
                shownAt.entries.removeAll { (k, at) -> if (hop - at > holdHops(sr)) { shownHeld.remove(k); shownSpread.remove(k); true } else false }
                // the other bands' places, from this strike alone: every partial read this hop together with the
                // tuned one gives its ratio to it; a new strike or a new note starts them afresh (Law 2)
                if (t != null) {
                    if (strikeHop != placesStrike || t.midi != placesMidi) { places.clear(); placesStrike = strikeHop; placesMidi = t.midi }
                    places.windowHops = (_settings.value.bandAveragingS * sr / HOP).toLong()
                    val fresh = HashMap<Int, Double>()
                    for ((k, at) in shownAt) if (at == hop) shownHeld[k]?.let { fresh[k] = it.hz }
                    if (rd != null && rd.shown) fresh[w.k] = rd.hz
                    // the wait's readings place no band either: a place is built of what is drawn
                    if (!attack) fresh[t.listening.k]?.let { tuned -> for ((k, hz) in fresh) if (k != t.listening.k) places.push(hop, k, hz, tuned) }
                }
                // the listened partial's own reader feeds its width the same way
                if (rd != null && rd.shown) shownSpread.getOrPut(w.k) { ReadingSpread() }.push(rd.cents)
                else if (held == null) shownSpread.remove(w.k)
                if (t != null && !attack) spectrum(finder, t, w.k, held, rd?.takeIf { it.shown }, shownHeld, shownSpread) { k -> places.ratio(k, hop) }
                else if (attackPastHold && _livePartials.value.isNotEmpty()) _livePartials.value = emptyList()
                // what stands through the wait is from before the strike, and a strike clears every width (3 Oct 2026:
                // a string whose partial beat on the strike before must not lend that width to the string struck next):
                // the partials kept on screen lose theirs, as they do when the engine publishes at a strike
                else if (attack && _livePartials.value.any { it.widthCents != null }) _livePartials.value = _livePartials.value.map { it.copy(widthCents = null) }
            } finally { runAfterHop() } }
            true
        } catch (e: Exception) {
            _live.value = false
            false
        }
    }

    private fun lastSamples(n: Int): FloatArray {
        val all = ringSnapshot()
        return all.copyOfRange(all.size - n, all.size)
    }

    /** The hub's Full Spectrum: where the finder hears the A4 string's partials. */
    private fun hubSpectrum(finder: PartialFinder, f1Hz: Double) {
        val found = (1..highestPartial(f1Hz)).mapNotNull { k -> finder.near(k * f1Hz, 40.0)?.let { k to it } }
        val top = found.maxOfOrNull { it.second.levelDb } ?: run { _livePartials.value = emptyList(); _liveAudible.value = emptySet(); return }
        _livePartials.value = found.map { (k, p) -> LivePartial(k, p.hz, TuningSession.centsOff(p.hz, k * f1Hz), (1.0 + (p.levelDb - top) / LEVEL_RANGE_DB).coerceIn(0.0, 1.0)) }
        _liveAudible.value = found.map { it.first }.toSet()
    }

    /**
     * Full Spectrum on the tuning screen: the shown partials as their readers
     * read them ([activeHz] for the active one), and, from the [finder] when
     * it ran, which further partials are there to be tapped.
     */
    /** Each shown partial's level, 0..1 of the loudest, as the finder last measured it; emptied with the note. */
    private var levels: Map<Int, Double> = emptyMap()

    private fun spectrum(
        finder: PartialFinder?, t: TuningView, activeK: Int, activeHz: Double?, activeReading: PhaseReader.Reading?,
        held: Map<Int, PhaseReader.Reading>, spread: Map<Int, ReadingSpread>,
        ratio: (Int) -> Double? = { null },
    ) {
        val read = LinkedHashMap<Int, Double>()
        activeHz?.let { read[activeK] = it }
        for ((k, r) in held) read[k] = r.hz
        // against the partial's own target, not against k * f1: the harmonic is not
        // where a piano string puts its partials (a middle string stands some 12 c above
        // it at partial 8), so measuring from it made every clean string read sharp
        // the level of each partial from the finder when it ran this hop, else the last known
        if (finder != null) {
            val peaks = read.keys.associateWith { k -> finder.near(read[k]!!, 40.0)?.levelDb }
            val top = peaks.values.filterNotNull().maxOrNull()
            if (top != null) levels = peaks.mapNotNull { (k, db) -> db?.let { k to (1.0 + (it - top) / LEVEL_RANGE_DB).coerceIn(0.0, 1.0) } }.toMap()
        }
        // the band being tuned against its target; every other band where this strike puts it, at the tuned
        // target times its ratio as read since the strike, and not drawn until that ratio is read (31 Oct 2026:
        // no band stands on a model's place)
        val tunedK = t.listening.k
        _livePartials.value = read.entries.sortedBy { it.key }.mapNotNull { (k, hz) ->
            val place = if (k == tunedK) targetOf(t, k) else ratio(k)?.let { t.listening.targetHz * it } ?: return@mapNotNull null
            LivePartial(k, hz, TuningSession.centsOff(hz, place), levels[k] ?: 1.0, spread[k]?.widthCents,
                (held[k] ?: if (k == activeK) activeReading else null)?.let { it.levelDbfs - it.noiseDbfs })
        }
        if (finder != null) {
            val cap = highestPartial(t.targetHz)
            val heard = (1..cap).filter { k -> finder.near(k * t.targetHz * Inharmonicity.ratio(k, t.b), 40.0) != null }.toSet()
            _liveAudible.value = heard + read.keys
        } else if (read.keys.any { it !in _liveAudible.value }) _liveAudible.value = _liveAudible.value + read.keys
    }

    fun stopLive() {
        if (!_live.value) return
        _live.value = false
        _liveLevel.value = 0.0
        audioSource.stop()
    }
}
