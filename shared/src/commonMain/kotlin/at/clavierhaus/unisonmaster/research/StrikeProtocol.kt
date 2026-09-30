package at.clavierhaus.unisonmaster.research

import at.clavierhaus.unisonmaster.tuning.Notes

/*
 * The wobble study: raw recordings of single strings, struck three times
 * each, so the pitch modulation can be measured offline and its repeatability
 * tested. Research tooling; hidden from the interface once the study is done.
 */

/**
 * One recording to make: [strike] of three on [string] of [midi]. A
 * [variant] names a special case of the Reference study (its code goes into
 * the file name) and [note] is the instruction for it, shown on the screen.
 */
data class Take(val midi: Int, val string: StringPos, val strike: Int, val variant: String = "", val note: String = "", val part: String = "") {
    val id: String get() = "${Notes.name(midi)}-${string.code}-s$strike" + (if (variant.isEmpty()) "" else "-$variant")
    /** What to do for this take: the variant's own instruction, or the string position's. */
    val instruction: String get() = note.ifEmpty { string.instruction }
}

enum class StringPos(val code: String, val label: String, val instruction: String) {
    CENTRE("C", "centre string", "Mute the left and right strings; only the centre string sounds."),
    LEFT("L", "left string", "Mute every other string of this note; only the left string sounds."),
    RIGHT("R", "right string", "Mute every other string of this note; only the right string sounds."),
    ALL("U", "all strings", "Nothing muted: the whole unison sounds, as it is."),
}

/** What is being recorded. */
enum class Study(val label: String, val code: String) {
    /** Single strings, three strikes, for the pitch-modulation study. */
    WOBBLE("Wobble", "wobble"),
    /** Every key of the instrument, unmuted, once: the corpus the key detector is tested against. */
    COMPASS("Compass", "compass"),
    /**
     * The reference: the whole instrument, every key one string and every
     * key as it is, and the corner cases at six notes — the recordings the
     * measurement layer is built and judged on while the piano is out of
     * reach (docs/REFERENCE-RECORDING.md).
     */
    REFERENCE("Reference", "reference"),
    /**
     * Every string alone: left, centre and right of every key, one strike
     * each, then the key as it stands — the false-beat map and the
     * inharmonicity of every single string of the instrument, and the
     * unison to set against them (docs/PIANO-2026-10.md). A key with fewer
     * strings skips the positions it does not have.
     */
    STRINGS("Every string", "strings"),
    /** The A's and C's as they stand, sixteen keys, two minutes: a piano's drift, visit by visit. */
    DRIFT("Drift", "drift"),
    /**
     * Stage 1, one string per key: the monochords, the right string of the
     * wound bichords, the left string of the plain trichords — the whole
     * inharmonicity of the piano from one string each, before any pin moves.
     */
    ONE_STRING("Stage 1 · one string", "inharm"),
    /** Stage 2, the other strings: centre and right of every plain trichord — the false-beat map and the unisons. */
    OTHER_STRINGS("Stage 2 · other strings", "outer");

    companion object {
        fun ofCode(code: String?): Study = entries.firstOrNull { it.code == code } ?: WOBBLE
    }
}

/** The pianos of the study; [code] goes into file names. */
enum class Piano(val label: String, val code: String) {
    STEINWAY_D("Steinway D", "D"),
    BOESENDORFER("Bösendorfer", "Boesendorfer"),
    /** The a small grand of October 2026: a short grand, the test of bad inharmonicity. */
    PIANO("a small grand", "piano");

    companion object {
        fun ofCode(code: String?): Piano = entries.firstOrNull { it.code == code } ?: STEINWAY_D
    }
}

object StrikeProtocol {
    const val STRIKES = 3
    const val SAMPLE_RATE = 48_000
    const val DIRECTORY = "Recordings/ClavierTuner"

    private const val C1 = 24
    private const val C2 = 36
    private const val C3 = 48
    private const val C4 = 60
    private const val C6 = 84

    /** The lowest key of the instrument: the Bösendorfer 225 goes down to F0. */
    fun lowestMidi(piano: Piano): Int = when (piano) { Piano.BOESENDORFER -> 17; else -> 21 }

