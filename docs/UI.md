# The screens: how the UI is built

For whoever opens `ui/` or `androidApp/` for the first time. The engine is
described in the Pro repository's `docs/ENGINE.md` and in the source under
`shared/`; this file is about everything above the engine: what a screen is
allowed to be, which layer decides what, and how a change is checked without
a piano.

## The laws of the screen

Four rules bind every screen. They are checked, not remembered.

1. **Relative, never absolute.** A control sits at a fraction of its pane. No
   screen is drawn for one device and scaled.
2. **Nothing scrolls.** A page that has more than fits splits into a second
   page with a name of its own. *Except Help* (Peter, 12 Oct 2026: "For all
   stuff under Help, that rule does not apply" — its documents will be longer
   than a page): the Help tab's text wraps and scrolls, drawn by `HelpSteps`
   in `ui/HelpParts.kt`, the one file `LawWallsTest` exempts by name.
   *And the settings' tabs* (Peter, 23 Nov 2026: "foss and pro get the same look of settings as plus. Strike the law
   about scrolling for the settings tabs"): each tab is one list of cards that scrolls, drawn by `SettingsGear` in
   `ui/SettingsGear.kt`, exempt by name beside HelpParts; LayoutCheckTest counts a text scrolled out of the window as
   scrolled, not cut. Every other screen still does not scroll.
3. **No text is ever cut.** No clipping, no ellipsis. A page's content is
   budgeted for the smallest supported pane at the smallest legible size;
   type that steps down is a safety net that must never fire on a supported
   pane.
4. **The screen shows what the string is doing now.** Every number on it is
   read from the strike that is sounding (CLAUDE.md, Rule 3). Nothing is
   remembered from an earlier strike, nothing is computed a second time beside
   the engine's own reading, and nothing freezes.

