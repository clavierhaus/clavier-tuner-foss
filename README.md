# Clavier Tuner

**An open-source piano tuning app.**

[App Store](https://apps.apple.com/app/clavier-tuner/id6832129305) (iPhone and iPad) · [Google Play](https://play.google.com/store/apps/details?id=at.clavierhaus.claviertuner) (Android)

Clavier Tuner measures the piano in front of you and tunes it from that
measurement. It listens through the phone's microphone with every effect
switched off, reads each string by phase against a target built from this
piano's own inharmonicity, and keeps everything on the phone — no account, no
server, nothing uploaded. As accurate as the devices you know, and open for
anyone to check how.

Made by [clavierhaus.at](https://clavierhaus.at), a recording studio in Vienna whose main instrument is an
1887 Steinway D, by someone who wanted to see what his instruments actually do.

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="100%" alt="Tuning E4: a band for every partial, the keys tuned in green at the foot">
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="49%" alt="The tuning screen: A4, the octave types and the strobe along the top, the three steps, the keyboard">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="49%" alt="The strobe's three choices: one strobe, the lowest partials, all partials">
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="49%" alt="The home screen">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="49%" alt="Settings: one list per tab">
</p>

## Quickstart

Clavier Tuner is an open-source tuning app for piano tuners. A short sampling of eight notes measures your
piano's own strings, and from that measurement the app computes a stretched tuning for exactly this instrument.
No account, no tracking: nothing is recorded or sent.

**Getting started:** tap New Tuning. Mute A4 to one string, choose its pitch, tune the string until the strobe
stands still, then Done. Then sample the eight keys marked red on the keyboard, C1, C2, C3, A3, C4, C5, C6 and G6,
in any order, each as a single string with the others of the key muted. Let each string ring until it says measured,
then tap Accept; the key turns green. Done when all eight are green. Before your first tuning, look at the octave
types under Settings › Stretch.

**Tuning:** one string per key, the others muted, in any order: strike a key and the screen goes to it and shows
its target. Every target is computed from the sampling, not from the keys already tuned, so the order changes none
of them; Settings › Tuning › Temperament first walks the temperament octave first if you prefer it. When the strobe
stands still within your tolerance the note is kept and its key turns green; there is nothing to tap. Unisons are
tuned by ear. For each new piano, start a New Tuning; Continue is only for the piano you sampled. Settings › Help has
the quick start.

## What it does

- **Sets A4 on the string you choose.** The first page sets the pitch: tap
  − or + (hold to run on), or slide a finger along the strip under them.
  Strike the one string of A4 left unmuted and tune it until the strobe
  stands still, then Done. The same page sets the temperament: where it
  starts (C3 to A3, A3 by default) and where it ends (A4 to C5, A4 by
  default).
- **Measures first.** The same eight keys on every piano, C1, C2, C3, A3,
  C4, C5, C6 and G6, in any order, each a single string with the mutes in;
  more keys may be added.
  From those strings the app measures the inharmonicity of the piano and
  computes where every note belongs before you tune the first one. The
  stretch comes from this instrument, not from a table. Each key says
  "measuring …" until more sound no longer changes the measurement, then
  "measured"; the key kept stands green on the keyboard. Above G6 a string's
  inharmonicity does not repeat from strike to strike, so the sampling stops
  there; the tuning does not.
- **The bass's octave type is yours.** A tuning starts on the six-point
  stretch with 6:3 in the bass, and the sampling does not change it. On
  grands over 200 cm long, experience favours 10:5 in the bass: switch on
  *Bass on 10:5* under Octaves, or under Settings › Stretch for new tunings.
  The switch is off until you turn it on, and every octave type stays yours
  to choose. (Up to 1.1.2 the app took a type suggested by the sampling.
  Measured on ten pianos, that suggestion named 10:5 on every one, small
  uprights included, and it was taken out.)
- **Follows the key.** Strike a note and the screen is on it — the key is
  identified by fitting a string to what the microphone hears, not guessed
  from the loudest peak. Tap the note's name to choose a key by hand.
- **Tunes by the strobe.** For every note the app picks the partial a tuner
  would listen to in that register, synthesises its target, and shows the
  string against it as a strobe, to a tenth of a cent, about 47 readings a
  second. Strobe, along the top, offers three ways of showing it: *One strobe* (the
  default), one band moved by the string's clean partials together; *Limit
  to*, the lowest few partials, a band each; *All partials*. With bands for
  several partials a clean string is one pattern that comes to a standstill,
  and a false partial is the one out of step. Under the strobe the string's
  partials: a tap takes one out of the reading for that note, another brings
  it back. From C6 up the strobe moves at the pin's pace: it slows as the
  strings get shorter, by an amount taken from the piano's own inharmonicity,
  so a turn of the pin looks alike on every key.
- **Shows the tuning at a glance.** Along the top, A4, the octave types and
  the strobe, each opened with a tap. Under the note, what it is tuned to:
  the octave type and the key, and how wide; once that key is measured, how
  far it stands from the tuning curve.
- **Knows when the note is in.** When the strobe stands still inside the
  tolerance you set, the app keeps the note, and its key turns green on the
  keyboard at the foot of the screen.
- **Keeps the session.** One sealed file on the phone, under a key that never
  leaves it. Continue tomorrow where you stopped.
- **Carries your choices as settings.** A new phone starts on the six-point
  stretch: octave types and widths at the lowest key, A2, next to the
  temperament, F5, A6 and C8, every octave between moving key by key from one
  place to the next, so the tuning curve has no break anywhere. The
  three-point stretch is one tap away, and every type and width stays yours.
  Each register offers the types its strings sound — bass 4:2, 6:3, 10:5;
  middle 2:1, 4:2; treble 2:1, 4:2, the double octave 4:1 and the twelfth
  3:1. Also the tolerance. The range is the 88 keys, A0 to C8. The
  measurement decides the rest.
- **Explains itself in one place.** Settings › Help: a quick start through a
  tuning, in English and German.
- **Out of the way when you want it.** The phone's Back and Home buttons show
  everywhere but on the tuning screen, which has the whole screen; Settings ›
  App › Display switches them off for a full screen everywhere.

**Out of scope by design:** pitch raises — a piano far from pitch needs one
first. Unisons are tuned by ear.

## What's new

Since 0.9.0, in the next release:

- **Setting A4 shows one band**, A4's first partial against the pitch chosen.
- **The sampling reaches both ends.** Done waits for C1 (or another key of
  the lowest octave) and one key from G#5 to G6. They matter more than the
  count: without them the curve guessed the bass from the middle and on one
  piano missed by hundreds of cents, and eight keys with them did better
  than fifteen without.
- **The temperament's start and end** are set on the A4 page: the start from
  C3 to A3, the end from A4 to C5.

In 0.9.0:

- **The bass's octave type, suggested by your sampling** (taken out after
  1.1.2, above).
- **The six-point stretch is where a new phone starts.**
- **The strobe moves at the pin's pace in the treble** (above).
- **The false-beat check has moved to Clavier Tuner Pro.**

Every change of every version, dated: [`CHANGELOG.md`](CHANGELOG.md).

## How it measures

The chain every proven tuning device uses, written down and testable:

1. **The key** is identified by fitting a string — fundamental and
   inharmonicity — to the peaks the microphone hears (`tuning/KeyIdentifier`).
2. **The partial** is chosen by register (`measure/PartialMap`).
3. **The target** is synthesised from the reference and the instrument's
   measured inharmonicity (`tuning/InharmonicityCurve`, `tuning/TuningSession`):
   octaves chained outward from the temperament, each blended by key from the
   middle's octave type to the outer one, each partial where this piano's
   strings put it; the inharmonicity is one smooth line through the strings
   measured.
4. **The reading** is the phase of that partial against the target
   (`measure/PhaseReader`), shown only while the partial stands over the noise
   beside it. The clean partials are read together, a partial that beats on
   its own is named and left out (`measure/CleanReading`, `measure/BeatMeasure`).
5. **The string** is measured from the strike — every partial, and the fitted
   inharmonicity — and kept (`measure/StringMeasure`).

Raw 48 kHz PCM, the microphone unprocessed; no third-party DSP; the same code
on every platform. The engine is judged against recordings: the core tests
run on synthetic strings, the recording tests on recordings of real pianos. The
engine (`shared/`) and the screens (`ui/`) are one Kotlin Multiplatform
library, the same code on Android and on the iPhone. The app is released
for Android, the iPhone and the iPad.

## Install

- **App Store**: [Clavier Tuner](https://apps.apple.com/app/clavier-tuner/id6832129305), for the iPhone and the iPad.
- **Google Play**: [Clavier Tuner](https://play.google.com/store/apps/details?id=at.clavierhaus.claviertuner).
- **F-Droid**: *Clavier Tuner* (`at.clavierhaus.claviertuner`). A new
  version reaches F-Droid some days after its GitHub release, once F-Droid
  has rebuilt it.

The build is reproducible: F-Droid rebuilds every release from the tagged
commit in its own environment and publishes it only when the bytes match.

Android 8.0 (API 26) or later; iOS and iPadOS 16 or later. The app needs the microphone and nothing else.

## Contributing

- **Issues** with a recording attached are worth ten without. The engine
  hears nothing but the microphone, and the app records nothing — so a
  recording made beside it (a recorder app, 48 kHz, uncompressed, every
  effect off) is the only way anyone else can hear what it heard.
- **Languages.** Every word the app shows lives in `i18n/strings.tsv`, one
  column per language; `scripts/i18n.py --check` refuses holes.
- **Words.** The app speaks the technician's words; `docs/GLOSSARY.md`
  decides each one once, with its source.
- **Measurement.** A change to what is measured or how is a change to the
  documents it is judged by, in the same commit, with the recording that
  called for it.

## Licence

Apache License 2.0 — see `LICENSE`. The typeface is DejaVu Serif (Bitstream
Vera licence); the settings icon is from Material Design icons (Apache 2.0).