    fun takes(
        piano: Piano, firstPlainMidi: Int = 40, study: Study = Study.WOBBLE,
        firstBichordMidi: Int = BICHORD_FROM, firstTrichordMidi: Int = 40,
    ): List<Take> = when (study) {
        Study.WOBBLE -> wobbleTakes(piano, firstPlainMidi)
        Study.COMPASS -> (lowestMidi(piano)..108).map { Take(it, StringPos.ALL, 1) }
        Study.REFERENCE -> referenceTakes(piano, firstPlainMidi)
        Study.STRINGS -> stringsTakes(piano, firstBichordMidi, firstTrichordMidi)
        Study.DRIFT -> (lowestMidi(piano)..108).filter { it % 12 == 9 || it % 12 == 0 }.map { Take(it, StringPos.ALL, 1) }
        Study.ONE_STRING -> (lowestMidi(piano)..108).map { m ->
            val pos = when {
                m < firstBichordMidi -> StringPos.LEFT      // a monochord: the one string
                m < firstPlainMidi -> StringPos.RIGHT       // a wound bichord: the right string, the wedge on the left
                else -> StringPos.LEFT                      // a plain trichord: the left string, the wedge between the other two
            }
            Take(m, pos, 1, part = PART_STRINGS)
        }
        Study.OTHER_STRINGS -> (maxOf(lowestMidi(piano), firstPlainMidi)..108).flatMap { m ->
            listOf(Take(m, StringPos.CENTRE, 1, part = PART_STRINGS), Take(m, StringPos.RIGHT, 1, part = PART_STRINGS))
        }
    }

    const val PART_STRINGS = "S · every string alone"

    /**
     * Every string alone, then the key as it stands, key by key: the wedge
     * moves once per string and the unison is heard right after its strings,
     * so a string that slipped between takes is caught. Left, centre, right
     * — the tuner skips what a key does not have.
     */
    fun stringsTakes(piano: Piano, firstBichordMidi: Int = BICHORD_FROM, firstTrichordMidi: Int = 40): List<Take> {
        val list = ArrayList<Take>()
        for (m in lowestMidi(piano)..108) {
            // the strings the key has: one below the two-string floor, two below the three-string floor, three above
            val positions = when {
                m < firstBichordMidi -> listOf(StringPos.LEFT)
                m < firstTrichordMidi -> listOf(StringPos.LEFT, StringPos.RIGHT)
                else -> listOf(StringPos.LEFT, StringPos.CENTRE, StringPos.RIGHT)
            }
            for (pos in positions) list += Take(m, pos, 1, part = PART_STRINGS)
            if (positions.size > 1) list += Take(m, StringPos.ALL, 1, part = PART_B)
        }
        return list
    }

    /** Recording length per take: the compass wants only the strike and a few seconds of tone. */
    fun seconds(piano: Piano, midi: Int, study: Study): Int = when (study) {
        Study.COMPASS -> if (midi < 48) 5 else 4
        Study.REFERENCE, Study.STRINGS -> if (midi < C2) 8 else if (midi < C4) 6 else 4
        Study.DRIFT -> if (midi < 48) 5 else 4
        Study.ONE_STRING, Study.OTHER_STRINGS -> if (midi < C2) 8 else if (midi < C4) 6 else 4
        Study.WOBBLE -> seconds(piano, midi)
    }

    /** The six notes of the Reference study's corner cases: the lowest key, both sides of the break, and A2, A4, C6, C7. */
    fun cornerNotes(piano: Piano, firstPlainMidi: Int): List<Int> =
        listOf(lowestMidi(piano), firstPlainMidi - 1, firstPlainMidi, 45, 69, 84, 96).distinct().sorted()

