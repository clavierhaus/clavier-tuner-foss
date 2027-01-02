package at.clavierhaus.claviertuner.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/** Minimal persistent key-value storage; the app supplies the implementation. */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
}

class MemoryStore : KeyValueStore {
    private val map = HashMap<String, String>()
    override fun get(key: String) = map[key]
    override fun put(key: String, value: String) { map[key] = value }
}

/**
 * Octave types a stretch can be built on: partial [low] of the lower note
 * coincides with partial [high] of the note [semitones] above. The note
 * being tuned is read on its own partial of the pair — [low] when it is the
 * lower note, [high] when it is the upper one — against the measured
 * partial of the note already tuned (docs/ENGINE.md).
 */
/**
 * What the strobe shows, chosen beside it on the tuning screen (Peter, 31 Oct 2026: "three options: All partials --
 * Limit to 4 (changeable to more or less by + and -) and one strobe only with an average display ... three menu items in
 * three lines and only one can be active"). Until then two settings under Settings › Tuning › Strobe carried it, and
 * switching to the octave's partial left the note on screen with all its strobes until the next note.
 */
enum class StrobeMode {
    /** Every partial offered for the note, less the ones the tuner took out. */
    ALL,
    /** The lowest [TunerSettings.strobeCount] of them, the band being tuned always among them. */
    LIMIT,
    /** One band, the octave's partial, whose motion is the clean partials read together. */
    ONE,
}

enum class OctaveType(val label: String, val low: Int, val high: Int, val semitones: Int = 12) {
    O2_1("2:1", 2, 1), O4_2("4:2", 4, 2), O6_3("6:3", 6, 3), O8_4("8:4", 8, 4), O10_5("10:5", 10, 5),
    /** The double octave. */
    O4_1("4:1", 4, 1, 24),
    /** The twelfth: partial 3 of the lower note on partial 1 of the note a twelfth up (Peter, 23 Oct 2026). */
    O3_1("3:1", 3, 1, 19),
    /**
     * Partial 12 of the lower note on partial 6 of the upper (23 Nov 2026; kept on Peter's word, 19:57: "Keep the 12:6"): a
     * place's octave or one share of it, never a region's ([TunerSettings.BASS_PLACE_OCTAVES]).
     */
    O12_6("12:6", 12, 6),
}

/**
 * The share [share], 0..1, that octave type [type] has in a place's octave, the rest being the place's own type (23 Nov
 * 2026): "about 70 % 4:2 and 30 % 2:1" is 4:2 with 2:1 at 0.3. The octave's target lies that share of the way, in cents,
 * from where the own type is beatless to where [type] is, as the octaves between two places already lay
 * ([TuningSession.curveTargetF1]).
 */
data class OctaveShare(val type: OctaveType, val share: Double) {
    companion object {
        /** "O2_1:0.3", or null for none. */
        fun encode(m: OctaveShare?): String = m?.let { "${it.type.name}:${it.share}" } ?: ""

        /** The share a text says, null where it says none or does not read. */
        fun decode(text: String?): OctaveShare? {
            val p = text?.split(":") ?: return null
            val type = OctaveType.entries.firstOrNull { it.name == p.getOrNull(0) } ?: return null
            val share = p.getOrNull(1)?.toDoubleOrNull() ?: return null
            return if (p.size == 2 && share.isFinite() && share > 0.0 && share < 1.0) OctaveShare(type, share) else null
        }
    }
}

/** An octave made of [main] and [mix]'s share of another type: the types and their weights, [main] first. */
internal fun octaveParts(main: OctaveType, mix: OctaveShare?): List<Pair<OctaveType, Double>> =
    if (mix == null || mix.type == main) listOf(main to 1.0) else listOf(main to 1.0 - mix.share, mix.type to mix.share)

/**
 * A place between the temperament octave and the end of the range where the octave has a type and a width of its
 * own (8 Nov 2026): on key [midi] the octave of [type] stands [widthCents] from beatless, and the octaves between two
 * places move key by key from one to the other, as they always moved between the temperament octave and the lowest
 * key or C8. Worded and stored here; the targets it makes are [TuningSession.curveTargetF1]'s.
 */
data class StretchPoint(
    val midi: Int,
    val type: OctaveType,
    val widthCents: Double,
    /** A share of a second type in this place's octave (23 Nov 2026); none: [type] alone. */
    val mix: OctaveShare? = null,
) {
    companion object {
        /** The points as a line of text, for the settings and the saved tuning; a mix after the width, ":O4_2:0.4". */
        fun encode(points: List<StretchPoint>): String = points.joinToString(",") {
            "${it.midi}:${it.type.name}:${it.widthCents}" + (it.mix?.let { m -> ":" + OctaveShare.encode(m) } ?: "")
        }

        /** The points of a line of text; one that does not read, or stands out of range, is left out. */
        fun decode(text: String): List<StretchPoint> = text.split(",").mapNotNull { one ->
            val p = one.split(":")
            val midi = p.getOrNull(0)?.toIntOrNull()
            val type = OctaveType.entries.firstOrNull { it.name == p.getOrNull(1) }
            val width = p.getOrNull(2)?.toDoubleOrNull()
            val mix = if (p.size == 5) OctaveShare.decode(p[3] + ":" + p[4]) else null
            if ((p.size == 3 || (p.size == 5 && mix != null)) && midi != null && midi in TunerSettings.MIN_LOWEST_KEY..TunerSettings.MIDI_C8 && type != null &&
                width != null && width.isFinite() && width in TunerSettings.MIN_WIDTH_CENTS..TunerSettings.MAX_WIDTH_CENTS
            ) StretchPoint(midi, type, width, mix) else null
        }
    }
}

/**
 * How [TunerSettings.blend] makes a key's octave: [share] of the way, in cents, from where type [inner] is beatless to
 * where [outer] is, at [width] from beatless.
 */
data class OctaveBlend(
    val inner: OctaveType,
    val outer: OctaveType,
    val share: Double,
    val width: Double,
    /**
     * Every type in the octave and its weight, the weights summing to one (23 Nov 2026): [inner] at 1 - [share] and
     * [outer] at [share] unless a place or an end carries a mix ([OctaveShare]), whose types then share their place's
     * weight. The target is the weighted mean, in cents, of where each type is beatless.
     */
    val parts: List<Pair<OctaveType, Double>> = mergeParts(listOf(inner to 1.0 - share, outer to share)),
)

/** [parts] with each type once, its weights added, in the order the types first come, none of weight 0. */
internal fun mergeParts(parts: List<Pair<OctaveType, Double>>): List<Pair<OctaveType, Double>> {
    val order = ArrayList<OctaveType>()
    val sum = HashMap<OctaveType, Double>()
    for ((t, w) in parts) { if (t !in sum) order += t; sum[t] = (sum[t] ?: 0.0) + w }
    return order.map { it to sum.getValue(it) }.filter { it.second > 0.0 }
}

/**
 * Everything the tuner sets in Settings. Values that determine a target
 * frequency live in the Temperament tab. The stretch is the tuner's: an
 * octave type and an octave width for each of four regions — the wound
 * strings, the plain-wire bass, the middle, the treble. Interval weights
 * are stored for a later stretch calculation and apply to nothing yet.
 */
