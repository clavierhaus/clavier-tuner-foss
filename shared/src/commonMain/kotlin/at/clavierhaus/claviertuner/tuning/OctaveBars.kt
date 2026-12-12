package at.clavierhaus.claviertuner.tuning

import at.clavierhaus.claviertuner.settings.TunerSettings

/**
 * The top of the range by the octave below, an experiment (Peter, 16 Nov 2026, 10:47: "Starting with C6 our strobe gets a
 * new design. We must break the law on not using notes as reference ... Left one is the tuned reference tone, one string";
 * 10:53, the border: "up to C6 we are good ... C#6 must already be tuned this way"; 18:58, "go").
 *
 * From C6 up the strobe gives way to two bars: the key an octave below, struck alone, against its own target, and the key
 * on screen, struck alone after it, against a target moved by how far the key below stood from its own. The octave then
 * stands as the stretch sets it, 2:1, 4:1 or whatever the treble's type, on the key below as it sounds, whether or not
 * the octave beats. Struck in turn, never together: struck together, the key below's partial 2 stands 0-21 dB (mostly
 * 5-12) under the upper key's partial 1, and a reading of the one reads both (the Bechstein, 16 Nov 2026,
 * research/octave_pairs_20261116.py in Pro).
 *
 * Since 12 Dec 2026 (Peter, 14:44: "catch every note from C5 to D6 for the left reference bar"; asked, the keys C6 to D7,
 * "without returning to the strobe ... but the note is not registered as a reference note"): the bars start at C6, a key
 * lower than the C#6 of 16 Nov, and the key below sets the target up to D7 only ([referenced]); from D#7 up the bars stay,
 * the key below drawn to compare, and the key's target is the tuning's own, as on every key below C6.
 */
object OctaveBars {
    /** C6, the first key of the two bars (C#6 from 16 Nov to 12 Dec 2026). */
    const val FROM = 84

    /** D7, the last key whose target the key an octave below sets (D6, the last such key below). */
    const val REFERENCED_TO = 98

    /** The key an octave below [midi]. */
    fun refOf(midi: Int): Int = midi - 12

    /** Whether [midi] is tuned by the two bars under [s]. */
    fun on(s: TunerSettings, midi: Int): Boolean = s.octaveBars && midi >= FROM

    /** Whether the key an octave below [midi] sets [midi]'s target: C6 to D7; from D#7 up it is drawn to compare only. */
    fun referenced(midi: Int): Boolean = midi in FROM..REFERENCED_TO
}