    /**
     * The Reference study, in the order it is recorded:
     *  A. every key, one string — always the left one: a single wedge
     *     between the other strings mutes them on a trichord and a bichord
     *     alike (the centre string needs two, and on a piano where every
     *     string has its own hitch pin the left string is a string like any
     *     other) — one strike: the instrument's inharmonicity and the
     *     single-string reading;
     *  B. every key as it is, nothing muted, one strike — the coupled unison;
     *  C. at the corner notes, the left string struck soft, medium and hard.
     * Detuned unisons, a note under a ringing neighbour and the octave are
     * built from A and B in software, with exact offsets, not set by hand
     * (the session of 22 September, docs/REFERENCE-RECORDING.md).
     * File names carry the variant: "Boesendorfer_A4-L-s3-hard_unproc_…".
     */
    fun referenceTakes(piano: Piano, firstPlainMidi: Int = 40): List<Take> {
        val keys = lowestMidi(piano)..108
        val list = ArrayList<Take>()
        for (m in keys) list += Take(m, StringPos.LEFT, 1, part = PART_A)
        for (m in keys) list += Take(m, StringPos.ALL, 1, part = PART_B)
        for (m in cornerNotes(piano, firstPlainMidi)) {
            val one = StringPos.LEFT
            list += Take(m, one, 1, "soft", "${one.instruction} Strike piano: as softly as the note still speaks.", PART_C)
            list += Take(m, one, 2, "medium", "${one.instruction} Strike mezzo-forte, the usual touch.", PART_C)
            list += Take(m, one, 3, "hard", "${one.instruction} Strike forte, as hard as you would in a pitch raise.", PART_C)
        }
        return list
    }

    /** Below this the 225's bass is monochord; from here to the plain-wire floor, bichords. Set per instrument later. */
    const val BICHORD_FROM = 28   // E1

    const val PART_A = "A · one string"
    const val PART_B = "B · as it is"
    const val PART_C = "C · corner cases"

    /** What to do before the first take of a part: the mutes. */
    fun partSetup(part: String): String = when (part) {
        PART_A -> "One wedge per note, between the centre and right strings (between the two on a bichord): only the left string sounds. Move it along as you go."
        PART_B -> "Mutes out, all of them. The piano as it is."
        PART_C -> "The left string alone again, a wedge beside it: three strikes, soft, medium and hard."
        PART_STRINGS -> "Key by key: the left string alone, the centre, the right (wedges on the others each time), then the wedges out and the key as it stands. Skip a string the key does not have."
        else -> ""
    }

    /** True for a take whose instruction asks for a reading from the second tuner. */
    fun wantsReading(take: Take): Boolean = take.variant == "det3"

    val referenceSetup: List<String> = listOf(
        "Place the phone on the music desk, bottom edge (microphone) towards the strings, and leave it there for the whole session; the same place for every take.",
        "Lid fully open, room quiet, no pedal. Level: a mezzo-forte strike should reach at least a third of full scale on the meter, never red.",
        "Part A, one string per key: a wedge mutes the others, only the left string sounds. Part B: no wedge, the piano as it is. Part C: the left string again, at the corner notes, soft, medium and hard.",
        "Tap Record; when \"Strike now\" appears, play the key and hold it until the recording ends. If a strike goes wrong, tap Redo.",
        "Every take saved is listed in Documents/ClavierTuner/<piano>_manifest.csv.",
    )

    val stringsSetup: List<String> = listOf(
        "Place the phone on the music desk, bottom edge (microphone) towards the strings, and leave it there for the whole session; the same place for every take.",
        "Lid fully open, room quiet, no pedal. Level: a mezzo-forte strike should reach at least a third of full scale on the meter, never red.",
        "Key by key: left string alone, centre alone, right alone — wedges on the other strings each time — then wedges out and the key as it stands. Skip a string the key does not have.",
        "Tap Record; when \"Strike now\" appears, play the key and hold it until the recording ends. If a strike goes wrong, tap Redo. Stop anywhere; the list remembers.",
        "Every take saved is listed in Documents/ClavierTuner/<piano>_manifest.csv.",
    )

    val oneStringSetup: List<String> = listOf(
        "Phone in its place, lid open, no pedal. One string per key: a monochord as it is; on a wound bichord a wedge on the left string, the right one sounds; on a plain trichord a wedge between centre and right, the left one sounds.",
        "Tap Record; when \"Strike now\" appears, play the key mezzo-forte and hold it until the recording ends. If a strike goes wrong, tap Redo. Stop anywhere; the list remembers.",
    )

    val otherStringsSetup: List<String> = listOf(
        "The plain trichords' other two strings, each alone: wedges on the two that must not sound. Centre, then right, key by key.",
        "Tap Record; when \"Strike now\" appears, play the key mezzo-forte and hold it until the recording ends. If a strike goes wrong, tap Redo. Stop anywhere; the list remembers.",
    )