data class TunerSettings(
    // TEMPERAMENT
    /** Lowest note of the temperament octave; the session runs from A4 down to here. */
    val temperamentLowMidi: Int = 57,          // A3
    /**
     * Highest note of the temperament octave, A4 to C5 (Peter, 15 Nov 2026: "Start ... End: A4 also with + and -. Default
     * is A3-A4"; A4 stays inside, being set first and the note the tuning is built from). Above A4 the temperament's
     * stretched semitone runs on (TuningSession.temperamentF1); the treble begins one key higher.
     */
    val temperamentHighMidi: Int = 69,         // A4
    /**
     * The temperament the tuning is laid out in (Peter, 22 Nov 2026): equal, or a named historical one, as offsets from
     * equal temperament by note name, A at 0, over the stretch ([at.clavierhaus.claviertuner.tuning.NamedTemperament]).
     */
    val temperament: at.clavierhaus.claviertuner.tuning.NamedTemperament = at.clavierhaus.claviertuner.tuning.NamedTemperament.EQUAL,
    /**
     * The order of working: on, the temperament octave is walked first and
     * each of its notes asks for Done (leaving one does not register it);
     * off, leaving any note registers it. A preference of the route only —
     * what a tuning samples before it starts is the same either way, the keys
     * of [SAMPLE_SET] (one sampling law in both editions, Peter's word of
     * 4 Oct 2026; a set again since 29 Nov 2026). The preference stays —
     * Peter's word, 4 Oct 2026, 14:34. Off by default: the professional's way.
     */
    val temperamentFirst: Boolean = false,
    // STRETCH — three octave types, no borders (29 Oct 2026): the middle's is beatless at the temperament octave's
    // edges, the bass's at the lowest key, the treble's at C8, and every octave between blends by key from the
    // middle's to the outer one ([outerShare]). Until then the bass's type held from the lowest key up to an octave
    // above the lowest plain string, and the switch to the middle's on one key broke the 225's thirds F3-A3 (29 Oct).
    val octaveBass: OctaveType = OctaveType.O6_3,
    val octaveMiddle: OctaveType = OctaveType.O4_2,
    /**
     * 4:1 by default since 23 Oct 2026 (Peter, at the Steinway B: "4:2 should stay, but treble default
     * should go to 4:1"); 4:2 from 4 Oct stood 3.4 c sharp of the 225 as tuned (Pro docs/FINDINGS.md §32)
     * and stays a choice, as do 3:1 and the rest.
     */
    val octaveTreble: OctaveType = OctaveType.O4_1,
    /**
     * How wide the octave is tuned beyond the partials' coincidence, cents
     * at the partial read (0 = beatless; below 0 narrower than beatless, since 8 Nov 2026: one signed
     * width, the same in every region). Wide means the lower note flatter, the upper sharper. On the 225 as its tuner left it, the wound bass
     * stood some 8–12 cents wide of 6:3 and the plain bass near beatless;
     * that is his choice, not a default — and the far width below is how
     * one bass region says it.
     */
    val widthBass: Double = 0.0,
    val widthMiddle: Double = 0.0,
    val widthTreble: Double = 0.0,
    /**
     * The width at the far end of each region — the lowest key for the
     * bass, C8 for the treble — interpolated by key from the region's width
     * at the end nearest the temperament octave (the value above). Null:
     * the same at both ends. A tuner's ear may want the low bass wider the
     * lower it goes (the 225's, 30 Sept): this is that.
     */
    val widthBassFar: Double? = null,
    val widthTrebleFar: Double? = null,
    /**
     * Further places between the temperament octave and the ends of the range ([StretchPoint]); none by default, and
     * with none the octaves blend from the middle's type straight to the outer one ([outerShare]).
     */
    val stretchPoints: List<StretchPoint> = emptyList(),
    /**
     * A share of a second octave type at the lowest key, in the temperament octave and at C8 (23 Nov 2026): the octave's
     * target that share of the way, in cents, towards where the second type is beatless. Offered by no screen since
     * 24 Nov 2026, and taken out of stored settings ([SettingsModel]). None: each end's type alone, as before. Of the types its place offers ([BASS_PLACE_OCTAVES],
     * [MIDDLE_OCTAVES], [TREBLE_OCTAVES]); a mix of 4:1 at the lowest key counts only as [onPoints] allows a 4:1 there.
     */
    val mixBass: OctaveShare? = null,
    val mixMiddle: OctaveShare? = null,
    val mixTreble: OctaveShare? = null,
    /** Interval weights 0..10 for the stretch calculation. */
    val weightOctave: Int = 10,
    val weightTwelfth: Int = 4,
    val weightDoubleOctave: Int = 6,
    val weightFifth: Int = 2,
    // PIANO
    /**
     * Lowest plain (unwound) string. The stretch does not depend on it (29 Oct 2026: set to G2 on the 225, whose
     * plain wire starts at E2, it put the bass's 10:5 on F3-G3 through the old border an octave above it). Before
     * the sampling has drawn a curve, a note not yet measured borrows the nearest measured string of its own kind
     * of wire; the session runs down to here at least.
     */
    val lowestUnwoundMidi: Int = 43,           // G2
    /**
     * The instrument's lowest key: A0 on the piano as it is built; a Pro
     * setting for the few that go lower (F0 on the Bösendorfer 225, C0 on
     * the Imperial). FOSS pins A0 ([SettingsModel.lowestKeyFixed]; free to
     * set in both from 4 to 19 Oct 2026). The session runs down to here.
     */
    val lowestKeyMidi: Int = 21,               // A0
    // LANGUAGE
    /** The language of the screens: a tag the strings table has, or "" for the system's. */
    val language: String = "",
    /** The Help tab's text size, sp: A− and A+ on every Help page step it (Peter, 12 Oct 2026). Help only. */
    val helpTextSp: Int = 14,
    // WORKFLOW
    /**
     * The tuning screen follows the key struck: when a strike is another
     * note of the session and the note on screen is not heard, the screen
     * moves to it and the note left is kept (as leaving does). Never inside
     * an unfinished temperament octave, which is walked with Done.
     */
    val autoNote: Boolean = true,
    // PRECISION
    /** The partial read matches within this of its target, Hz: the beat rate the tuner accepts as gone. */
    /**
     * How close a partial must stand to its target to turn green, in cents.
     * Cents and not Hertz: a tenth of a Hertz is a cent at F3 and a twelfth of a
     * cent at C7. The default is about twice the scatter the recordings show between
     * strikes of one string, so green cannot promise more than the measurement has.
     */
    /** The tuner's tolerance, cents; [at.clavierhaus.claviertuner.tuning.TuningSession.MATCH_CENTS] says where the figure comes from. */
    val matchCents: Double = 1.5,
    /**
     * The reading is the string's clean partials read together — a partial
     * that beats on its own is left out and named (CleanReading). Off: the
     * partial being tuned alone, as an ETD reads. Tapping a partial under
     * Partials reads that partial alone either way.
     */
    val cleanPartials: Boolean = true,
    /** What the strobe shows: every partial, the lowest [strobeCount], or one band (StrobeMode, 31 Oct 2026). A tuner starts on one band: [SettingsModel]'s defaults. */
    val strobeMode: StrobeMode = StrobeMode.ALL,
    /**
     * How many bands [StrobeMode.LIMIT] shows: the lowest so many of the partials offered for the note, the band
     * being tuned always among them (Peter, 30 Oct 2026: "TuneLab gets away with 4, but we should give a user a
     * chance to choose any number he wants"; 31 Oct: "Limit to 4"). 1 to [MAX_STROBE_COUNT].
     */
    val strobeCount: Int = 4,
    /**
     * The bands come up together: nothing is drawn until every band of the row has been read, or until
     * [STROBE_TOGETHER_WAIT_S] after the first came up, and then all at once. Off: each band comes up
     * as soon as its own partial is read. Either way a band fades in over [STROBE_FADE_S] (Peter, 30 Oct
     * 2026: "a middle ground: we offer it in Settings").
     */
    val strobeTogether: Boolean = false,
    /**
     * Above C6, two bars in the strobe's place (OctaveBars, an experiment, 16 Nov 2026): the key an octave below, struck
     * alone, and the key being tuned, struck alone after it, its target taken from the key below as it sounds. Off: the
     * strobe as below C6. An edition's choice since 7 Dec 2026 (Plus and Pro's Treble octaves); the open source app holds
     * it off ([SettingsModel.strobeOnly]).
     */
    val octaveBars: Boolean = true,
    /**
     * The reading's memory, seconds: how far back the shown reading looks.
     * 0.15 s shows every wobble as it happens (Verituner's); longer steadies
     * the bell in a noisy room or on a string that wanders, at the price of
     * a beat shown slower than it is. The tuner's control over the averaging.
     */
    val readingMemoryS: Double = 0.15,
    /**
     * The strobe's equalizer, seconds: how far back the ratio that places each band other than the one being tuned
     * is averaged ([at.clavierhaus.claviertuner.measure.BandPlaces]). 0, the default: the whole strike so far, every
     * wobble and false beat shown against it; shorter evens the bands' wobble out (Peter, 31 Oct 2026).
     */
    val bandAveragingS: Double = 0.0,
    /** Partials above this note are not offered: nothing up there helps a tuning. */
    val highestPartialMidi: Int = 99,          // D#7
    // RECORDING
    /**
     * A red button on the tuning screen that records what the microphone
     * hears, from tap to tap: uncompressed PCM, the unprocessed source,
     * 48 kHz, 16 bit, one WAV per recording in the phone's Recordings. For
     * the workshop's recordings and for hearing again what the app read. Off by
     * default: about 6 MB a minute.
     */
    val recordPcm: Boolean = false,
    // PROBE
    /**
     * A play button beside the recording button that feeds a recording to the
     * engine in place of the microphone (docs/PROBE.md). Off by default and
     * meant to stay off: it is a workshop tool, and a tuner who forgets it is
     * on is tuning to yesterday's piano.
     */
    val probe: Boolean = false,
    // DISPLAY
    /**
     * The phone's navigation bar (Back, Home, the app switcher) and status bar, outside the tuning
     * screen, which hides both always. Shown by default, so the way out of the app is in sight (two
     * forum testers, 19 Oct 2026); off for the tuner who wants the whole screen (Peter, 23 Oct 2026).
     */
    val showNavigationBar: Boolean = true,
    val showStatusBar: Boolean = true,
    /**
     * What the tuning screen shows, each the tuner's to switch off (Peter, 20 Dec 2026, 18:35: "Strip the interface of
     * unnecessary clutter ... an option under 'app' in settings that gives the option of what to show in the tuning
     * window. Default is that every switch in 'On'"): A4 with its pitch, the octave types and the strobe's choice at the
     * top, and under the note what it is tuned to ("Does it help a tuner in his work? No. Instead it keeps changing").
     * The three steps left the tuning screen the same hour, with no switch (18:38).
     */
    val showA4: Boolean = true,
    val showOctaves: Boolean = true,
    val showStrobeChoice: Boolean = true,
    val showKeyInfo: Boolean = true,
    /**
     * The strobe's wait after a strike ([attackS]) with its − and + beside the note's name on the tuning screen (Peter,
     * 20 Dec 2026, 19:01: it "goes to the tuning window, right to the note nam ... And the time after attack has an
     * on/off switch under app settings"). Off: the control is not drawn; the wait the tuner set stays in force.
     */
    val showAttack: Boolean = true,
    /**
     * How long after a strike the strobe waits before it shows that strike, seconds; the tuner's, by − and + in steps
     * of [ATTACK_STEP_S] (Peter, 20 Dec 2026, 18:35: "a + and minus button for attack display, starting with our current
     * default of 0.15 seconds in steps of 0.05 seconds until the tuner feels comfortable with what he sees"). A string
     * sounds sharper in its attack sound than in its decay sound: on A4, single strings of the 225 and the Steinway D
     * (11 recordings of 16 and 22 Sept 2026, measured 20 Dec), partial 1 stood 1.8 and 1.9 cents above its own pitch
     * of 0.8-1.6 s after the strike at 0.1-0.2 s, 0.6 and 1.0 at 0.2-0.4 s, 0.1 and 0.3 at 0.4-0.8 s. The tuner does
     * not hear it (Peter: "As a tuner I do not perceive this in my ear. As a tuner who goes by the visual it is
     * irritating"). Nothing is averaged or computed for it: the readings of the wait are not drawn
     * ([at.clavierhaus.claviertuner.TuningController.inAttack]). An experiment; the value is found at the piano.
     */
    val attackS: Double = 0.15,
) {
    /**
     * One band ([StrobeMode.ONE]), the octave's partial: the partial on which the note meets its octave partner by the
     * region's octave type -- 4:2 gives the upper note's partial 2 and the lower note's 4, 6:3 gives 3 and 6, 2:1, 4:1
     * and 3:1 the upper note's 1 -- which is the partial the target is computed on; in the temperament octave and on
     * A4, which have no octave type, partial 2, as in 4:2 (Gregor and Peter, 28 Oct 2026). Its motion is the clean
     * partials read together (Peter, 31 Oct 2026: "one strobe only with an average display"); until then it was that
     * partial's own reader alone.
     */
    val strobeOne: Boolean get() = strobeMode == StrobeMode.ONE

    companion object {
        /** The most bands [strobeCount] can ask for: every partial the app reads. */
        const val MAX_STROBE_COUNT = at.clavierhaus.claviertuner.measure.Partials.MAX
        /** A band fades in over this, seconds, from the moment it is drawn (Peter, 30 Oct 2026: "smooth their appearance for 300 ms"). */
        const val STROBE_FADE_S = 0.3
        /**
         * With [strobeTogether], the row waits for its slowest band no longer than this, seconds, after its first band
         * came up; a band read later joins on its own. The slowest first readings of the strobe on the 225's single
         * strings were 0.77 s (C3, partial 8) and 0.83 s (C2, partial 8) after the strike (Pro docs/FINDINGS.md §34).
         */
        const val STROBE_TOGETHER_WAIT_S = 0.8
        /** Help's text size runs from [MIN_HELP_SP] to [MAX_HELP_SP] in steps of [HELP_SP_STEP] (Peter, 12 Oct 2026: 12 to 22). */
        const val MIN_HELP_SP = 12
        const val MAX_HELP_SP = 22
        const val HELP_SP_STEP = 2
        /** Help's text size one step up ([direction] +1, A+) or down (−1, A−), kept within its range. */
        fun helpTextStep(sp: Int, direction: Int): Int = (sp + direction * HELP_SP_STEP).coerceIn(MIN_HELP_SP, MAX_HELP_SP)
        /**
         * The octave types offered per region (30 Oct 2026, Peter: "check our offered choices against real usability
         * in the respective registers and reduce those choices"). Every type was offered everywhere until then. What
         * is kept is what the strings of three small pianos sound: of each type's two meeting partials,
         * how often both stand within 20 dB of their string's loudest, per register (Pro research/ProbeOctaveStyle.kt;
         * the Knight upright of VCSL, BiVib's Yamaha DU1A at two strengths; Pro docs/STRETCH.md
         * §8). In the bass A0-B1, 4:2, 6:3 and 10:5 are heard in 62-100 % of the octaves, 2:1 in 37-73 % (the first
         * partial is weak there) and 8:4 in 6-62 %; at the temperament octave A3-A4, 2:1 in 72-100 %, 4:2 in 18-42 %,
         * 6:3 in 0-16 %; in the treble A#4-B5, 2:1 in 75-100 %, 4:1 in 66-85 %, 3:1 in 64-66 %, 4:2 in 16-28 % on the
         * uprights and 42-71 % on two grands (VCSL's Steinway B and Kawai, measured the same evening), the wider ones
         * never. 4:2 stays in the treble on Peter's word (23 Oct 2026: "4:2 should stay"); taken out with the rest on 30 Oct
         * and put back the same evening when the grands were measured. 4:1 in the bass and 4:1 or 3:1 in the middle also never gave a target: the partner crossed
         * the temperament octave and the chain came back to where it began (OctaveChoicesTest).
         */
        val BASS_OCTAVES: List<OctaveType> = listOf(OctaveType.O4_2, OctaveType.O6_3, OctaveType.O10_5)
        val MIDDLE_OCTAVES: List<OctaveType> = listOf(OctaveType.O2_1, OctaveType.O4_2)
        val TREBLE_OCTAVES: List<OctaveType> = listOf(OctaveType.O2_1, OctaveType.O4_2, OctaveType.O4_1, OctaveType.O3_1)
        /**
         * What a place below the temperament octave may be made of, or a share of it (23 Nov 2026): the bass's types and
         * the double octave 4:1 and 12:6. A region is never offered the last two. 4:1
         * counts only where every key it reaches has its partner two octaves up at or below the temperament octave's end
         * ([onPoints]): beyond it the partner is a treble key, whose chain comes back down, the loop of OctaveChoicesTest.
         */
        val BASS_PLACE_OCTAVES: List<OctaveType> = BASS_OCTAVES + listOf(OctaveType.O4_1, OctaveType.O12_6)
        const val MIN_TEMPERAMENT_LOW = 48     // C3
        const val MAX_TEMPERAMENT_LOW = 57     // A3
        /** Top of the temperament octave at its lowest: A4, the note the session is defined on. */
        const val TEMPERAMENT_HIGH = 69        // A4
        /** … and at its highest, its end with + (15 Nov 2026). */
        const val MAX_TEMPERAMENT_HIGH = 72    // C5
        const val MIDI_C8 = 108
        const val MIDI_A0 = 21
        /** The strobe's wait after a strike ([attackS]): its step, and how far − and + go. */
        const val ATTACK_STEP_S = 0.05
        const val MIN_ATTACK_S = 0.0
        const val MAX_ATTACK_S = 2.0
        /** [seconds] moved by [steps] of [ATTACK_STEP_S], on the steps' own grid and within the limits. */
        fun attackStepped(seconds: Double, steps: Int): Double =
            ((kotlin.math.round(seconds / ATTACK_STEP_S) + steps) * 5.0 / 100.0).coerceIn(MIN_ATTACK_S, MAX_ATTACK_S)
        const val MIN_MEMORY_S = 0.15
        const val MAX_MEMORY_S = 1.2
        val MEMORY_STEPS = listOf(0.15, 0.3, 0.6, 1.2)
        /** The equalizer's steps, seconds, shortest first; 0 is the whole strike. */
        val BAND_AVERAGING_STEPS = listOf(0.15, 0.3, 0.6, 1.2, 0.0)
        const val MIN_LOWEST_KEY = 12          // C0, the 97-key Imperial
        const val MAX_LOWEST_KEY = 40          // E2: never above the lowest plain string in practice
        const val MIN_UNWOUND = 28             // E1
        const val MAX_UNWOUND = 60             // C4
        const val MIN_HIGHEST_PARTIAL = 84     // C6
        const val MAX_HIGHEST_PARTIAL = 108    // C8
        const val MAX_WIDTH_CENTS = 20.0
        /** One signed width, the same in every region: as far narrower than beatless as it may go wider. */
        const val MIN_WIDTH_CENTS = -MAX_WIDTH_CENTS
        /**
         * The one sampling law (docs/ENGINE.md §1), since 29 Nov 2026 a set of keys, every one of them sampled, each
         * string alone with the mutes in (Peter: "When we have a defined set of ... strings, then we have a solid ground
         * for a real variety ... these keys get a red marker until the key with mutes is struck and this is where it
         * turns green"): C1, C2 and C3, the wound bass and where it ends, which give the bass's octave suggestion its two
         * octaves (OctaveSuggestion); A3, the temperament octave's foot, A4 being set first; C4 and C5, the middle; C6 and
         * G6, the treble up to [SAMPLE_HIGHEST_MIDI]. Other keys may be sampled besides and add to the curve. On the 1886
         * Steinway B's strings alone, three to seven bass keys predict the bass's other strings alike (CURVE.md of the
         * private repositories, 29 Nov 2026). Before: any eight strings besides A4 (MIN_SAMPLES; six until 30 Oct 2026),
         * from 16 Nov with one in the lowest octave and one in the top, the key to strike next offered and never asked.
         */
        val SAMPLE_SET: List<Int> = listOf(24, 36, 48, 57, 60, 72, 84, 91)

        /**
         * The highest key sampling takes: G6 (Peter, 26 Oct 2026, 21:28). Above it a string's B does not
         * repeat from strike to strike on the 225's recordings of 22 Sept -- at partial 4, F6 0.16 c, G#6 4.4 c,
         * B6 32 c, E7 109 c, against 0.05-0.16 c in C3-B4 -- because two or three partials are all a treble
         * string offers the fit; a value that does not repeat is not a measurement, and as a sample it would
         * bend the curve. Keys above are tuned as before, on the curve carried up from the samples below.
         * G6 itself has no repeated take; the line between F6 (repeats) and G#6 (does not) is Peter's.
         */
        const val SAMPLE_HIGHEST_MIDI = 91
    }

    /** True for a wound string: below the lowest plain one. */
    fun isWound(midi: Int): Boolean = midi < lowestUnwoundMidi

    /** The stretch page [midi] lies on, 0..2: bass, middle, treble — the order of the Stretch pages in Settings. */
    fun regionOf(midi: Int): Int = when {
        midi < temperamentLowMidi -> 0
        midi > temperamentHighMidi -> 2
        else -> 1
    }

    /**
     * How far [midi]'s octave has moved from the middle's octave type towards the outer one, 0..1 (29 Oct 2026):
     * 0 at the octave next to the temperament octave (G#3 below it, A#4 above it), 1 at the lowest key below and
     * at C8 above, in equal steps by key between. Every octave's target lies this share of the way from where the
     * middle's type makes it beatless to where the outer type does ([TuningSession.curveTargetF1]), so no key
     * differs from its neighbour by more than one step and there is no border anywhere. Measured, not chosen:
     * TuneLab's targets (9 Oct, 3-part tuning 6:3 / 4:2 / 4:1, its own inharmonicity samples; recordings since removed from the corpus, to be measured again) put
     * the octaves on this straight line from G#3 (share −0.05) to A0 (1.00) within 0.05 from F1 to G#3 except at
     * its own inharmonicity breaks (Pro `docs/STRETCH.md`); its manual says the same in words —
     * the lowest and highest intervals beatless, the rest blended gradually, note by note. 0 in the temperament
     * octave, which has no octave type.
     */
    fun outerShare(midi: Int): Double = when {
        midi < temperamentLowMidi -> share(temperamentLowMidi - 1 - midi, temperamentLowMidi - 1 - lowestKeyMidi)
        midi > temperamentHighMidi -> share(midi - temperamentHighMidi - 1, MIDI_C8 - temperamentHighMidi - 1)
        else -> 0.0
    }

    private fun share(steps: Int, span: Int): Double = if (span <= 0) 1.0 else (steps.toDouble() / span).coerceIn(0.0, 1.0)

    /** The outer octave type on [midi]'s side of the temperament octave: the bass's below it, the treble's above, the middle's inside. */
    fun outerTypeFor(midi: Int): OctaveType = when {
        midi < temperamentLowMidi -> octaveBass
        midi > temperamentHighMidi -> octaveTreble
        else -> octaveMiddle
    }

    /**
     * The octave type whose partials [midi] is read on: the one with the larger share in its target — the middle's
     * up to half way ([outerShare] below one half), the outer one beyond. Which partial is read moves no target
     * (TuneLab's manual, p. 17: the curve looks discontinuous where the partial changes, the tuning is not); it is
     * the partial that speaks for the octave the note mostly stands on.
     */
    fun octaveTypeFor(midi: Int): OctaveType {
        // the heaviest part; of two as heavy, the one further out, as at half way between two types
        var best = octaveMiddle; var weight = -1.0
        for ((t, w) in blend(midi).parts) if (w >= weight) { best = t; weight = w }
        return best
    }

    /** How [midi]'s octave is made: between the two places either side of it where there are [stretchPoints], else as [outerShare] says. */
    fun blend(midi: Int): OctaveBlend = onPoints(midi) ?: run {
        val w = outerShare(midi)
        val outer = outerTypeFor(midi)
        val outerMix = when {
            midi < temperamentLowMidi -> bassEndMix(temperamentLowMidi - 1)
            midi > temperamentHighMidi -> mixTreble?.takeIf { it.type in TREBLE_OCTAVES }
            else -> null
        }
        val middle = octaveParts(octaveMiddle, middleMix())
        val parts = mergeParts(middle.map { it.first to it.second * (1 - w) } + octaveParts(outer, outerMix).map { it.first to it.second * w })
        OctaveBlend(octaveMiddle, outer, w, widthFor(midi), parts)
    }

    /** The temperament octave's mix, of the middle's types only. */
    internal fun middleMix(): OctaveShare? = mixMiddle?.takeIf { it.type in MIDDLE_OCTAVES }

    /**
     * The mix at the lowest key, of the types a bass place may have; one of 4:1 only where the keys between the lowest
     * and the next place up, [next], keep their partner two octaves up at or below the temperament octave's end.
     */
    private fun bassEndMix(next: Int): OctaveShare? = mixBass?.takeIf {
        it.type in BASS_PLACE_OCTAVES && (it.type != OctaveType.O4_1 || next - 1 + 24 <= temperamentHighMidi)
    }

    /**
     * [midi]'s octave between the places either side of it, null where its side of the range has no point: the
     * temperament octave's edge (the middle's type and width), the points outward, the end of the range (the outer
     * type and its far width). A point counts only strictly between the edge and the end, of a type its side offers,
     * which keeps the partners on the chain that ends in the temperament octave ([BASS_OCTAVES], [TREBLE_OCTAVES]).
     */
    private fun onPoints(midi: Int): OctaveBlend? {
        val below = midi < temperamentLowMidi
        if (!below && midi <= temperamentHighMidi) return null
        val edge = StretchPoint(if (below) temperamentLowMidi - 1 else temperamentHighMidi + 1, octaveMiddle, widthMiddle, middleMix())
        val offered = if (below) BASS_PLACE_OCTAVES else TREBLE_OCTAVES
        val candidates = stretchPoints.filter { p ->
            (if (below) p.midi > lowestKeyMidi && p.midi < edge.midi else p.midi > edge.midi && p.midi < MIDI_C8) &&
                p.type in offered && (p.mix == null || p.mix.type in offered)
        }.distinctBy { it.midi }.sortedBy { if (below) -it.midi else it.midi }
        // outward from the edge, a bass place with 4:1 in it counts only where the keys from it up to the next place
        // kept keep their partner two octaves up at or below the temperament octave's end (BASS_PLACE_OCTAVES)
        val inside = ArrayList<StretchPoint>()
        for (p in candidates) {
            val next = inside.lastOrNull() ?: edge
            if (below && (p.type == OctaveType.O4_1 || p.mix?.type == OctaveType.O4_1) && next.midi - 1 + 24 > temperamentHighMidi) continue
            inside += p
        }
        if (inside.isEmpty()) return null
        val end = if (below) StretchPoint(lowestKeyMidi, octaveBass, widthBassFar ?: widthBass, bassEndMix(inside.last().midi))
        else StretchPoint(MIDI_C8, octaveTreble, widthTrebleFar ?: widthTreble, mixTreble?.takeIf { it.type in TREBLE_OCTAVES })
        val out = abs(midi - edge.midi)
        for ((a, b) in (listOf(edge) + inside + end).zipWithNext()) {
            if (out > abs(b.midi - edge.midi)) continue
            val w = abs(midi - a.midi).toDouble() / abs(b.midi - a.midi)
            val parts = mergeParts(octaveParts(a.type, a.mix).map { it.first to it.second * (1 - w) } + octaveParts(b.type, b.mix).map { it.first to it.second * w })
            return OctaveBlend(a.type, b.type, w, a.widthCents + (b.widthCents - a.widthCents) * w, parts)
        }
        return OctaveBlend(end.type, end.type, 1.0, end.widthCents, octaveParts(end.type, end.mix))   // past the end: a key below the lowest
    }

    /**
     * True while the stretch has places besides the ends and the temperament octave: the six-point stretch on
     * ([withSixPoints]). Its preset was Pro's alone from 10 to 12 Nov 2026 and is every edition's again (Peter, 12 Nov
     * 2026: "Our 6 point mode will go into foss and be set as default there, with all the other options left to choose
     * and change").
     */
    val hasPlaces: Boolean get() = stretchPoints.isNotEmpty()

    /**
     * These settings with the six-point stretch on or off (8 Nov 2026): on, the ends and the temperament octave's
     * widths and three further places, A2, F5 and A6, the octave leaving the middle's type by F5 instead of holding part
     * of it up to C8; off, the types and widths of a new tuning. A preset of the values below; each stays the tuner's.
     */
    fun withSixPoints(on: Boolean): TunerSettings = if (on) copy(
        octaveBass = OctaveType.O6_3, octaveMiddle = OctaveType.O4_2, octaveTreble = OctaveType.O4_1,
        widthBass = 0.63, widthBassFar = 3.46, widthMiddle = 0.63, widthTreble = 0.63, widthTrebleFar = 0.0,
        stretchPoints = listOf(StretchPoint(45, OctaveType.O6_3, 0.63), StretchPoint(77, OctaveType.O2_1, 0.74), StretchPoint(93, OctaveType.O4_1, 0.49)),
        mixBass = null, mixMiddle = null, mixTreble = null,
    ) else copy(
        octaveBass = OctaveType.O6_3, octaveMiddle = OctaveType.O4_2, octaveTreble = OctaveType.O4_1,
        widthBass = 0.0, widthBassFar = null, widthMiddle = 0.0, widthTreble = 0.0, widthTrebleFar = null, stretchPoints = emptyList(),
        // a preset sets the whole stretch: the ends' mixes go with either (23 Nov 2026)
        mixBass = null, mixMiddle = null, mixTreble = null,
    )

    /**
     * These settings with the bass on [type] (10 Nov 2026, the sampling's suggestion taken, OctaveSuggestion): the bass's
     * end and every place below the temperament octave; the widths and the treble stay as they are. No screen called it
     * from 28 Dec 2026, when the suggestion left them (OctaveSuggestion), until 2 Jan 2027; since then the switch "Bass
     * on 10:5" does ([withBassOnTenFive]).
     */
    fun withBassOctave(type: OctaveType): TunerSettings = copy(
        octaveBass = type,
        stretchPoints = stretchPoints.map { if (it.midi < temperamentLowMidi && type in BASS_OCTAVES) it.copy(type = type) else it },
    )

    /**
     * True while the bass's end stands on 10:5: what the switch "Bass on 10:5 (grands over 200 cm)" shows (Peter, 2 Jan
     * 2027, 09:42: 6:3 the bass's default, "aber vielleicht wieder den Switch mit Flügel >200cm aund 10:5 als Empfehlung
     * dafür angeben"; asked whether to build it named by what it does, off until he turns it on: "Ja"). It is the bass's
     * octave type seen another way: nothing is stored for it, nothing is read from the strings, and no screen sets it by
     * itself. The length is the tuner's to know; what the sampling measures tells no size (OctaveSuggestion's own note).
     */
    val bassOnTenFive: Boolean get() = octaveBass == OctaveType.O10_5

    /** These settings with the switch "Bass on 10:5" [on] or off: the bass on 10:5, or back on 6:3, as [withBassOctave] sets it. */
    fun withBassOnTenFive(on: Boolean): TunerSettings = withBassOctave(if (on) OctaveType.O10_5 else OctaveType.O6_3)

    /** These settings with the place at [point]'s key set to [point]; a key with no place adds none. */
    fun withPoint(point: StretchPoint): TunerSettings = copy(stretchPoints = stretchPoints.map { if (it.midi == point.midi) point else it })

    /**
     * The octave width for [midi], cents, blended as the octave type is ([outerShare]): the middle's width next
     * to the temperament octave, the outer region's at the far end — its far width where one is set
     * ([widthBassFar], [widthTrebleFar]), sliding there from the region's own — in equal steps by key.
     */
    fun widthFor(midi: Int): Double {
        onPoints(midi)?.let { return it.width }
        val w = outerShare(midi)
        val (own, far) = when {
            midi < temperamentLowMidi -> widthBass to widthBassFar
            midi > temperamentHighMidi -> widthTreble to widthTrebleFar
            else -> return widthMiddle
        }
        val outer = own + ((far ?: own) - own) * w
        return widthMiddle + (outer - widthMiddle) * w
    }

    /** The stretch this tuning is tuned to ([Stretch]). */
    fun stretch(): Stretch = Stretch(
        temperamentLowMidi, octaveBass, octaveMiddle, octaveTreble,
        widthBass, widthMiddle, widthTreble, widthBassFar, widthTrebleFar, stretchPoints, temperamentHighMidi, temperament,
        mixBass, mixMiddle, mixTreble,
    )

    /** These settings with [s] as the stretch. */
    fun withStretch(s: Stretch): TunerSettings = copy(
        temperamentLowMidi = s.temperamentLowMidi, octaveBass = s.octaveBass, octaveMiddle = s.octaveMiddle,
        octaveTreble = s.octaveTreble, widthBass = s.widthBass, widthMiddle = s.widthMiddle, widthTreble = s.widthTreble,
        widthBassFar = s.widthBassFar, widthTrebleFar = s.widthTrebleFar, stretchPoints = s.points,
        temperamentHighMidi = s.temperamentHighMidi, temperament = s.temperament,
        mixBass = s.mixBass, mixMiddle = s.mixMiddle, mixTreble = s.mixTreble,
    )
}