Rules 2 and 3 are enforced by `LawWallsTest` (`ui/src/androidHostTest` since 30 Nov 2026, `shared/`'s until then, so
that a change to a screen runs it without the engine's tests),
which reads the source of `ui/` and `androidApp/` and counts scroll modifiers,
ellipses and one-line caps. Each file's count is held in the test; it may only
go down, and lowering it is part of the commit that mends the file. The test
runs on the JVM and needs no device. Landscape only: the app does not try to
be both orientations.

## Where the screens live (4 Oct 2026)

One tuner, two editions: the screens — `TunerHub`, `BasicHub`,
`TunerSettingsScreen`, `RecordStrikesScreen`, `SessionRecorder`,
`PrefsStore` — live in the `ui` library (package
`at.clavierhaus.claviertuner.app`), and both apps' `MainActivity` mount them.
Nothing is copied by hand any more. Pro adds the book beside them: its own
tabs and pages go into the settings screen through `extraPianoPages` and
`extraTabs`, its own door — *Pianos* — into the hub through `TunerHub(extra)`,
after *New Tuning*; its own screens hang off that door. The hub's words are
written once, in `TunerHub`; an app only says what happens behind each door.
A tuning feature is built here, once.

## The strobe's row: fixed seats, a fade, a number (30 Oct 2026)

On the tuning screen the bands stand in seats fixed for the note: the
partials offered under the strobe (the chips' row) less the ones the tuner
took out, the lowest *Number of strobes* (until 31 Oct 2026 *Number of bands*) of them with the band being tuned
always among them, or all (`BasicHub.strobeSeats`). Until now the row was
chosen from what sounded (`autoFour`) and grew band by band as the partials
were read. A seat whose partial is not read stands as an empty frame. A
band comes up over 0.3 s from the frame in which it is first read
(`picture/BandFade`); with *Strobes appear together* (until 31 Oct *Bands appear together*) the row waits for every
band, at most 0.8 s after the first, and comes up as one. With *Octave
partial* the seats are what the engine reads, as before.

## The app between the phone and the screens (30 Oct 2026)

What the free app's `MainActivity` did between the phone and the screens —
which screen is in front, the microphone on the tuning screen only, the
tuning saved on pause and restored when the phone makes the app again, the
system bars, the words — moved into the `ui` library as `TunerApp` and
`TunerAppScreen`. They are plain Kotlin and Compose with no Android type in
them. What only the phone has is asked of it through `Phone` (the app's
version, the phone's language, whether the microphone is allowed, the
system bars) and the Back gesture is handed in; `MainActivity` makes the
parts, implements `Phone`, and forwards `onResume`, `onPause` and the
microphone's permission. Nothing the tuner sees or does changed.
`TunerAppTest` checks the moved logic. Pro's `MainActivity` still carries
its own until it is moved the same way.

The recorder is Pro's (blueprint §18.5, 4 Oct 2026): the red button on the
tuning screen, the play button, the *Recordings* door and the
`RecordStrikesScreen` behind it — the reference recording belongs to the
piano's record, which only Pro keeps. The screen and `SessionRecorder` stay
in this library (built once) and the free app does not mount them:
`recorder = null`, `onPickRecording = null`, no `onRecordings`. The probe
(App · Probe) is not playback: it feeds the engine a recording where the
microphone's buffers arrive (`PROBE.md`) and stays in both editions.

## Piano Sampling (4 Oct 2026)

The start of a tuning — the hub's A4 and the sampling — is one page,
`SamplingPage` (Peter's word): left, *Piano Sampling* / *Retrieve the
piano's inharmonicity* and the orders in a box; right, A4 (live, then set,
green), the temperament octave's low note (C3…A3, a setting no longer
pinned), the key caught from the last strike with Accept, the count with
Done; along the bottom `SamplingKeyboard`, the whole range. A tap on a
sampled key offers Strike again or Remove (`TuningController.forgetSample`);
on A4, setting it again starts the sampling over. No spectrum, no partials.

## The corners of every screen (4 Oct 2026)

Blueprint §18–§19, Peter's word. `ui/Corners.kt` draws them, every screen
the same, at the same inset from the pane's edge, in the screen's root box
before any padding of its own:

- **Top left: the gear, alone.** It opens the settings from anywhere. On
  the settings screen it stands orange and a tap on it closes them again,
  back to the screen they were opened from — the gear is the second hub.
- **Top right: the name and the home button.** *clavier tuner*, lower-case,
  the *vie* in orange, the edition's mark in script after it where there is
  one (`Edition.mark`, set once by the app); then a house, drawn in strokes,
  which leads to the hub from everywhere. On the hub it stands dim.
- **No back arrow anywhere.** The Android back gesture still returns to
  where a screen was opened from; it is not an arrow on the screen.

A screen's own header keeps to the band between the corners
(`CORNER_LEFT_WIDTH` … `CORNER_RIGHT_WIDTH`, `CORNER_BAND` high): the tuning
screen's state word and Pro's two buttons, the record screen's title, the settings' title. The hub's name and
gear of before, `ClavierhausTitle`, `SettingsGear` and `BackArrow`, are
gone with the arrows.

## Four layers, one direction

```
shared/   engine        measurement: readers, identifier, session, curve
shared/   picture       what a screen shows, as plain data, computed once
ui/       parts         Compose: draws a picture, holds no logic
androidApp/ screens     wiring: navigation, permissions, the microphone
```

Data flows downward only. A *picture* is a small immutable class in
`shared/.../picture/` built from the engine's own state flows: it says, for
one screen, exactly what is to be drawn — which partial anchors the bells,
where each bell stands relative to that anchor, which partials are counted,
whether the reading is near or on — and nothing about how. It is pure Kotlin
and is tested on the JVM with synthetic strikes, so a display rule is proved
before any Compose code exists. The Compose part receives the picture and a
pane and draws; it never reads the controller directly. The screen in
`androidApp/` connects the two and nothing else.

The reason is the law above: if two places can put a number on the screen,
one of them is wrong. A picture is the one place.

### `TuningPicture` (`shared/.../picture/`, the first picture; drawn by `TuningPictureView` since 3 Oct)

```kotlin
class TuningPicture(
    val note: String,            // "F3"
    val listened: Int,           // the partial being tuned
    val anchor: Int,             // the partial the bells stand on: steady, counted, named on screen
    val bells: List<Bell>,       // every partial over the noise, up to Partials.MAX
    val pointerCents: Double?,   // the listened partial against its target; null while nothing sounds
    val state: State,            // SILENT, SOUNDING, NEAR, ON
    val falseMarked: Set<Int>,   // measured false on this strike: red-violet, filled
    val dropped: Set<Int>,       // taken out by the tuner: red-violet, outlined, dimmed
) {
    class Bell(val k: Int, val offsetCents: Double, val errorCents: Double, val level: Double, val counted: Boolean)
    enum class State { SILENT, SOUNDING, NEAR, ON }
}
```

Built by `TuningPicture.Builder` from a `Frame` — the engine's readings of one
moment, as plain values, so the picture and its tests need no controller. The
app maps `TuningController`'s flows to a frame at every reading. Its rules,
each with a test in `TuningPictureTest`, and each test shown to fail when its
rule is taken out:

- the anchor is the listened partial while it is counted; when it is marked
  false or dropped, the anchor moves to the strongest counted partial and
  stays there until that one is lost (hysteresis: a move needs the new anchor
  to be the strongest for `ANCHOR_HOLD_S`, so the line never flaps);
- a bell's offset is its reading against the anchor's reading, not against a
  target — on a clean string every bell stands at zero wherever the pitch is;
- `NEAR` is the pointer inside the match window; `ON` is `NEAR` held for
  `HOLD_S` (0.5 s) by every counted bell; a dropped partial cannot veto `ON`;
- the picture dies with its sound: when the engine's reading expires, the
  picture is `SILENT` and the bells are gone. Nothing is held.
- **a bell has a width** (3 Oct): how well its partial is read — the robust
  spread (median absolute deviation × 1.4826) of its last half second of
  shown readings, kept by the controller per shown partial (`ReadingSpread`),
  cleared at a strike, dropped with the partial. A loud partial is a needle
  (0.01–0.3 c on a clean F3), a partial at the room's floor a wide, low
  bell (0.5–1.4 c of spread, ±2–3 c of wander). A bell more than
  `WIDE_FACTOR` (3×) wider than the narrowest counted one, and over
  `WIDE_CENTS` (0.5 c), is *wide*: it does not anchor the line and does not
  veto "on" — a needle outranks a wide bell. The picture says only the width;
  it does not say why a bell is wide (the floor, a false string and three
  strings struck together all widen it, and width and depth over the floor
  do not tell them apart).
- **the anchor is a trusted reading** (3 Oct, evening): a partial standing
  less than `ANCHOR_DEPTH_DB` (25 dB, the depth `CleanReading` trusts a
  reading at) over the noise beside it does not anchor the line, however
  narrow its last half second — at the floor a reading wanders slowly as
  well as fast, and a narrow bell can stand a cent from where it was. On
  F3-C-s1 the anchor leaves partial 4 for partial 1 at 4.5 s, when partial 4
  falls under 25 dB; the needles then stand within the string's own drift of
  the line (partial 5 against partial 1 moves 0.4–0.6 c over the strike,
  measured independently of the engine — the string, not the picture).

**The one control on the picture** is the note name (3 Oct 2026). The screen
follows the key struck by default (`TunerSettings.autoNote`). A tap on the
name opens `NotePicker` — the session's range as a keyboard, one row per
octave, nothing scrolls — and the key chosen there holds: the setting goes
off and a thin line under the name says the key is the tuner's. A tap on the
name then gives the choice back to the strike. The arrows that stepped the
note a semitone at a time are gone with the stepper: they were clutter beside
a screen that already knows which key was struck.

Later pictures follow the same shape: `ProgressPicture`, `SettingsPage`.

## The three primitives of `ui/`

Everything in `ui/` is built from three things, so the laws hold by
construction rather than by review.

- **`Pane`** — a box whose children are placed by fractions of its width and
  height. It is the only way to position anything; `dp` offsets do not appear
  in a screen. There are three pane classes — narrow phone (20:9), wide phone
  (16:9), tablet (16:10) — chosen by the aspect ratio of the window; each is
  relative inside, and a screen gives one arrangement per class it supports.
  Only the 20:9 class is drawn in the first round; the others are
  arrangements, not redrawings.
- **`FitText`** — text that is measured before it is drawn and steps its size
  down in whole steps until it fits its box. It never clips and never
  ellipsises; `maxLines` is not a parameter. A debug build logs when it had
  to step down on a supported pane, because that is a budget error, not a
  layout feature.
- **`Page`** — a settings page with a row budget: it takes at most the rows
  that fit the smallest pane at minimum size, and a tab with more rows is a
  tab with more pages, each with a label. The page row appears only where a
  tab has more than one page; a tap or a swipe turns the page.

`OnePicture` (the scale-down of a reference design) is retired with these;
`Pane` replaces it.

## Settings: tabs, pages, two columns (4 Oct 2026)

`SettingsScreen` (`ui/SettingsParts.kt`) writes the tabs as a line of serif
words, the open one orange, as the hub writes its doors — no pills; a
hairline; under a tab with more than one page, its pages as a line of small
words, the open one orange and underlined (Peter's choice of 4 Oct, option A
of Pro's `wireframes/2026-10-04`; the pill strips and their ◀ ▶ went with
it). A tap or a swipe turns the page. A `SettingsPage` is two columns of rows and one line
at the foot; a row (`StepperRow`, `ChoiceRow`, `SwitchRow`, `ReadOnlyRow`,
`ActionRow`) is a name and a control, 40 dp, nothing under the name — the
page's note says the rest, as on the camera's LCD. Nothing scrolls: the
budget is five rows and a header per column on the reference pane (260 dp
under a sub-tab row), and a context that needs more is two named pages.
The open tab and the open page are the orange ones. foss's tabs: Tuning
(Temperament · Reading), Stretch (Bass · Middle · Treble · Breaks — one
bass, wound and plain alike, since 4 Oct 2026, its width sliding from an
octave above the plain-wire floor down to the lowest key), Piano
(Range), App (Language · Probe · About); Pro adds its own from the same
parts. A4 is not a setting.

## Settings: the (i) behind the entry (14 Oct 2026)

This supersedes the line at the foot of each page described above. Peter: the
small print at the bottom of the settings did not say which entry it belonged
to. An explanation now stands behind its entry as a round (i): right after a
row's name, or after a section's header when it speaks for the whole section.
A tap opens a window with the entry's name and the text. A tap anywhere outside
the window closes it, and so does Back. The ring is orange while its window is
open. `SettingsPage` no longer has a note. Every row except `ActionRow` and
`SettingsSection` take `info`, and `InfoButton` draws the ring and the window.
No explanation stands on a settings page. A page note that spoke of two rows
was split between them (Range: lowest key, lowest unwound string). Help
pages have no foot line either. Quick start's pitch-raise line became the last
line of its A4 section.

## Settings: the range is fixed (19 Oct 2026)

Peter: the free app's range is A0–C8 and cannot be changed. The settings
model holds the lowest key at A0 whatever is stored or asked
(`SettingsModel(lowestKeyFixed = TunerSettings.MIDI_A0)`, passed by this app's
`MainActivity`), and Piano › Range shows it as a plain row with its (i). An
edition that lets the tuner set the lowest key puts its own row there through
`TunerSettingsScreen(lowestKeyRow = …)` and builds its model without the fixed
key. The lowest unwound string stays a setting in both. From 4 to 19 Oct the
lowest key was a stepper here too.

## The system bars show outside the tuning screen (19 Oct 2026)

Since the first commit the status bar and the navigation bar were hidden on
every screen (`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`): Back, Home and the app
switcher came only for a moment after a swipe from the edge, and two testers
in the forum found no way to close the app. Peter chose to hide them only on
the tuning screen. `MainActivity` sets them with each screen, and on the
screens where they show the picture stands inside them
(`OnePicture(Modifier.windowInsetsPadding(WindowInsets.systemBars))`) on the
screens' black. Back on the start screen closes the app; there is no exit
button.

## Help: an index on the left, the topic on the right (14 Oct 2026)

Peter: "The left half will become an index for various help topics." Help is one
page. Its left half is the index, one line per topic, with the open topic orange
and bold. Its right half is the open topic's full text in one column. A new topic
opens at its top. A− A+ step the text of both halves. Quick start is the first
topic, and its four sections now stand in one column on the right. A topic is a
`HelpTopic(title, sections)`, and an edition adds its own through
`TunerSettingsScreen(extraHelpTopics = …)`. Both halves wrap and scroll, under
Help's exemption.

## Settings: three scopes

| scope | lives in | examples |
|---|---|---|
| **App** — the tuner and the device | `TunerSettings`, this device | language, display, match window, reading memory, probe, licences |
| **Piano** — the instrument's facts | the piano's record (Pro) | range, lowest key, first plain wire, breaks, the stretch settled for it |
| **This tuning** — today's choices | the session | A4 for this visit, pitch raise, temperament octave, a deviation from the piano's stretch |

A value belongs to one scope and is shown in one place. The workflow holds
the *moments* (A4 at the start of a session, the piano at the hub); settings
hold the *values*; the tuning screen reaches the stretch page in one tap.

## Colours

| meaning | colour | where |
|---|---|---|
| target, static | `Brand.TARGET_BLUE` | target bell outline, target figures |
| sounding, not on | `Brand.ORANGE` | live bells, pointer, state word |
| on | `Brand.GO_GREEN` | the wash, the gate, the state word |
| measured false on this strike | `Brand.FALSE_VIOLET` `#C040F0` | that partial's bell, its button, the status line — nowhere else |

Violet filled: false but counted. Violet outlined: dropped by the tuner. A
dashed outline or a struck number carries the cue without colour.

## Checking a change without a piano

- `./gradlew :shared:testAndroidHostTest` — the engine and the pictures. Green
  before any push.
- `./gradlew :ui:testAndroidHostTest` — the screens, the law walls and the word
  test (since 30 Nov and 21 Dec 2026; that task runs again when a screen changes).
- The probe (`docs/PROBE.md`): any 48 kHz recording played where the
  microphone's buffers arrive, so a screen is judged on the same strike by
  everyone. The recordings in the Pro repository are the reference strikes.
- `ui/` and `androidApp/` compile only with the Android SDK. A change there is
  unverified until it builds on a machine that has one, and its commit says so.

## Where things go

- A new reading or measurement: the engine (`shared/`), with its test.
- A new rule about what a screen shows: the picture (`shared/.../picture/`),
  with its test, before any drawing.
- A new way of drawing: `ui/`, built from `Pane`, `FitText`, `Page`.
- Navigation, permissions, files, the microphone: `androidApp/`.
- Words the user reads: `i18n/strings.tsv`, then `scripts/i18n.py`.

## Elements, and the layout check (24 Oct 2026)

Peter, 15:10: "Wir müssen in Elementen denken, die auf einem Bildschirm
platziert werden." Two rules of type, held by `ui/Elements.kt`:

- **A button's word never breaks.** `WordButton` (Chip, Accept and Done are
  built on it) keeps its label on one line; given less width, it narrows its
  padding from 18 to 6 dp, then steps its type down to 12 sp.