    val driftSetup: List<String> = listOf(
        "Phone in its place, lid open, nothing muted. The A's and C's from the lowest up, once each, as they stand: two minutes.",
        "Tap Record; when \"Strike now\" appears, play the key mezzo-forte and hold it until the recording ends. If a strike goes wrong, tap Redo.",
    )

    val compassSetup: List<String> = listOf(
        "Place the phone on the music desk, bottom edge (microphone) towards the strings. Leave it there for the whole session.",
        "Lid fully open, room quiet, no pedal. Nothing muted.",
        "Every key from the lowest to C8, once. Tap Record; when \"Strike now\" appears, play the key mezzo-forte and hold it until the recording ends.",
        "The piano as it is: unisons need not be clean. If a strike goes wrong, tap Redo.",
    )

    /** The core set across the compass, then the top-stringing comparison (left and right strings). */
    fun wobbleTakes(piano: Piano, firstPlainMidi: Int = 40): List<Take> {
        val notes = when (piano) {
            Piano.BOESENDORFER -> listOf(C1, C2, firstPlainMidi, C3, 57, C4, 69, 72, 81, 84, 93, 96)
            else -> listOf(33, 38, firstPlainMidi, 45, C3, 57, C4, 69, 72, 81, 84, 93, 96)
        }.distinct().sorted()
        val list = ArrayList<Take>()
        for (m in notes) {
            // wound strings below the first plain unison: the left string; plain trichords: the centre string
            val s = if (m < firstPlainMidi) StringPos.LEFT else StringPos.CENTRE
            for (k in 1..STRIKES) list += Take(m, s, k)
        }
        for (m in listOf(69, 84, 96)) for (s in listOf(StringPos.LEFT, StringPos.RIGHT)) {
            for (k in 1..STRIKES) list += Take(m, s, k)
        }
        return list
    }

    /** Recording length per note, as the operator set it at the instrument. */
    fun seconds(piano: Piano, midi: Int): Int = when (piano) {
        Piano.STEINWAY_D -> if (midi >= C6) 5 else 20
        Piano.PIANO -> if (midi < C2) 8 else if (midi < C4) 6 else 4
        Piano.BOESENDORFER -> when {
            midi < C2 -> 10
            midi < C3 -> 12
            midi < C4 -> 10
            midi == C4 -> 8
            else -> 5
        }
    }

    /** "D_A4-C-s2_unproc_20260916-153012.wav" */
    fun fileName(piano: Piano, take: Take, unprocessed: Boolean, stamp: String): String =
        "${piano.code}_${take.id}_${if (unprocessed) "unproc" else "mic"}_$stamp.wav"

    val setup: List<String> = listOf(
        "Place the phone on the music desk, bottom edge (microphone) towards the strings. Leave it there for the whole session.",
        "Lid fully open, room quiet, no pedal.",
        "Mute every string of the note except the one named on the right.",
        "Tap Record. When \"Strike now\" appears, play the key mezzo-forte and hold it down until the recording ends.",
        "Same touch for all three strikes. If a strike goes wrong, tap Redo.",
    )
}

/** 16-bit PCM mono WAV. */
object Wav {
    fun pcm16(samples: FloatArray, sampleRate: Int): ByteArray {
        val data = samples.size * 2
        val out = ByteArray(44 + data)
        fun str(at: Int, s: String) = s.forEachIndexed { i, c -> out[at + i] = c.code.toByte() }
        fun u32(at: Int, v: Int) { for (i in 0..3) out[at + i] = (v ushr (8 * i)).toByte() }
        fun u16(at: Int, v: Int) { out[at] = v.toByte(); out[at + 1] = (v ushr 8).toByte() }
        str(0, "RIFF"); u32(4, 36 + data); str(8, "WAVE")
        str(12, "fmt "); u32(16, 16); u16(20, 1); u16(22, 1); u32(24, sampleRate); u32(28, sampleRate * 2); u16(32, 2); u16(34, 16)
        str(36, "data"); u32(40, data)
        for (i in samples.indices) {
            val v = (samples[i].coerceIn(-1f, 1f) * 32767f).let { if (it >= 0) it + 0.5f else it - 0.5f }.toInt()
            u16(44 + 2 * i, v)
        }
        return out
    }
}
