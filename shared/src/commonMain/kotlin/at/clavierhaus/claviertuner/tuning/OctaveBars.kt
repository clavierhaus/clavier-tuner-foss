package at.clavierhaus.claviertuner.tuning

import at.clavierhaus.claviertuner.settings.TunerSettings

/**
 * The top of the range by the octave below, an experiment (Peter, 16 Nov 2026, 10:47: "Starting with C6 our strobe gets a
 * new design. We must break the law on not using notes as reference ... Left one is the tuned reference tone, one string";
 * 10:53, the border: "up to C6 we are good ... C#6 must already be tuned this way"; 18:58, "go").
 *
 * From C#6 up the strobe gives way to two bars: the key an octave below, struck alone, against its own target, and the key
 * on screen, struck alone after it, against a target moved by how far the key below stood from its own. The octave then
 * stands as the stretch sets it, 2:1, 4:1 or whatever the treble's type, on the key below as it sounds, whether or not
 * the octave beats. Struck in turn, never together: struck together, the key below's partial 2 stands 0-21 dB (mostly
 * 5-12) under the upper key's partial 1, and a reading of the one reads both (the Bechstein, 16 Nov 2026,
 * research/octave_pairs_20261116.py in Pro).
 */
object OctaveBars {
    /** C#6, the first key tuned by the key an octave below. */
    const val FROM = 85

    /** The key an octave below [midi]. */
    fun refOf(midi: Int): Int = midi - 12

    /** Whether [midi] is tuned by the two bars under [s] and an edition's [rule]. */
    fun on(s: TunerSettings, midi: Int, rule: OctaveRule = OctaveRule.Default): Boolean = s.octaveBars && rule.on(midi)
}

/**
 * An edition's rule for the two bars, which the engine holds for the editions that offer them and the open source app does
 * not show ([at.clavierhaus.claviertuner.settings.SettingsModel.strobeOnly]): which keys the bars tune, which of them take
 * their target from the key an octave below, where a key struck while another stands on screen takes the screen, and on
 * which keys the bars' place stands with nothing read. An edition hands its own to the controller
 * ([at.clavierhaus.claviertuner.TuningController.octaveRule]); [Default] is the bars as they came on 16 Nov 2026.
 */
interface OctaveRule {
    /** Whether [midi] is tuned by the two bars while they are switched on. */
    fun on(midi: Int): Boolean

    /** Whether the key an octave below sets [midi]'s target; where it does not, it is drawn to compare only. */
    fun referenced(midi: Int): Boolean

    /** The key the screen goes to for [heard], struck while another key stands on screen; null: it goes nowhere. */
    fun follow(heard: Int): Int?

    /** Whether, with the bars switched on, the bars' place stands on [midi] with nothing read. */
    fun placeOnly(midi: Int): Boolean

    /** From C#6 up, every key's target from the key below, the screen going to any key struck. */
    object Default : OctaveRule {
        override fun on(midi: Int): Boolean = midi >= OctaveBars.FROM
        override fun referenced(midi: Int): Boolean = true
        override fun follow(heard: Int): Int? = heard
        override fun placeOnly(midi: Int): Boolean = false
    }
}