- **One element, one size of type.** `TextBlock` sets lines that belong
  together in one size, wrapping between words; when they do not fit their
  box, the whole block steps down, to 10 sp at the least. The sampling
  page's orders stood in four sizes on one card, each line shrunk alone, and
  the last one was off the card.

What the Motorola edge 50 neo showed (Gregor, Clavio, 24 Oct 2026) — "ge /
me" beside the caught key, "Übernehmen" as "Ü / h" on a small phone — came
from fixed widths (the sampling page's left side at 380 dp, its labels at 92
and 120 dp, the slider at 300 dp, a stepper's value at 88 dp) and from the
Material theme's 24 sp line height, which stood taller than small type and
made `FitText` step down for a height that was never short. The widths are
shares now (law 1), the keyboard's height too (28 % of the page), and text
in the elements has a line 1.25 times its size.

**`LayoutCheckTest`** (`ui/src/androidHostTest`, `:ui:testAndroidHostTest`; `ui/src/test` and `:ui:testDebugUnitTest` until 31 Oct 2026) draws the
screens with Robolectric on the JVM — the A4 page, the sampling page in each
state, the tuning screen, every settings page but Help's, the info line's
window — fed by recorded strikes through the engine, on these panes: 890 × 406
dp (the edge 50 neo at density 3.0), 971 × 443 (at 2.75), 842 × 406 (its
navigation bar at the side), 780 × 360 (a small 20:9 phone, or any phone at a
large display size; replaced on 26 Oct 2026, see below), in English and German, and 890 × 406 at text × 1.3. It
reads every text back from its own layout and fails when one is cut, breaks
inside a word, stands on another, is under 10 sp, or when an element holds
two sizes. The pictures go to `ui/build/layout-check/`. It failed with 72
faults on the edge in German before the change and passes after. It needs
the recordings (`CLAVIER_DATA`) and says so when it has none.

Two things the check made visible and this change decided: the sampling
page's subtitle left (at the largest text the orders no longer fitted under
it), and its picture is not drawn when it would be under 90 dp tall, which is
the case on the edge 50 neo and smaller phones while sampling. The A4 page
always has its picture.