/**
 * The settings that make a tuning's targets out of its sampling: the temperament octave and each region's octave type
 * and width, with the piano's size that recommends the bass's. A tuning keeps its own (Peter, 5 Nov 2026, after a treble tuned at 3:1 on the 225 was to be corrected
 * to 4:1: Settings › Stretch is the default for future tunings, changed in the tuning itself): it takes them from the
 * defaults when it begins, the hub's window changes them for this tuning only, and they are saved and continued with
 * it, so a change to the defaults moves no target of a tuning under way (Rule 9).
 */
data class Stretch(
    val temperamentLowMidi: Int,
    val octaveBass: OctaveType,
    val octaveMiddle: OctaveType,
    val octaveTreble: OctaveType,
    val widthBass: Double,
    val widthMiddle: Double,
    val widthTreble: Double,
    val widthBassFar: Double?,
    val widthTrebleFar: Double?,
    /** The tuning's further places ([TunerSettings.stretchPoints]). */
    val points: List<StretchPoint> = emptyList(),
    /** The temperament's end ([TunerSettings.temperamentHighMidi]); A4 for a tuning saved before 15 Nov 2026. */
    val temperamentHighMidi: Int = TunerSettings.TEMPERAMENT_HIGH,
    /** The tuning's temperament ([TunerSettings.temperament]); equal for a tuning saved before 22 Nov 2026. */
    val temperament: at.clavierhaus.claviertuner.tuning.NamedTemperament = at.clavierhaus.claviertuner.tuning.NamedTemperament.EQUAL,
    /** The ends' mixes ([TunerSettings.mixBass]); none for a tuning saved before 23 Nov 2026. */
    val mixBass: OctaveShare? = null,
    val mixMiddle: OctaveShare? = null,
    val mixTreble: OctaveShare? = null,
)

/**
 * Holds the settings, persists every change, and exposes them as a flow.
 * [defaults] is what an unset value is. [lowestKeyFixed] is the one value an
 * edition fixes: the free app's range is A0–C8 and cannot be changed, and
 * Pro sets the lowest key down to C0 for the 225, the Imperial and the Érards
 * (Peter, 19 Oct 2026, 21:59). Whatever is stored, and whatever an update
 * asks, the fixed key is what the settings hold. Everything else the tuner
 * may set in one edition he may set in the other (foss and Pro are one tuner
 * since 4 Oct 2026; the range and the temperament's order were the free
 * app's pins from 25 Sept to then, and from 4 to 19 Oct nothing was pinned).
 */
class SettingsModel(
    private val store: KeyValueStore,
    // a tuner's first run shows one strobe (Peter, 9 Nov 2026; two testers found several in the way): what a new phone
    // starts from, and not the engine's own, which goes on reading every partial when it is told nothing. An edition
    // may start a new phone elsewhere (Pro, 11 Nov 2026) and builds on [FIRST_RUN]
    private val defaults: TunerSettings = FIRST_RUN,
    /** The lowest key an edition fixes, or null where the tuner sets it (Pro). */
    val lowestKeyFixed: Int? = null,
    /**
     * Equal temperament only (the free app; Peter, 23 Nov 2026, 22:00: "FOSS is ET only"): whatever is stored or asked, the
     * temperament is equal. The engine keeps the named temperaments for the editions that offer them.
     */
    val equalOnly: Boolean = false,
    /**
     * The strobe from C#6 to the top as on every key, never the two bars (the open source app; Peter, 7 Dec 2026, 21:32: "a
     * new release on f-droid should carry only the strobe and not mention the extra set up option for tuning top two
     * octaves"): whatever is stored or asked, [TunerSettings.octaveBars] is off. The engine keeps the bars (OctaveBars,
     * StrikePitch) for the editions that offer them, as it keeps the named temperaments.
     */
    val strobeOnly: Boolean = false,
) {
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<TunerSettings> = _settings.asStateFlow()

    fun update(change: (TunerSettings) -> TunerSettings) {
        val s = fixed(change(_settings.value))
        _settings.value = s
        save(s)
    }

    private fun load(): TunerSettings = fixed(loadStored())

    private fun fixed(s: TunerSettings): TunerSettings = offered(unmixed(strobe(equal(lowestKeyFixed?.let { s.copy(lowestKeyMidi = it) } ?: s))))

    private fun strobe(s: TunerSettings): TunerSettings = if (!strobeOnly) s else s.copy(octaveBars = false)

    private fun equal(s: TunerSettings): TunerSettings =
        if (!equalOnly) s else s.copy(temperament = at.clavierhaus.claviertuner.tuning.NamedTemperament.EQUAL)

    /**
     * No screen sets an octave mixed of two types since 24 Nov 2026 (Peter, 13:55: the preset that was made of them "fully
     * removed from all repos"), so mixes a phone stored on 23 Nov give way to the six points, which is what choosing
     * another temperament after them did, and nothing on screen stands on octaves it does not show.
     */
    private fun unmixed(s: TunerSettings): TunerSettings =
        if (s.mixBass == null && s.mixMiddle == null && s.mixTreble == null && s.stretchPoints.none { it.mix != null }) s
        else s.withSixPoints(true)

    /** A region's octave type no longer offered (30 Oct 2026), as an earlier version may have stored it: the region's default. */
    private fun offered(s: TunerSettings): TunerSettings = s.copy(
        octaveBass = s.octaveBass.takeIf { it in TunerSettings.BASS_OCTAVES } ?: defaults.octaveBass,
        octaveMiddle = s.octaveMiddle.takeIf { it in TunerSettings.MIDDLE_OCTAVES } ?: defaults.octaveMiddle,
        octaveTreble = s.octaveTreble.takeIf { it in TunerSettings.TREBLE_OCTAVES } ?: defaults.octaveTreble,
    )

    private fun loadStored(): TunerSettings {
        val d = defaults
        // A phone that has kept settings before is not a new one (the octave types were kept from the first version on).
        // What an edition starts a new phone with is taken whole, its places and the widths at the ends with it; on a
        // phone with settings kept, a key a later version added and it lacks is none, never the edition's start laid
        // over the tuner's own stretch (11 Nov 2026).
        val kept = store.get("octaveBass") != null
        fun i(k: String, v: Int) = store.get(k)?.toIntOrNull() ?: v
        fun f(k: String, v: Double) = store.get(k)?.toDoubleOrNull() ?: v
        // a width at an end: kept as a number, kept empty (none), or never kept (the start's on a new phone)
        fun far(k: String, start: Double?) = store.get(k).let { text -> if (text == null) start else text.toDoubleOrNull() }
            ?.coerceIn(TunerSettings.MIN_WIDTH_CENTS, TunerSettings.MAX_WIDTH_CENTS)
        fun b(k: String, v: Boolean) = store.get(k)?.toBooleanStrictOrNull() ?: v
        fun o(k: String, v: OctaveType) = store.get(k)?.let { n -> OctaveType.entries.firstOrNull { it.name == n } } ?: v
        return TunerSettings(
            temperamentFirst = b("temperamentFirst", d.temperamentFirst),
            temperamentLowMidi = i("temperamentLowMidi", d.temperamentLowMidi),
            temperamentHighMidi = i("temperamentHighMidi", d.temperamentHighMidi)
                .coerceIn(TunerSettings.TEMPERAMENT_HIGH, TunerSettings.MAX_TEMPERAMENT_HIGH),
            temperament = store.get("temperament")?.let { n -> at.clavierhaus.claviertuner.tuning.NamedTemperament.entries.firstOrNull { it.name == n } }
                ?: d.temperament,
            octaveBass = o("octaveBass", d.octaveBass),
            octaveMiddle = o("octaveMiddle", d.octaveMiddle),
            octaveTreble = o("octaveTreble", d.octaveTreble),
            widthBass = f("widthBass", d.widthBass).coerceIn(TunerSettings.MIN_WIDTH_CENTS, TunerSettings.MAX_WIDTH_CENTS),
            widthMiddle = f("widthMiddle", d.widthMiddle).coerceIn(TunerSettings.MIN_WIDTH_CENTS, TunerSettings.MAX_WIDTH_CENTS),
            widthTreble = f("widthTreble", d.widthTreble).coerceIn(TunerSettings.MIN_WIDTH_CENTS, TunerSettings.MAX_WIDTH_CENTS),
            widthBassFar = far("widthBassFar", if (kept) null else d.widthBassFar),
            widthTrebleFar = far("widthTrebleFar", if (kept) null else d.widthTrebleFar),
            stretchPoints = store.get("stretchPoints")?.let { StretchPoint.decode(it) } ?: if (kept) emptyList() else d.stretchPoints,
            // a phone that kept settings before 23 Nov 2026 has no mixes; a new one takes the edition's start's
            mixBass = store.get("mixBass").let { if (it == null && !kept) d.mixBass else OctaveShare.decode(it) },
            mixMiddle = store.get("mixMiddle").let { if (it == null && !kept) d.mixMiddle else OctaveShare.decode(it) },
            mixTreble = store.get("mixTreble").let { if (it == null && !kept) d.mixTreble else OctaveShare.decode(it) },
            weightOctave = i("weightOctave", d.weightOctave),
            weightTwelfth = i("weightTwelfth", d.weightTwelfth),
            weightDoubleOctave = i("weightDoubleOctave", d.weightDoubleOctave),
            weightFifth = i("weightFifth", d.weightFifth),
            lowestUnwoundMidi = i("lowestUnwoundMidi", d.lowestUnwoundMidi),
            lowestKeyMidi = i("lowestKeyMidi", d.lowestKeyMidi).coerceIn(TunerSettings.MIN_LOWEST_KEY, TunerSettings.MAX_LOWEST_KEY),
            autoNote = b("autoNote", d.autoNote),
            cleanPartials = b("cleanPartials", d.cleanPartials),
            // the mode, or, from a phone that kept the two settings before 31 Oct 2026, what they meant: the octave's
            // partial is one band, a number is the limit, and 0 was all
            strobeMode = store.get("strobeMode")?.let { m -> StrobeMode.entries.firstOrNull { it.name == m } } ?: when {
                b("strobeOne", false) -> StrobeMode.ONE
                i("strobeCount", 0) > 0 -> StrobeMode.LIMIT
                store.get("strobeOne") != null -> StrobeMode.ALL
                else -> d.strobeMode
            },
            strobeCount = i("strobeCount", d.strobeCount).let { if (it <= 0) d.strobeCount else it }.coerceIn(1, TunerSettings.MAX_STROBE_COUNT),
            strobeTogether = b("strobeTogether", d.strobeTogether),
            octaveBars = b("octaveBars", d.octaveBars),
            readingMemoryS = f("readingMemoryS", d.readingMemoryS).coerceIn(TunerSettings.MIN_MEMORY_S, TunerSettings.MAX_MEMORY_S),
            bandAveragingS = f("bandAveragingS", d.bandAveragingS).takeIf { it in TunerSettings.BAND_AVERAGING_STEPS } ?: d.bandAveragingS,
            language = store.get("language") ?: d.language,
            helpTextSp = i("helpTextSp", d.helpTextSp).coerceIn(TunerSettings.MIN_HELP_SP, TunerSettings.MAX_HELP_SP),
            matchCents = f("matchCents", d.matchCents),
            highestPartialMidi = i("highestPartialMidi", d.highestPartialMidi),
            recordPcm = b("recordPcm", d.recordPcm),
            probe = b("probe", d.probe),
            showNavigationBar = b("showNavigationBar", d.showNavigationBar),
            showStatusBar = b("showStatusBar", d.showStatusBar),
            showA4 = b("showA4", d.showA4),
            showOctaves = b("showOctaves", d.showOctaves),
            showStrobeChoice = b("showStrobeChoice", d.showStrobeChoice),
            showKeyInfo = b("showKeyInfo", d.showKeyInfo),
            showAttack = b("showAttack", d.showAttack),
            attackS = TunerSettings.attackStepped(f("attackS", d.attackS), 0),
        )
    }

    private fun save(s: TunerSettings) {
        store.put("temperamentLowMidi", s.temperamentLowMidi.toString())
        store.put("temperamentHighMidi", s.temperamentHighMidi.toString())
        store.put("temperament", s.temperament.name)
        store.put("octaveBass", s.octaveBass.name)
        store.put("octaveMiddle", s.octaveMiddle.name)
        store.put("octaveTreble", s.octaveTreble.name)
        store.put("widthBass", s.widthBass.toString())
        store.put("widthMiddle", s.widthMiddle.toString())
        store.put("widthTreble", s.widthTreble.toString())
        store.put("widthBassFar", s.widthBassFar?.toString() ?: "")
        store.put("widthTrebleFar", s.widthTrebleFar?.toString() ?: "")
        store.put("stretchPoints", StretchPoint.encode(s.stretchPoints))
        store.put("mixBass", OctaveShare.encode(s.mixBass))
        store.put("mixMiddle", OctaveShare.encode(s.mixMiddle))
        store.put("mixTreble", OctaveShare.encode(s.mixTreble))
        store.put("weightOctave", s.weightOctave.toString())
        store.put("weightTwelfth", s.weightTwelfth.toString())
        store.put("weightDoubleOctave", s.weightDoubleOctave.toString())
        store.put("weightFifth", s.weightFifth.toString())
        store.put("lowestUnwoundMidi", s.lowestUnwoundMidi.toString())
        store.put("lowestKeyMidi", s.lowestKeyMidi.toString())
        store.put("autoNote", s.autoNote.toString())
        store.put("temperamentFirst", s.temperamentFirst.toString())
        store.put("cleanPartials", s.cleanPartials.toString())
        store.put("strobeMode", s.strobeMode.name)
        store.put("strobeCount", s.strobeCount.toString())
        store.put("strobeTogether", s.strobeTogether.toString())
        store.put("octaveBars", s.octaveBars.toString())
        store.put("readingMemoryS", s.readingMemoryS.toString())
        store.put("bandAveragingS", s.bandAveragingS.toString())
        store.put("language", s.language)
        store.put("helpTextSp", s.helpTextSp.toString())
        store.put("matchCents", s.matchCents.toString())
        store.put("highestPartialMidi", s.highestPartialMidi.toString())
        store.put("recordPcm", s.recordPcm.toString())
        store.put("probe", s.probe.toString())
        store.put("showNavigationBar", s.showNavigationBar.toString())
        store.put("showStatusBar", s.showStatusBar.toString())
        store.put("showA4", s.showA4.toString())
        store.put("showOctaves", s.showOctaves.toString())
        store.put("showStrobeChoice", s.showStrobeChoice.toString())
        store.put("showKeyInfo", s.showKeyInfo.toString())
        store.put("showAttack", s.showAttack.toString())
        store.put("attackS", s.attackS.toString())
    }

    companion object {
        /** What a new phone starts from where an edition says nothing else: the engine's own settings with one strobe. */
        val FIRST_RUN = TunerSettings(strobeMode = StrobeMode.ONE)

        /**
         * What a new phone starts from in both editions since 12 Nov 2026: [FIRST_RUN] with the six-point stretch on
         * (Peter: "Our 6 point mode will go into foss and be set as default there, with all the other options left to
         * choose and change"). Taken whole on a phone that has kept no settings; a phone that has keeps its own stretch.
         */
        val NEW_PHONE: TunerSettings get() = FIRST_RUN.withSixPoints(true)
    }
}