*Superseded the same day:* the sampling page has no picture at all (Peter,
24 Oct 2026, 15:50: "beim Vermessen können wir eigentlich grundsätzlich auf
das Stroboskop und Glocken verzichten"). The A4 page keeps its strobe.

## The bells removed (24 Oct 2026)

Peter, 15:50: "Die Glocken entfernen." The bells' panel had stood empty since
23 Oct; now their drawing is gone from the library: `Bells` in
`TuningPictureView`, the "bells on partial …" note beside the partial line
(Gregor had asked what "Vertikalachse: Teilton 1" was to tell him), and the
unused `TuningGraph` and `ToneGraph` with their bell paths. `TuningPicture`
still carries its partials as `bells`: that is the engine's reading of each
partial, which the strobe's bands draw, and only the name is old. The
picture view's `bells` flag is `twoPanels` now, which is what it decided.

## The hub's notes, and an offset over the targets (24 Oct 2026, night)

Peter: the script beneath the hub's entries "was a nice touch in GNU
backgammon, for a professional piece of software it's not right". An entry
stands as it was — the verb orange, the rest white — and its note follows on
the same line after a dot, in DejaVu Serif at half the entry's size
(`HomeHub.kt`, `NOTE_SHARE`). The Allura script stays for the edition mark only.

The engine carries an offset in cents per key that an edition may lay over
the targets (`TuningSession.targetOffsetCents`, `TuningController.setTargetOffsets`,
saved as `offset` lines in the session file). Every target the screen reads
moves by it; the stretch and the check against a partner do not. The free
edition never sets one.

## 26 October 2026: the smallest phone is the Pixel 4

Peter: 780 × 360 dp is "not a phone, it's a toy. We shouldn't bend backwards for
phones like this. A Google Pixel 4 from 2019 has 1080 × 2280 and we will not go
below that." `LayoutCheckTest`'s smallest pane is now the Pixel 4 in landscape at
its density 2.75: 829 × 392 dp, English and German, in place of 780 × 360. What
called for it: the About page, with the microphone row added under Version, was
cut by one row on 780 × 360 and on nothing else.

The same day the "partial N" line beside the note left the tuning screen (Peter,
after Gregor in the forum: irritating, no added value), and with it the tap
on it that opened the stretch's page; the info line at the top still opens the
tuning's settings. The About page says which microphone the app hears through:
unprocessed; unprocessed but not guaranteed by the phone (the phone does not
declare the source, Android CDD 5.11); processed by the phone, when the source
fell back to the ordinary microphone; or that it opens with the tuning screen.


## The strobe: all partials, or the octave partial (28 Oct 2026)

Settings › Strobe › Bands chooses what the tuning screen's strobe shows. *All partials*, the
default and always offered (Peter, 28 Oct 2026: "the option to show all partials should always be
there"), is the picture as before: every partial the strike carries, each in its own band, one tap
taking one out. *Octave partial* shows one band, the same in every register (Gregor: a number of
bands that changes from register to register irritates): the partial on which the note meets its
octave by the octave type it is read on (`TunerSettings.octaveTypeFor`: the middle's up to half way to
the end of the range, the outer type's beyond, since 29 Oct 2026), which is the partial the target is read on
(`TuningSession.partner`): 4:2 gives the upper note's partial 2 and the lower note's 4, 6:3 gives
3 and 6, 2:1, 4:1 and 3:1 the upper note's 1. A4 and the temperament octave have no octave type
and show partial 2, as in 4:2 (Peter: "the most neutral one"), read at the place the same target
puts it. The note is read and kept on that band alone: the clean partials are not averaged into
it and no other partial stands in for it -- what is shown decides. A tap still adds a band.


## The other strobes stand where the note as played puts them (31 October 2026)

Every strobe but the one being tuned is drawn against the tuned strobe's target times the ratio between its partial
and the tuned partial as the two have been read together since the key was played (`measure/BandPlaces`). Not drawn
until that ratio has been read: no strobe stands on a model's place. *Strobe smoothing* (Settings › Tuning ›
Reading, `TunerSettings.bandAveragingS`) is how far back the ratio is averaged — 0.15, 0.3, 0.6, 1.2 s or the whole
strike, the default. Until that day the others were drawn against the model's place for 1.5 s and against the
string's measured series after (Pro findings §34). The readers still listen where the series says once it is
measured; that moves where a partial is listened for, never where its strobe is drawn.
`BandsFromStrikeRecordingsTest` plays single strings of the 225 through the controller: at 0.15 s every strobe stays
within 0.5 c (median) of the tuned one over the first 1.5 s; before the change, placed by the model, up to 5.6 c.

## 31 October 2026: what the strobe shows, beside the strobe

Peter: "Octave partial still shows all strobes. We need three options: All
partials - Limit to 4 (changeable to more or less by + and -) and one strobe
only with an average display ... right into the tuning window left to the
strobes. Three menu items in three lines and only one can be active."

The left panel of the tuning screen holds `StrobeChoice`: *All partials*,
*Limit to* N (4 by default, 1 to `MAX_STROBE_COUNT`), *One strobe, averaged*.
The settings carry one `StrobeMode` and the limit; a phone that kept the two
settings of before reads them as what they meant (one band, a number, all).
*Number of strobes* and *Octave partial* left Settings › Tuning › Strobe.

The fault: `TuningController.publish` set the shown partials only when the
note changed, so a switch to one band left the note on screen with every
strobe until the next note. A change of mode now takes the note on screen at
once (`TuningControllerTest.theStrobesModeChangedMidNoteIsTakenAtOnce`, which
fails without it). One band's motion is the clean partials read together,
whatever *Average the clean partials* says; from 28 Oct until today it was the
octave partial's own reader alone.

An edition's own left panel stands at the end of the
third line, where the panel has width to spare; on the Pixel 4 it has no
height below the three lines.

## About: licences and thanks (30 Nov 2026)

About has a second page, *Licences and thanks* (`ui/Credits.kt`, `CreditsSection`): one row per work of others the app
ships, its name a door (`DoorRow`, orange) and its licence's name beside it; a tap opens it in place below its row, with
whose work it is, our thanks in the app's language, and the licence in full as its authors published it, and a second tap
closes it. *Corrected the same morning*: the first build opened a window that scrolled of its own, which no law allows
(the X1's LawWallsTest, `ui/Credits.kt: 1 (allowed 0)`); opened in place, the licence stands in the settings tab's own
list, the one that scrolls since 23 Nov 2026, and Credits.kt scrolls nothing. The free app's own
works are `fossCredits()`; each platform adds what its build carries (`platformCredits`: Jetpack on Android; on the
iPhone Skiko, Skia and the libraries Skia brings, and no other platform named there); an edition passes its own after them
(`TunerSettingsScreen(extraCredits = ...)`). The texts are files in `ui/licenses/`, read from their sources that day
(`SOURCES.md`), and `scripts/licences.py` writes them into `LicenceTexts` character for character (`--check` says when the
Kotlin and the files differ). A work brought into the app is named here, with its licence and a thank-you, in the commit
that brings it.
