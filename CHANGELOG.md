# Changelog — Clavier Tuner (foss)

What changed for the tuner and for the engine, newest first. Dates are the
day the change was made at the instrument or on the recordings; commits
carry the detail. Kept from 27 September 2026 on; the earlier entries were
reconstructed from the commit history that day.

## Unreleased

## 1.1.4 -- 2027-01-02

Staged in the session as 1.1.4 (code 30) on 2 Jan 2027, on Peter's word of that morning (09:47, asked whether to build
the switch below, first here as 1.1.4: "Ja"). For the tuner: a switch, Bass on 10:5 (grands over 200 cm), where the
octave types are set, off until he turns it on. The iPhone's version and what its testers read say 1.1.4 with Android.
Notes for Play and F-Droid in English, German and French (changelogs/30.txt). Which version the App Store holds was not
read that day: its What's New is written against 1.1.3 and says how the bass behaves, which is true from any earlier
version. Released from the X1 with `./scripts/release-fdroid.sh --version 1.1.4`.

### 2027-01-02
- **No testers on TestFlight any more; the upload to Apple stays** (Peter, 10:38: "Wieso haben wur überhaupt noch
  Testflight für foss? Die app it regulär im App store zu erwerben."; 10:41: "Ich she keinen Grund mehr dafür, etwas
  kostenlos anzubieten, wenn wir im App Store die App verkaufen. Gut, dann ist der Upload noch verfügbar, aber es gibt
  außer mir keine Tester mehr."). A push to `main` that changes code still builds the iPhone app and uploads it once
  Android is green: the App Store's version takes its build from there (`appstore.py`). Nothing follows the upload. Gone:
  `build.yml`'s jobs `testflight-testers` and `testflight-notes` with the input `notes_for_build`,
  `testflight-catchup.yml`, `scripts/release-ios.sh`, and the testers' notes (`fastlane/metadata/ios/testflight/`). The
  check of one version on both phones compares Android's `versionName` with the iPhone's `MARKETING_VERSION`, and
  `release-fdroid.sh` no longer sets a note's first line. The input `test_ended` went with them: its build told the
  public testers on 17 Dec that the test was over, reaches nobody now, and must never be attached to an App Store
  version; the app's own code for it is untouched and the flag is passed empty, as every push has passed it.
  `scripts/testflight.py` stays, `appstore.py` importing it and an edition's own release scripts calling it, and
  `testflight_ready.py` beside it. The last run of the old step (53277972697) ended green: build 1282 of 1.1.4 went to
  the team's own testers with its notes; build 1281 lies at Apple without. Nothing in the app changed.
- **Bass on 10:5 (grands over 200 cm): a switch where the octave types are set** (Peter, 09:42: the bass stays on 6:3,
  "aber vielleicht wieder den Switch mit Flügel >200cm aund 10:5 als Empfehlung dafür angeben"; 09:47, to the switch
  as it is built here: "Ja"). It stands under Octaves, in the window of the A4 and sampling pages beside the six
  points' switch and among the octave types on the tuning screen, and under Settings › Stretch for new tunings. On,
  the bass's end and, with six points, A2 stand on 10:5; off, on 6:3. It is the bass's octave type seen another way
  and keeps nothing of its own (`TunerSettings.bassOnTenFive`, `withBassOnTenFive`; the row is `BassTenFiveRow`): a
  type chosen at the bass's place shows on it, and a preset chosen afterwards puts the bass back on 6:3. Off until
  the tuner turns it on; no window opens by itself, and the sampling changes nothing, as since 1.1.3. It is named by
  what it does: the switch "Grand 210 cm or longer" of 31 Oct 2026 left on 9 Nov because a tester read its line as
  the app's idea of his upright. What it says is experience on grands of that length; nothing is read from the
  strings for it, and the app still suggests nothing from the sampling. In the window the two switches share one row,
  so the window is no taller than it was. Help: Octave types and stretch › The bass says where the switch is
  (`help.oct.s2`), and Settings › Stretch names it and says what it does (`settings.note.bassTenFive`), in English,
  German and French. Tests: `SettingsTest.bassOnTenFiveIsOffUntilTurnedOnAndChangesTheBassAlone` and
  `StretchPlacesTest.theBassSwitchIsOffUntilTurnedOnAndSetsTheBassAlone`. Not compiled in the session, and the
  layout check has not drawn it: unverified until the X1 or GitHub builds it.
- **The testers' notes fit TestFlight again.** The German notes stood at 4093 characters with the lines for 1.1.4;
  TestFlight takes 4000 (`testflight.py`). The run of the commit above built the iPhone app and uploaded it (1.1.4,
  build 1281), then stopped at the notes: that build has no What to Test and was not given to the testers. The oldest
  blocks, New in 0.12.0 and Changed, are out of both languages (German 3419 characters, English 3109, counted by the
  script's own function); the build of this push carries the notes. The length is now counted in the session before
  a push that touches the notes.

### 2026-12-29
- **The iPhone is built on Peter's word only.** A push to `main` starts the Android checks alone (the core suite, the
  screens' tests, the APK, and the check that both phones carry one version number); the TestFlight build runs when it
  is chosen in Run workflow. From 30 Nov every push that changed code had built the iPhone app; with one tester and
  Android tested first, a build for each push served nobody. Nothing in the app changed.
  ***Withdrawn the same morning, 09:44*** (Peter: "Nein, die foss Variante kostet uns nichts bei github"): every push
  to `main` that changes code builds the iPhone app and uploads it to TestFlight again once Android is green, as since
  30 Nov, and that build is the one sent on to Apple as the update. His word of that morning was about the apps whose
  Mac minutes are billed; this repository is public and its minutes cost nothing. `build.yml` runs as before `5ca4662`.

## 1.1.3 -- 2026-12-29

Staged in the session as 1.1.3 (code 29) on 29 Dec 2026, on Peter's word of 28 Dec, 21:29: asked whether the change
below should be prepared as 1.1.3, the released 1.1.2 still setting the bass at Done, "Ja, es muss unbedingt im Bereich
Stimmen 100%ige Übereinstimmung mit foss geben". For the tuner: Done in the sampling leaves the bass's octave type as
it is set, 6:3 with the six points, and the app suggests none; 10:5 is his choice under Octaves. The iPhone's version
and what its testers read say 1.1.3 with Android; they had stood at 1.1.1 since the release of 1.1.2 (below). The App
Store held 1.1.0 that day (its own record, read 29 Dec 2026), released on 22 Dec, so its What's New also names the
strobe's choices, whole again since 23 Dec. Notes for Play and F-Droid in English, German and French
(changelogs/29.txt). The testers' notes no longer carry 0.12.0's line that Done sets the bass.

### 2026-12-29
- **A release writes the iPhone's number with Android's** (Peter, asked whether `release-fdroid.sh` should do so: "Ja,
  das macht es konsistenter"). The releases of 22 and 26 Dec wrote `versionName` and `versionCode` alone; the iPhone's
  `MARKETING_VERSION` and the first line of its TestFlight notes stayed behind, and with two numbers `build.yml` built
  nothing for TestFlight until someone noticed. The script now sets both to the version it releases, bumped by itself
  or staged before, and stops if it cannot. The App Store's What's New (`release_notes.txt`) is left alone: its first
  line keeps stopping `appstore.py` until that text is written for the version. Checked on copies: the tree as it
  stood before the release of 1.1.2 comes out with one number on both phones, today's staged tree is not changed, and
  a project file without the line stops the run. Nothing in the app changed.

### 2026-12-28
- **The app suggests no octave type for the bass any more, and Done in the sampling no longer sets one** (Peter, after
  a tester's small upright was given 10:5 and sounded right only on 6:3: "10:5 kann bei einem kleinen Klavier einfach
  nicht passen, also stimmt unsere Bemessungsgrundlage nicht"). Since 0.12.0, Done had set the bass to the type the
  sampled strings suggested. Measured this day on 15 tables of 10 pianos, on the twelve partials the app holds: the
  suggestion names 10:5 on every one, long grands and small uprights alike. Its figure, the fastest beat in hertz, is
  nearly always that of the top pair, 12:6, and 10:5 is the type nearest to it. What tells the pianos apart it did not
  weigh: in the two lowest octaves 10:5 stands the lower string of an octave 4-8 cents under 6:3 on the long grands and
  16-23 cents on the uprights, and with the six points C1 ends 5-16 cents lower on the long grands, 26-40 on the
  uprights. The bass now stays as it is set, 6:3 with the six points; 10:5 is the tuner's choice under Octaves, and
  Help says where experience favours it (grands over two metres long). The window behind the tuning line and the
  Octaves work lost the suggestion's line, its (i) and Use. Help: Quick start's line on the octaves, the sampling's
  lines on its eight keys and on Done, and the third section of Octave types and stretch (now "The bass"), in English,
  German and French. The store texts no longer say that the sampling suggests the bass's type. The measure itself
  (`OctaveSuggestion`) stays in the engine, called by no screen. Not compiled in the session.

## 1.1.2 -- 2026-12-26

Released from the X1 on 26 Dec 2026, 21:40, as 1.1.2 (code 28), its note the release script's own "Bug fixes and
improvements.". Written here on 29 Dec 2026 from the commits; the release wrote no section. It held what had changed
since 1.1.1: the progress keyboard without the caption above its keys (22 Dec); the strobe's window without the line on
the pin's pace, which had cut off its third choice, All partials, on a key where that pace applies (23 Dec); a place at
the right end of the stripped tuning screen's row for what an edition draws there, empty in the open source app
(23 Dec); and the ready APKs leaving the GitHub releases once F-Droid publishes their version (26 Dec). As on 22 Dec the
release wrote Android's number alone: the iPhone stayed at 1.1.1, and with two numbers no push's build reached
TestFlight until 1.1.3 was staged.

## 1.1.1 -- 2026-12-22

Released from the X1 on 22 Dec 2026, 01:22, as 1.1.1 (code 27): everything staged below as 1.1.0, which was never
released under that number, and the iPhone's Settings › App without its Phone bars page (21 Dec). The release wrote
Android's number alone; on 23 Dec the iPhone's version and what its testers read were set to 1.1.1 with it, the two having
stood apart since, so that no push's build reached TestFlight.

## 1.1.0 -- 2026-12-20

Staged in the session as 1.1.0 (code 26) on Peter's word of 20 Dec 2026, 19:12, of the build with everything below:
"This is perfect ... prepare as new release". For the tuner: the strobe shows each partial's own beat, the higher
bands moving faster, with bars of one size; a wait after a strike, set by − and + beside the note, keeps the pitch
falling just after the strike off the strobe; the tuning screen has no steps, and Settings › App › Tuning screen
switches off what he does not need on it. The strobe's new motion was an experiment of this day and is released on
that word. Help says all of it (The tuning screen; Settings › App).

### 2026-12-20
- **Help and the release** (19:12). Help's topic on the tuning screen says how the strobe moves (each band a partial,
  the higher bands faster, bars of one size, down flat and up sharp) and what − and + beside the note do; the line on
  what stands under the note says where it is switched off. On a stripped screen, as an edition may draw it, the
  wait's − and + stand at the left of the row over the work, and Settings › App › Tuning screen has the same switch
  in every edition.
- **The tuning screen has no steps, and shows what the tuner wants of the rest** (Peter, 18:35-18:38: the three steps
  "have no function. once we're done with sampling we have the tuning window and that's that"; "more screen estate for
  the strobe window in vertical size"). The strip with A4, Sampling and Tuning left the tuning screen, and the strobe
  and the left panel are taller by it; the A4 and sampling pages keep it. Settings › App › Tuning screen switches off,
  one by one, A4 with its pitch, the octave types and the strobe's choice at the top, and the lines under the note;
  all are on at first. Help's lines on the steps, the top of the screen and the App tab say so.
- **Wait after a strike** (Settings › App › Tuning screen; an experiment). − and + in steps of 0.05 s, from 0.15 s:
  how long after a strike the strobe waits before it shows that strike. A string sounds sharper in its attack sound
  than in its decay sound: on A4, single strings of two grands, the fundamental stood 1.8 and 1.9 cents above its own
  later pitch at 0.1-0.2 s after the strike, 0.6 and 1.0 at 0.2-0.4 s, 0.1 and 0.3 at 0.4-0.8 s (11 recordings,
  measured this day). During the wait the strobe keeps what it showed before the strike, for half a second at most;
  the wait's readings are not drawn and place no band. Nothing is averaged or computed for it. At 0.15 s nothing
  changes, the reading itself beginning later than that. Not compiled in the session.
- **The wait after a strike stands beside the note** (Peter, 19:01-19:03): − and + after the note's name on the
  tuning screen, so the value is found with the strobe in view; Settings › App › Tuning screen has its switch in
  place of the stepper, and off, the wait set stays in force. No line under the note's name any more while the key is
  not followed. With the lines under the note switched off, the grey panel on the left goes too and the place is
  black. Not compiled in the session.
- **An experiment on the strobe, nothing fixed yet** (Peter: "Die Beats werden schneller, pro Oberton. Das stellen wir
  nicht da"; "Build it this way as an experiment, nothing fixed yet"). Each band travels at its partial's own beat, so
  the higher the partial, the faster its band moves: with A4 half a hertz flat and five bands, A4's band travels a
  tenth of its height a second and the band of C#7 (partial 5) half of it. The scale is the same for every band: the
  highest band on screen passes one bar a beat. The bars are one size in every band and stand closer the higher the
  partial. Far off, every band is slowed by one factor, so the proportions stay. Every band but the tuned one is held
  against the string's own partial as the strike measures it, so all bands rest together on the target and a false
  partial is the band out of proportion. A first form of the afternoon, a bar a beat in every band, made every band
  travel alike and, beyond ten bars a second, the higher bands slower (Peter's screen recording of 17:58). Until today
  every band passed the same bars a second, the beat divided by the partial number. Not compiled in the session.

## 1.0.3 -- 2026-12-15

### 2026-12-19
- **The strobe is as it was.** Two changes of this evening to how the bands move were taken back the same evening
  (Peter: "Revert to the start as it was before"): the strobe of 6 October stands, every band passing the same
  segments a second, a clean string one moving object.

### 2026-12-17
- **The public test on TestFlight is over.** The app is sold in the App Store since 16 Dec 2026. One last build, made
  by hand that day, tells the public testers so; from then on a build goes to the team's own testers only, and the
  hourly hand-over of the newest build is switched off (`build.yml`, `testflight-catchup.yml`).

### 2026-12-15
- **The iPhone app is on the App Store** (approved 15 Dec 2026). The public test on TestFlight ends with one last
  build, made by hand (`build.yml`, `test_ended`): installed from TestFlight it shows the App Store's link in place of
  the tuner. Every other build, and every copy from the App Store, is the tuner as ever.
- **The icon's keys are one octave, C to B**: seven white keys and five black, two and three. The first drawing had
  six white and four black.

## 1.0.2 -- 2026-12-15

Released as 1.0.2 (code 24): 1.0.1 was staged that morning and the X1's release took the next number. The first
version on Google Play. On the iPhone, 1.0.0 already carries the decimal comma.

### 2026-12-15
- **A new app icon**: the strobe over a piano octave, with *clavier tuner* between them, the same on Android and the
  iPhone (until now a white C on Android and the two-line wordmark on the iPhone). Android's themed icon draws the
  same shapes in one colour. Written by `scripts/icon.py`.

### 2026-12-13
- **French numbers take the decimal comma**, as German ones do (443,0 Hz, +3,5 c);
  English keeps the point.

## 1.0.0 -- 2026-12-13

### 2026-12-13
- **Settings › App › Language** in the open source app, as Pro had it: English,
  Deutsch or Français, or System, the default, which follows the phone. The iPhone
  build declares the three languages, so the App Store lists them and iOS offers
  the app's own language under Settings › Clavier Tuner.
- **Every iPhone build reaches every TestFlight tester**, the public link's
  included, as soon as Apple's Beta App Review lets it: each push's build is
  given to all tester groups and submitted, and a build Apple cannot take
  into review while another is there is submitted within the hour after.
  Until now the public link's testers got a build only when it was released
  to them by hand.
- **The bass suggestion says how it is made.** Behind its (i): each octave
  type set beatless on your sampled bass keys an octave apart, the other
  partials meeting there compared, and the figure the fastest of those beats,
  not a tolerance; the tuning itself makes only the chosen type's pair
  beatless. A reader took the old words for a description of the tuning
  (English, German, French).

### 2026-12-12
- **In the bass a tuned key is recorded from its partials 2 and 3.** Below
  the temperament octave the fundamental is not read when a key is
  recorded as tuned; it is placed from partials 2 and 3. A phone's
  microphone hears the fundamental weakly there, and a peak beside it
  could name the next key, which left the key white with its strobe
  still. The sampling is unchanged.

### 2026-12-09
- **The strobe's choices close as a window should.** An X in the strip's corner
  closes it, and so does a tap anywhere outside it, the edge above the work
  included.

## 0.13.0 -- 2026-11-30

### 2026-12-07
- **From C#6 to the top the strobe, as on every other key.** The two bars
  that stood there, an experiment since 16 November, left the open source
  app.
- **The quick start says how a tuning goes** (issue #3): one string per key,
  the others muted, in any order; Temperament first, under Settings ›
  Tuning, walks the temperament octave first. The README's quick start says
  the same, that every target comes from the sampling so the order changes
  none of them, and that unisons are tuned by ear; its "The temperament comes
  first" went, the switch being off unless turned on. No setting changed.

### 2026-11-30
- **On the iPhone, About names the commit after the version**, as Android's
  test builds do, so both phones say which code they run. Every push that
  changes the code now reaches TestFlight once Android's checks are green.
- **Licences and thanks under About.** Every work of others the app ships is
  named there: Kotlin, kotlinx.coroutines, Compose Multiplatform, Android
  Jetpack, the Material Design icons and the two typefaces, and on the iPhone
  Skia with the libraries it brings. A tap on a name shows whose work it is,
  our thanks and its licence in full, as its authors published it
  (`ui/licenses/`, read from their sources that day). Nothing in the
  settings or in Help changed.

### 2026-11-29
- **The sampling takes the same eight keys on every piano:** C1, C2, C3, A3,
  C4, C5, C6 and G6, each a single string with the others of the key muted.
  They stand red on the keyboard until sampled, then green; the box on the
  left lists the ones still to sample and says single strings, never all
  strings of a key. Done waits for all eight; other keys may be added. Until
  now any eight keys ended the sampling, and a tuner who took the keys
  offered had no two bass keys an octave apart, so no octave suggestion for
  the bass. Help's sampling lines say it.

### 2026-11-25
- **The edge of the tuning screen: room for what it says.** "complete" left
  it (the keyboard, all green, says so); its room went to the octaves, which
  now show all six types of the six points, the strobe and the piano's name.
- **A key turns green the moment it is caught, and only then.** Moving to
  another key no longer marks the one left as tuned; until now a key read
  within 30 cents of its target in the last three seconds turned green when
  it was left, late and outside the tolerance. C8, with no key after it, was
  the plain case. Help's settings lines say it.
- **What the note is tuned to, back on the tuning screen.** Under the note:
  the octave type and the key it is tuned to, and how wide; once that key is
  measured, how far it stands from the tuning curve. It left with the line at
  the top on 23 Nov. Help's tuning screen says it.

## 0.12.0 -- 2026-11-23

### 2026-11-23
- **A new way through a tuning.** A4 and the sampling are on a start screen
  of the tuning screen's frame: the edge across the top (A4, Temperament,
  Octaves, the samples), the three steps under it, the whole keyboard at the
  foot with the next key to sample dotted and named. The tuning screen has the
  same edge (A4, Octaves, Strobe), the steps, and the keyboard at the foot with
  the keys tuned in green; Progress is gone. A4 on the edge opens A4's window
  at any time, Octaves the octave types in place of the strobe, Strobe its
  three choices; a tap on the note's name opens the keyboard with Auto note
  switching. Done in the sampling sets the bass to the octave type your
  sampled strings suggest, and the tuning starts.
- **Equal temperament, always.** The edge's Temperament says Equal and sets
  the temperament octave's start and end; the free app tunes equal
  temperament and offers no other.
- **Settings as one list per tab.** Tabs across the top (Tuning, Stretch,
  Piano, App, Advanced, Help, About), each tab one list that scrolls. The
  stretch preset and the tolerance are under Tuning, how the screen reads
  under Advanced.
- The home screen's doors: the first word white, the rest orange.
- **Help nested.** A Quick start of five lines from A4 to the first note, with
  A4, the sampling, the octave types and stretch, the tuning screen and above
  C6 as its sub-topics; then what each setting does, Advanced under it.

### 2026-11-22
- **The engine knows the named temperaments**: Werckmeister III, Kirnberger
  III, Vallotti, Young II, Kellner and quarter-comma meantone besides equal,
  each worked out from its definition (which fifths are narrowed, by what
  share of which comma), laid over the stretch with A4 unmoved and kept with
  the tuning, for an edition that offers them; the free app stays in equal
  temperament (23 Nov 2026).

## 0.11.0 -- 2026-11-22

### 2026-11-22
- **No scale breaks.** The inharmonicity curve is one smooth line over the
  whole range, always; the Breaks page under Stretch is gone. With the six
  points and the sampling's suggested keys no tuner needed one, and a break
  kept on a phone from before no longer cuts the curve.

### 2026-11-21
- **Above C6 a key turns tuned as its strike ends** with its pitch inside the
  match window, not when the next key is struck; C8, with no key after it,
  now turns green too.
- **French.** The app speaks French on a phone set to French, in the French
  trade's words: *étirement*, *partition*, *coin*, *mise au diapason*
  (docs/GLOSSARY.md §10).

## 0.10.1 -- 2026-11-20

### 2026-11-20
- **The Progress keyboard keeps a piano's proportions** and the band for the
  curve as tuned stands above it from the start, empty until a key is tuned;
  before, the keys stretched to fill the whole box.
- **New screenshots** of 0.10.0 for F-Droid and the README.

### 2026-11-18
- **The two bars above C6 are switched in Settings › Tuning › Above C6**, for
  every tuning, no longer under Stretch, which is each tuning's own. A tuner
  who prefers the strobe up there switches them off once.

## 0.10.0 -- 2026-11-18

### 2026-11-18
- **Above C6 the bars show one pitch per strike.** Strings there ring for
  about half a second, and a display that follows every moment showed the
  strike's attack and fading tail: it fluttered where the ear hears one
  pitch. Now each strike gives one value, the string's pitch over its loud
  part, held on the bar after the sound until the next strike, with its
  cents and the change from the strike before. Strike, turn the pin, strike
  again: the bar moves by what the pin did. A strike cut short by the next
  is an outline only. Measured on a grand's top string: strikes a second
  apart, pin untouched, gave the same value within a third of a cent.
- **The left bar is the key below as tuned.** Once the key an octave below
  is tuned, its bar stands white and fixed where it was tuned, and the key's
  target is set from it by the treble's octave type; it no longer needs to
  be struck. Help › Quick start › Above C6 explains the two bars.

### 2026-11-16
- **The code takes the app's own name**, at.clavierhaus.claviertuner
  throughout. Nothing the phone keeps changes.

### 2026-11-15
- **Setting A4 shows one band**, A4's first partial against the pitch chosen,
  and no partial buttons under it; the four or five bands were confusing.
- **The sampling reaches both ends of the range.** Done waits until one key
  in the lowest octave (C1, as the page asks for it) and one from G#5 to G6
  are sampled; eight keys with them did better than fifteen without.
- **The sampling offers the next key, and shows where the curve is blind.**
  One line names the key that would add the most ("Next: C1"), the keyboard
  marks it with a dot and outlines the end octaves still without a key.
  Strike it or anything else; the offer moves on. It stops at fifteen. Eight keys from the middle alone left the
  curve to guess the bass: measured on every key of one grand, a key not
  sampled could stand hundreds of cents off its partial 6.
- **Above C6, two bars, an experiment.** From C#6 up the strobe gives way to
  two bars: the key an octave below, struck alone, then the key itself, struck
  alone. The key's target follows the key below as it sounds, by the treble's
  octave type. Settings › Stretch › Above C6 switches it off.
- **The temperament heads the left side of the A4 page**: Temperament, then
  Start with − and + (C3 to A3) and End with − and + (A4 to C5). A3–A4 stays
  the default; the strobe gains the height the row took.

## 0.9.0 -- 2026-11-10

### 2026-11-14
- **The strobe moves at the pin's pace in the treble.** From C6 up the bands
  slow down as the strings get shorter, so that a turn of the pin looks alike
  on every key; how much comes from the piano's own inharmonicity as sampled,
  not from a table. The left panel says so. Below C6 nothing changes.
- **The A4 page is plainer.** The line of steps left it (the orders say the
  same), and the strobe gave three tenths of its width to the orders.
- **One strobe is one band.** A partial tapped in, or one left from the
  strike before, no longer stands as a second band; the partial buttons under
  it light up the partials the band is the average of.

### 2026-11-12
- **The false-beat check has moved to Clavier Tuner Pro.**
- **A string a little off no longer leaves the screen dark.** After a string
  that stood more than 25 cents off its target, the reading stayed where that
  string had been; the next string, nearer its target but more than 25 cents
  from that place, was never read, and the strobe showed nothing for its whole
  ring (on a 225's A3: a string 29 cents flat, then one 23 cents sharp). The
  reading now goes to the string whenever it stands out of the reach of where
  it listens. On that recording the strobe is now live for 90-98 % of each
  strike, where it was dark on the sharp string and dark three to six times a
  strike while two strings were brought together.
- **The six-point stretch is back, and it is where a new phone starts**
  (Peter: "Our 6 point mode will go into foss and be set as default there,
  with all the other options left to choose and change"). The entry of 10 Nov
  below is withdrawn: Settings › Stretch opens on the choice again, three
  points or six, and the window behind the tuning line has its switch. A phone
  that has never kept settings starts on six points, with their places and
  widths; a phone that has keeps its own stretch, and a tuning under way keeps
  what it began with. Every octave type and width stays the tuner's, and what
  the sampling suggests for the bass is unchanged (`SettingsModel.NEW_PHONE`).

### 2026-11-11
- **A click before a strike no longer costs the string.** A strike that comes
  while a check is still taking in its first seconds now starts the check
  again on itself. Before, a click of a key or a damper (one hop, about
  -69 dBFS) could open a check that then looked for the key in the silence
  after the click, and the string struck 2 s later went unnamed. On a
  Steinway B, F2 to B4, each string alone: keys with a string lost or
  miscounted fell from 8 to 3 (`StringCheckTest`).

### 2026-11-10
- **False Beats: single strings checked one at a time** (Peter: "a separate
  tuning mode that is not sampling, but doing nothing else but measuring a
  single string and identify false beats"). A door on the home screen, and
  Check string on the tuning screen for the key in hand. One string alone, the
  others muted, struck once and left to ring. The engine's own one-strike check
  (`StringCheck`): the key named by the key identifier, the string measured as
  sampling measures it, every partial read by `CleanReading`, and a false beat
  claimed by `FalseBeatTally` over separate two-second stretches of the strike.
  A partial is judged only when a beat was measured on it in three of them,
  which takes a strike read past about six seconds; a strike that judged none
  is "too short to judge", never "clean". The strike that ends one check opens
  the next, so a tuner can go string by string without waiting for silence.
- **The tuner takes a beating partial out of the reading.** Tapped in the
  check: grey on the tuning screen for that key, no band, not read, and the
  reading moves to the lowest partial left when it was the listened one. The
  targets do not move. Discard takes the key's checks and exclusions back. Both
  are kept with the saved tuning.
- **The bass's octave type suggested by the sampling** (Peter: "Aus der Messung
  der Inharmonizität sollte es doch möglich sein, einen Oktavtyp vorzuschlagen,
  der dem Klavier angemessen ist"). After the sampling, the window behind the
  tuning line says which type the sampled strings suggest for the bass, with
  one tap to use it; behind its (i), why: for every two sampled bass keys an
  octave apart and every type the bass offers, the hardest beat that type would
  leave between them, every partial within 20 dB of its own string's loudest
  counting (`OctaveSuggestion`). The suggestion never sets a type by itself; the
  bass stays 6:3 until the tuner chooses. With no two bass keys an octave apart
  sampled, the window says to sample them. On a recording of a Yamaha b2 tuned
  to 6:3 and heard as too high in the bass, it suggests 10:5
  (`OctaveSuggestionRecordingsTest`).
- **The six-point stretch has left the free app; it is Pro's** (Peter: "The 6
  point fine grained preset is a Pro feature"). Suggestions from what the
  sampling measures stay here. Settings › Stretch is the bass, midrange and
  treble again, then the breaks, and the window behind the tuning line has no
  six-point switch. Settings stored with places by 0.8.0 open without them (the
  widths stay); a tuning under way keeps its own stretch until it is done. The
  engine still computes targets from places wherever an edition sets them
  (`SettingsModel.placesOffered`).
- **No false-beat claim while sampling or tuning.** The colour and the claim
  made from the tuning's own strikes are gone (`FALSE_MARKS_ON_TUNING`); the
  check of the single string replaces them. The reference string tuned alone is
  still claimed by the tally, as before.

## 0.8.0 -- 2026-11-09

### 2026-11-09
- **The strobe no longer stands still when the string is far off.** A band
  redrawn sixty times a second looks at rest when the string is 60 Hz from its
  target, and runs backwards short of that; at the top of the piano that is a
  few tens of cents. A band now runs at most ten periods a second, the way the
  string lies, and slows only as the string comes close. The strobe's buttons
  also work during a tuning again.
- **The six-point stretch is a choice you can see.** Settings › Stretch opens
  with it: three points or six, said in words, for new tunings. With six on,
  its six places stand in that window and behind the line on the tuning screen,
  each with its octave type and extra stretch, where bass, midrange and treble
  stood.
- **New Tuning asks first when a tuning can still be continued.** It replaced
  the saved tuning without a word. Now it says which one and waits for a yes;
  with nothing saved it starts at once.
- **You can go back before tuning, and nothing measured is lost.** A line at
  the top shows the steps, A4, Sampling, Tuning; tap an earlier one. A4 can be
  set to another pitch and the samples stay. From the tuning you can go back
  until the first note has been tuned; the window after the sampling has the
  same line. Once a note is tuned the targets hold, and only the octave types
  can still be changed.
- **One strobe is the default**, and under the three choices beside the strobe
  a line now says what the one in force shows. A tap still changes it at once.
- **Every step before tuning says what to do on the left**: the A4 screen now
  has its orders, the sampling says why it measures, the window after it says
  what it is for.
- **The switch "Grand 210 cm or longer" is gone.** The sampling is the measure
  of the piano; the bass stays 6:3, and any other type can be chosen as before.

### 2026-11-08
- **The middle's extra stretch reaches the temperament octave.** It widened
  every octave of the middle except A3–A4, the one it is named for. Now A3
  stands that much lower and the equal steps carry it to every key between.
  At none (the default) no target moves.
- **Extra stretch can go below zero**, in every region: an octave narrower
  than beatless, shown as −0.5 c. The range is −20 to +20 c.
- **Six-point stretch**, a switch beside the octave types (off by default, and
  off nothing moves). Three more places besides the ends: A2 on 6:3, F5 on 2:1,
  A6 on 4:1, each with its own small width; the octaves blend from one place to
  the next. A tuning keeps it with its other stretch settings.

## 0.7.3 -- 2026-11-04

### 2026-11-04
- **Back from the settings, the start screen offers Continue.** Coming home
  from the settings showed the tuning as it was saved when the app started:
  no Continue on a first tuning, and on a later one an older state of it,
  which Continue would have loaded. The start screen now takes the tuning
  under way however it is reached (reported by Gregor).
- **The phone's bars follow their settings on the tuning screen too.**
  Settings › App › Phone bars ruled every screen but the tuning screen, which
  hid both bars always. Now each bar shows or hides as set, everywhere, and the
  picture stands inside a bar that shows. Off, the tuning screen has the whole
  screen, as before.

### 2026-11-01
- **A partial taken off a note stays off for that note.** Tapped off on the
  tuning screen, it stayed off only while the note was on screen; going on and
  coming back lit it again. Each note now keeps its own choice until the
  tuning ends; a new tuning starts with all partials on.

## 0.7.2 -- 2026-10-31

### 2026-10-31 (afternoon)
- **What the strobe shows is chosen beside it, on the tuning screen:** three
  lines, one active -- *All partials*; *Limit to* 4, more or fewer with − and
  +; *One strobe, averaged*, one band whose motion is the clean partials read
  together. It left Settings › Tuning › Strobe, where *Octave partial* still
  showed every strobe on the note on screen: the choice was taken only from
  the next note on. Now the note on screen takes it at once.

## 0.7.1 -- 2026-10-31

### 2026-10-31
- **Every strobe stands where the note as played puts it, from its first
  reading.** A strobe other than the one being tuned stands at the tuned
  strobe's target times the ratio between the two partials as read since the
  key was played. Until now the others were placed by the string model for
  the first 1.5 s and then moved to the string's own places: on a string that
  had not moved, a strobe could move by several cents. A strobe whose partial
  has not yet been read with the tuned one is not drawn.
- **Settings › Tuning › Reading › Strobe smoothing:** how far back that ratio
  is averaged, from 0.15 s to the whole strike (the default). The whole strike
  shows every wobble and false beat; shorter steadies the strobes.
- **The piano's size recommends the bass's octave type.** The window behind
  the tuning line (tap it) has a switch, *Grand 210 cm (6′11″) or longer*:
  on, the bass is set to 10:5; off, to 6:3. It is a recommendation: the
  octave types below it stay yours to change. The window now opens by itself
  when the sampling is ended with Done.
- **"Bands" are "strobes" in Settings:** Strobes, Number of strobes, Strobes
  appear together.

## 0.7.0 -- 2026-10-31

### 2026-10-30
- **The key struck is caught sooner:** about 0.17 s after the strike instead
  of 0.26 s, with no more wrong keys named than before.
- **The strobe's row stands at once.** Every partial offered for the note has
  its band from the moment the note is on screen; a band fills in as soon as
  its partial is read, and fades in over 0.3 s. Until now the row grew band by
  band as the partials were read, the low ones last.
- **Settings › Strobe › Number of bands:** all, as before, or any number from
  1: the lowest partials, the band being tuned always among them.
- **Sampling needs eight strings besides A4** before Done, six until now: on a
  concert grand six were enough, on a spinet or a small upright they are not.
- **Settings › Piano › Range no longer shows the lowest plain string:** it has
  changed no target since the tuning curve lost its borders (29 Oct).
- **Each region offers only the octave types its strings sound.** Bass 4:2,
  6:3, 10:5; middle 2:1, 4:2; treble 2:1, 4:2, 4:1, 3:1. Measured on the strings of
  three small pianos: in the low bass the first partial and the eighth are too
  weak for 2:1 and 8:4, at A3–A4 the sixth for 6:3, in the treble the sixth
  and above of the lower note for 6:3 and wider. A type stored by an earlier
  version that is no longer offered goes back to the region's default. 4:1 in
  the bass, and 4:1 or 3:1 in the middle, gave no target at all and hung the
  tuning.
- **Settings › Strobe › Bands appear together:** off, each band comes up as
  it is read; on, the row comes up at once when every band has been read, at
  most 0.8 s after the first.

### 2026-10-29
- **The tuning curve has no borders.** The bass's octave type is beatless at
  the lowest key, the treble's at C8, the middle's next to the temperament
  octave; every octave between moves key by key from one to the other, and
  the extra stretch with it. Until now each region's type held whole up to its
  edge, and the bass's reached an octave above the lowest plain string: with
  the bass at 10:5 and the lowest plain string set a few keys too high, F3–G3
  were tuned 4–4.5 cents flatter than G#3 beside them, and the major thirds
  from F3 up beat slower instead of faster. The lowest plain string no longer
  changes the stretch.
- **The temperament octave is stretched too:** the octave below A4 is a
  beatless octave of the middle's type, divided equally (it was 2:1 by the
  fundamentals, which left A3 about a cent sharp of the octave beside it).
- **The inharmonicity curve is one smooth line** through the measured
  strings, falling through the wound bass and rising up the plain wire, with
  no cut at the lowest plain string. A break you mark (Pro) still starts a new
  line. Strings not measured are predicted about twice as closely as before.

## 0.6.0 -- 2026-10-28

## 0.5.1 -- 2026-10-27

### 2026-10-28
- **The strobe can show one band.** Settings › Strobe › Bands: *All partials*,
  as before and still the default, or *Octave partial*: one band, the partial
  on which the note meets its octave by the octave type you set for its
  register (4:2 on the upper note: partial 2; 6:3: partial 3; 2:1, 4:1 and 3:1:
  partial 1). In the temperament octave and on A4, which have no octave type,
  partial 2. The note is read and kept on that partial alone. A tester found
  the number of bands changing from register to register irritating (Gregor).

### 2026-10-27
- **Settings › Piano › Range** (was a nautical word, now the technician's). The note under its (i): "The range is the 88 keys, A0 to C8." German unchanged: Tonumfang. The word is gone from code, tests and docs as well; the glossary records it once as retired.
- **If the app stops on an error, it says so on the next start,** with the
  error itself and a button to copy it. It is kept on the phone and nothing
  is sent; a tester can paste it to us. (0.5.0 crashed twice for a tester in
  the Piano World forum, and there was nothing to go on.)
- **A sampling saved by 0.4.1 and continued** no longer counts its sampled
  keys as tuned.

## 0.5.0 -- 2026-10-26

### 2026-10-26
- **Sampling stops at G6.** Above it a treble string has too few partials for
  its inharmonicity to be measured the same way twice, so sampling waited out
  its whole window and a second strike said "too short" (Gregor, Clavio). Keys
  above G6 are not taken while sampling and are tuned as before; the
  instructions say "up to G6".
- **No "partial 1" beside the note any more.** Which partial the reading is
  on told a tuner nothing he acts on; the strobe's bands say it all.
- **Settings › App › About says which microphone the app hears through:**
  unprocessed; unprocessed but not guaranteed by the phone; or processed by
  the phone, when it has no unprocessed microphone and the app had to take
  the ordinary one. Until now that happened without a word.

### 2026-10-25 (evening)
- **Progress shows the notes tuned, not the strings sampled.** A sampled key
  is the piano as found: it stays white and out of the line until it is
  tuned. "A3–A4 done" and "complete" wait for the tuning too.

### 2026-10-25
- **Settings speak piano.** Reading is now Strobe; Match window, Tolerance;
  Follow the key struck, Auto note switching; Octave width, Extra stretch;
  Middle, Midrange (Mittellage); Breaks, Scale breaks; Display, Phone bars.
  The notes under the (i) say the same. A page's name never breaks.

### 2026-10-24 (night)
- **The start page's entries carry their note on the same line,** after a
  dot, in the same serif and smaller, where a handwritten line stood beneath.

## 0.4.1 -- 2026-10-24

### 2026-10-24 (evening)
- **Done on the A4 page works on the first tap.** The tap on the glass is
  itself a strike to the microphone; the reading started over and a tap
  released in that moment did nothing. A4 is now measured from its strike
  as a sampled key is: "measuring …", then "measured", and from then on Done
  stays green, the string sounding or not.
- **Accept opens once a key is measured,** no longer the moment it is caught.
- **The A4 page says how to read the strobe.** Over it, beside A4: "Tune
  until the stripes stand still."

## 0.4.0 -- 2026-10-24

### 2026-10-24
- **No text is cut or broken any more, on small phones and at large text
  sizes.** A button's word never breaks: the button first narrows its
  margins, then its type. A block of text that belongs together is set in
  one size. On a Motorola edge 50 neo the status beside the caught key stood
  as "ge / me", and the last line of the sampling instructions was missing.
- **Shorter sampling instructions.** No keys are named any more: single
  strings, any keys, any order; six notes are the minimum, 10 to 15 across
  the whole range give the best accuracy.
- **The A4 page shows the partials' numbers under their names.**
- **No strobe while sampling.** A sample is measured, not tuned; the page
  says when a key is measured. A4 keeps its strobe.
- **The bells are gone,** with the "bells on partial …" note beside the
  partial on the tuning screen. The quick start no longer speaks of them.
- A layout check draws every screen on several phone sizes, in English and
  German and at the largest text size, and fails on any cut or broken text.

## 0.3.0 -- 2026-10-23

### 2026-10-23
- **The tuning screen shows the strobe alone.** The bells moved about where
  the strobe of the same partials stood still, and a tuner could not tune by
  them. The strobe stays where it was; the left side is empty for now.
- **"listening" is gone from the tuning screen.** An empty strobe already says
  nothing is heard.

### 2026-10-19
- **The range is A0–C8.** The lowest key is no longer a setting: the app
  tunes the 88 keys from A0 to C8, and a lowest key set earlier gives way to
  A0. Settings › Piano › Range shows it.
- **The phone's own buttons show outside the tuning screen.** The status bar
  and the navigation bar (Back, Home, the app switcher) were hidden on every
  screen and came only for a moment after a swipe from the edge, so the app
  seemed to have no way out. They now show on the start screen and in the
  settings; only the tuning screen hides them, where the picture needs the
  room. Back on the start screen closes the app.

### 2026-10-22
- **A partial taken off the tuning screen stays off.** A tap on a partial's
  button took it off, and the next strike brought it back. It now stays off
  through every strike of the note until a tap brings it back; a new note
  starts with all its partials.
- **Accept shows that it took.** Once a caught key is kept, Accept turns grey
  and the key's name beside it turns green, as the key does on the keyboard.
- **The A4 page shows the string's partials as strobes.** Every partial
  stands against the pitch chosen, by the ratio the strike measured between it
  and partial 1: they move together, and a false one beats against the others.
  The page shows the strobe alone, with the partials' buttons under it: a tap
  takes a partial out, another brings it back. Strike each string of A4 alone
  and take the cleanest as the reference.
- **On the A4 page the strobe has one column per partial button,** each over
  its button, and a partial taken out leaves its column empty. A4 can also be
  set by sliding a finger across − 440.0 +: right raises it, left lowers it, a
  tenth of a hertz at a time.
- **"As it stands" is gone from the A4 page.** To keep the pitch shown, tap
  Done. Under − 440.0 + a strip says how the pitch is set, and is itself the
  slider: a finger drawn right along it raises A4, drawn left lowers it.
- **The tuning's settings at a glance.** Between the gear and the name a line
  says what this tuning is tuned to: A4, the temperament octave, and the
  octave types of the bass, the middle and the treble. A tap on it opens the
  settings that matter while tuning: each region's octave type and width, and
  the temperament octave.
- **The phone's bars are yours to switch.** Settings › App › Display: the
  navigation bar and the status bar, each on or off outside the tuning screen,
  which always has the whole screen. Both on by default.
- **3:1, the twelfth, as an octave type.** A note's partial 1 is set on
  partial 3 of the note a twelfth below (in the bass: its partial 3 on the
  note a twelfth above). Chosen per region like the others.
- **The treble is set to 4:1 by default.** At 4:2 the treble stood about
  3.4 cents sharp of a concert grand as its tuner left it, and C7 about
  10.6 cents; 4:1 met it within half a cent. 4:2 remains a choice. A treble
  set before keeps what was set.

### 2026-10-18
- **Sampling says when a string is measured.** After the strike the key
  shows "measuring …" until more sound no longer changes the measurement,
  then "measured": in the middle after about 1.4 s, in the bass after about
  1.9 s. Until now the string was measured once more at a fixed 2.5 s, and
  nothing on the page said so. Accept can still be tapped at once.
- **A key struck again too soon keeps all it had.** If the next strike comes
  while a string is still being measured, the string is measured from
  everything heard up to that strike, and its key turns yellow: struck again,
  it is measured in full.
- **The sampling page's reading no longer jumps when a key is caught.** The
  reading of the clean partials lost a moment of sound each time the page
  changed, and could jump by several cents.

## 0.2.1 -- 2026-10-18

### 2026-10-17
- **The strobe comes up with the strike.** It used to wait until its filter
  had settled, about a second in the deep bass and half a second in the
  temperament octave. It now reads the partial through a window just long
  enough to hold the neighbouring key out, and shows the string as soon as
  that window has heard nothing but the strike: about 0.4 s after the strike
  in the deep bass, 0.2 s in the temperament octave, and as soon as the key
  is named, about a third of a second, when the next key is struck. Once
  settled it reads the same string as before.
- **The screen stays on while the app is open.** The phone's own timeout
  turned the screen off in the middle of a tuning, and with it the listening.
  The app now keeps the screen on while it is in front; in the background the
  phone's setting applies as before.

## 0.2.0 -- 2026-10-17

### 2026-10-14
- **Help is one page with an index.** The left half lists the help topics,
  the right half shows the open one in full. Quick start is the first topic.
- **Every explanation in the settings sits behind a round (i).** The line of
  small print at the foot of each page did not say which entry it belonged
  to; it is gone. A tap on the (i) behind an entry opens its explanation, and
  a tap anywhere outside closes it.
- **German throughout.** On a phone set to German every screen, setting and
  help line is German, with note names A1, A#1 and H for B, and numbers with
  the decimal comma.

### 2026-10-12
- **A Help tab with a Quick start**, between Piano and App: the way through a
  tuning in four short sections -- A4, the sampling, the octave types, the
  tuning. A− and A+ at its top right make the help text smaller or larger,
  and the size is kept.
- **Accept and Cancel while sampling.** The button that keeps a caught string
  says Accept. Cancel drops what the strike caught, its sample too, and waits
  for a new strike and a new reading.

## 0.1.1 -- 2026-10-11

### 2026-10-11
- **The sampling's inharmonicity holds for the whole tuning.** When the
  sampling ends, the inharmonicity it measured becomes the basis of every
  target until the tuning is finished. A note tuned afterwards is recorded
  for the progress, but no longer moves the targets of notes already tuned:
  C2 tuned early stays where it was tuned, however many notes follow. So it
  is worth sampling more than the minimum of six — ten to fifteen strings,
  at the transitions (single to bichord, wound to plain, either side of the
  struts).
- **The bells stay inside their panel.** A wide bell, or one at the edge of
  the span, was drawn past the side of the box.

## 0.1.0 -- 2026-10-10

### 2026-10-04
- **A partial's number stands over its own bell.** The numbers used to sit in
  an evenly spaced row across the panel, so that none could overprint — and
  that row said the partials stood at five different places while all five
  were stacked on the anchor. Each number now stands over its bell, moved
  sideways only as far as it must be to clear its neighbour, with a hairline
  down to the bell it belongs to.
- **Accept and Done are on the screen.** The sampling page's column grew
  past the pane and put the caught key with its Accept, and the count with
  its Done, below the screen's edge — they could not be tapped at all. The
  page now has a given height and that work sits at its foot, above the
  keyboard, whatever stands above it.
- **No other string's reading is shown against A4.** Beside the reference
  stood the reading of whatever key had just been struck (193.5 Hz against
  A4 at 441.0). The reading and the bell are A4's, and appear only while A4
  is the string sounding.
- **A4 belongs to the piano, and is set on the sampling page alone.** No
  440 stands on the screen waiting to be a reference. Before it is set there
  is nothing to compare the string against, so the reading is plain: a
  number in hertz, to a tenth, and Done. Once set, it is the reference — the
  two buttons move it by a tenth and every target follows, and the string
  stands against it as one bell.
- **A sampled key is green**, as A4 is: done is green on this screen. Orange
  is left for the key caught and not yet kept.
- **A4 in tenths.** The pitch you want for A4 stands in tenths of a hertz,
  with − and + beside it; the string's live reading stands next to it, also
  to a tenth — every string beats, a hundredth is not a figure to aim at.
- **A tuning survives the phone being turned.** Turning the phone between
  the two landscapes, or the system taking the app down behind a screen
  recording, remade the app with the tuning page open and nothing in it —
  the sampling looked lost (Peter at the piano, 16:32). The saved session is
  restored on the way back, and turning the phone no longer remakes the app.
- **A4 on the sampling page.** The A4 string's live reading to a hundredth of
  a hertz, and one bell on a ±30 c strip against the pitch you aim at (set
  in half hertz), green inside the match window. The reading dies with the
  sound: it used to stand on screen after the string had stopped, at a value
  the decay had pulled away (443.52 for a 443.12 string, in the test).
- **Piano Sampling, one page.** The start of a tuning is its own page: set
  A4, choose the temperament octave (A3–A4 by default, down to C3), sample
  across the keyboard. The whole keyboard runs along the bottom, every
  sampled key orange; a tap on one offers its undo — remove it, or strike it
  anew. Short orders on the left. The spectrum and the partials to tap are
  gone from this page.
- **One bass.** The stretch has three regions — bass, middle, treble; the
  wound strings are the bass's, not a region of their own (Peter: two
  sections there made no sense). The bass width still slides from an octave
  above the lowest plain string down to the lowest key, so a wide low bass
  over a near-beatless plain bass is one setting, not two. The treble's
  octave is 4:2 by default; the double octave 4:1 stays a choice.
- **The hub's words.** In Pro *My* Pianos or *My* Customers,
  as the book is kept — the lead word white, the door orange.
- **The settings' tabs are words.** The tabs stand as a line of serif words,
  the open one orange, as the hub writes its doors; under a tab with more
  than one page its pages as a line of small words, the open one underlined.
  The grey strips and the ◀ ▶ are gone; a tap or a swipe turns the page.
- **The corners.** Every screen has the same two: top left the settings
  gear, alone — orange on the settings screen, where it closes them again;
  top right the name, *clavier tuner*, and a home button that leads to the
  hub from everywhere. The back arrows are gone. The hub's type steps down
  one size when it carries five doors.
- **No recorder in the free edition.** The red button, the play button and
  the Recordings door are Pro's: a reference recording belongs to the
  piano's record, which only Pro keeps. The probe under App · Probe stays —
  it is how the engine is fed a recording for checking, not playback.
- **One sampling law.** No note is prescribed any more: the sampling ends
  once six strings besides A4 are in, struck where the tuner sees fit — in
  both editions and whichever way he then walks. The set of 25 September
  (the temperament octave A3–A4 with C1, G2, C3 and G5, C6, A6) has left
  the engine. "Temperament first" remains the walk's preference only — the
  octave first, each note asking Done — and stays (Peter's word, 14:34).
- **One hub.** The hub is the library's too (`TunerHub`): Continue Tuning
  while one is saved, New Tuning — the same words in both
  editions; Pro adds its door, *Pianos*, after New Tuning.
- **The screens are a library.** The tuning screens moved from the app into
  the `ui` module, so that the free app and Pro mount the same screens
  instead of carrying copies; the app is a shell around them.
- **One tuner, two editions.** Peter's decision: the free app and Pro are
  identical in everything that is tuning; Pro adds the book — a tuning saved
  to a piano and the ledger around it. The pins the free app carried since
  25 September are lifted: the lowest key is a setting here too (F0 on a
  Bösendorfer 225, C0 on an Imperial), "Temperament first" is a switch — the
  temperament octave walked first with the prescribed sample set, or the
  piano sampled where the tuner sees fit — off by default, and the curve's
  breaks have their page under Stretch.
- **The stretch is one tap from the tuning screen.** A tap on the "partial N"
  line of the picture opens Settings at the stretch page of the region the
  note is in — wound, bass, middle or treble — the octave type the tuner is
  living with never three taps deep (the F3 affair's lesson).
- **Settings without scroll.** Four tabs by what they are for — Tuning,
  Stretch, Piano, App — each with named pages on a second strip (◀ ▶, or a
  swipe) where it has more than one; a page is two columns of rows that say
  their name and a control, with one line at the foot saying what the page
  means. Nothing scrolls, nothing is cut. The stretch has a page per region;
  the probe and the recording button live under App; About and Licence are
  one page. The Temperament tab that held everything is gone.

### 2026-10-03
- **The anchor is a trusted reading.** A partial standing less than 25 dB over
  the noise beside it does not anchor the bells, however narrow its last half
  second: at the floor a reading wanders slowly too, and Peter's recording of
  17:45 showed partial 4, at the floor, anchoring every needle 1.5 c off the
  line. The line moves to the strongest partial still well over the floor
  ("bells on 1"), and the needles stand on it.
- **Every bell has a width: how well its partial is read.** The spread of the
  partial's last half second of readings, measured live, cleared at a strike,
  gone with the sound. A loud partial is a needle; a partial at the room's
  floor is a wide, low bell whose wandering says "I am quiet", not "the string
  moved". A bell much wider than the narrowest neither anchors the line nor
  vetoes "on" — a needle outranks a wide bell. Measured on a clean F3:
  the loudest partial 0.01–0.17 c wide, the loud ones under half a cent, the
  floor-huggers 0.5–1.4 c.
- **A4 leaves the settings.** It is the piano's, set at the hub from a single
  string when the session starts; the stepper under Temperament showed the same
  value in a second place and confused. The note picker reads as the keyboard
  does: bass at the top left, top treble at the bottom right.
- **The orange settings tab is the open one.** The Temperament tab carried a
  fixed accent and stayed orange whichever tab was open; now orange marks the
  active tab and nothing else.
- **The note name is the picture's one control; the arrows are gone.** The
  screen follows the key struck by default. A tap on the note name opens the
  range as a keyboard — one row per octave, bass at the bottom, nothing
  scrolls — and the key chosen there holds, with a thin line under the name
  saying so; a tap on the name then hands the choice back to the strike. The
  ◀ F3 ▶ stepper in the bottom row is removed.
- **The clean partials are read against the strike's own series.** Once the
  strike has spoken (1.5 s in) every partial's target comes from the string now
  sounding; the clean-partials reading kept the model's placing for the whole
  strike, so when the partial being tuned died away and another stood in, the
  reading carried the model's error at that partial — 8 c on F3-C-s1 through
  the probe as partial 1 stood in for partial 4. The readings now follow the
  series without the readers restarting: a target that moves within the band is
  a change of reference, and what was read is said against the new one.
- **A partial decaying onto the room's floor is no longer called false.** The
  false-beat verdict is the spread of a partial's readings over two seconds;
  as a partial fades to within 15 dB of the noise beside it, the floor's phase
  scatters the reading by a cent and more, and on a clean F3 the
  engine called 22 partials false over nine single-string recordings, every one of
  them past 4.6 s into the strike — the red-violet bells and chips Peter saw on
  a string with no false beat. Now a reading counts towards the spread only
  while the partial stands 25 dB over the noise beside it (measured: the
  largest clean spread is 0.22–0.30 c there, 0.27–0.52 c at 20 dB); a partial
  read only nearer the floor is shown, but neither counted in the combined
  reading nor accused, and a verdict expires with the readings that made it.
  A real false beat on a sounding partial (C5's fundamental, 2 Oct, 2 c of
  spread at 33 dB over the noise) is named as before.
- **A reading from before the strike is never shown after it.** The reader
  resets its memory at a strike and skips the settle; the hop in which the skip
  ends could still hold no fresh rate, and in that hop the reading held from
  before the strike — the room's — passed as a reading of the string, for one
  hop. On a synthetic F3 in a room floor that one hop spread partial 8's window
  to 0.97 c and had a clean string called false. Until the memory holds a rate
  read after the strike, the reader says it is settling.
- **The tuning screen is a split window.** Left, the tuning: the note, the
  partial, the linear scale at half its former width with its gate. Right,
  nothing but the bells on their centre line, ±6 c so a bell's movement is seen
  undistorted, the partial numbers in a row above. The frequency table is gone
  The partials are one row of chips
  that always fits, each an equal share of the width; a partial measured false
  is red-violet, and a tap on it takes it out of the bells. No cap on how many
  partials may be shown.
- **Every partial of a sounding string is read, on every note.** Until now the
  partials beyond the listened one were read only in the Full Spectrum mode,
  and at most six of them; with the modes gone the one picture of a sounding
  string stood empty (3 Oct, 06:54, the first picture seen). The engine now
  reads every partial the strike shows, up to the highest the setting offers,
  each with its level from the finder, and a reader is remade only when its
  target leaves the band it reads in, so the bells do not swing when the
  strike's own series arrives. One state word: the header's, and it is the
  picture's — *near* inside the gate, *matches* only when held.

### 2026-10-02 (evening)
- **The tuning screen is one picture.** Bells and scale together, in place of
  the Tuning and Partials modes. The bells stand on one steady anchor line —
  each at its distance from the anchor partial's own reading, so a clean string
  stacks at zero wherever the pitch is and only a false or off-series partial
  leaves the line; the partial numbers in a row above so labels never overprint;
  the readout table beside; the linear ±30 c scale with its gate across the
  bottom. *Near* inside the gate, *on* after half a second held, the scale and
  the note washing green. A partial the engine measures false is red-violet.
  The picture is computed in `shared/picture` and tested; the view only draws it
  (`docs/UI.md`). The bottom row keeps the arrows, the partials to tap, Progress
  and Done; the Partials / One partial button is gone with the modes. Not yet in
  the picture: the beat band — its place is decided in the next round.
- `Pane` and `FitText`: the first two primitives of the screens — placement by
  fractions of the pane, and text that steps its size down instead of being
  cut. `LawWallsTest` counts every scroll and cut in the source and only ever
  lets the count fall.

### 2026-10-01 (evening)
- The tuning scale is **linear, ±30 cents**, a tick every five and a label
  every ten. No magnification anywhere on it: one cent is the same width
  wherever it falls, which is the only way the screen can answer "how far is
  that" the same way twice. Two magnified versions were tried at the piano in
  one hour and both were unusable — the first gave a third of the screen to the
  two tenths of a cent of the match window, so the pointer slammed end to end on
  a string that stood in tune; the second widened that third to ±2 c but kept
  log segments reaching ±100 c, a semitone on a tuning scale. The match window
  stays where the measurement puts it and is drawn at the width it really has.
- **The match window is drawn as a gate on the scale**: a post at each edge, feet
  pointing inward, the fill between them and the figure beside the right post,
  all of it turning green with the pointer. A band that only changes colour says
  the same thing at a tenth of a cent as at one and four tenths; the gate says
  where inside the window the string stands.
- The match window is **±1.5 cents**, a tenth of the scale either side of the
  target, so the green band is an area to aim at instead of the hairline ±0.2 c
  drew on a thirty-cent scale. The floor is still the measurement's — a string's
  partials repeat within 0.04–0.11 c, so a window under a tenth of a cent promises
  what the reading cannot repeat — but above that floor the window is the tuner's
  tolerance, and Peter set it at the piano. Settings steps it 0.2–5.0 c in tenths
  and the band on the scale always draws at its true width.
- Leaving **Partials** is a button called *Tuning*, as leaving Progress already
  was. It read *One partial* — the name of a mode, not of a destination — so the
  way back did not look like a way back. Both buttons now say where they go.
- **The tuning screen works in cents, not Hertz.** The scale under the band was
  a Hertz axis with its magnified middle third set by a match window in Hertz, so
  a tenth of a Hertz — one cent at F3 — was a twelfth of a cent at C7, and the
  same picture meant forty different musical distances across the range. At the
  top of the piano it magnified a twelfth of a cent into a visible swing: a
  precision no measurement here has. The axis is now ±0.2 c in the middle third,
  ±2 c in the next, ±10 c to the edge, one meaning everywhere on the keyboard.
- **The match window is in cents and is set by what the measurement resolves.**
  `matchHz` becomes `matchCents`, default **0.2 c** — about twice the 0.04–0.11 c
  within which one string's partials repeat from strike to strike (30 Sept, F3,
  three strikes on each of three strings). Green now means the string is there,
  not that the reading twitched. Settings → Precision says so.

### 2026-10-01 (evening)
- **Reverted within the hour: taking the reference from `measurements[A4]`.** It
  replaced a reference that was knowably wrong (the 440 default) with one nobody
  can vouch for: on one session it found 439.6 Hz, a figure Peter had
  never seen and 0.7 cents from the 439.418 the recordings measure across nine
  single-string recordings. A reference from an unidentified strike is not a
  measurement — it only looks like one, which is worse. **Where the reference
  comes from is still open**; it is chosen deliberately or it is not a reference.
- **The tuning screen always shows the A4 it is working from.** Every figure on
  that screen is derived from it — the target, the cents, the octave and its
  width — and it was the one number never shown. Four rounds at the piano on
  1 October went into deducing it from where the bells landed.

### 2026-10-01 (evening)
- `scripts/deploy.sh` is silent when the build works and complete when it does
  not. It ran gradle with `-q`, which says almost nothing about a compile
  failure, and `set -e` then stopped the run where it stood, so nothing could be
  analysed from what reached the screen. A failure now prints the lines that
  name the fault, counts the compiler errors, and keeps the whole output in a
  file to be read or pasted whole. Success still says nothing.

### 2026-10-01
- **The tuning screen says when the A4 reference is assumed.** 440 Hz is where
  the reference starts, not where a piano stands: a session that never measured
  the A4 string tuned to that assumption silently, and on an instrument at
  439.4 Hz that puts every target 2.3 cents sharp of the piano — more than a
  tuner works to. The origin line now reads "A4 440.0 Hz assumed, not measured",
  in orange, in front of the numbers it governs.
- **Progress draws the curve this piano asks for**, in blue, unbroken across the
  whole range: every key's target computed from the inharmonicity of the
  strings that were sampled. It was being computed for every note and shown for
  none — the screen drew only how far the measured notes stand from equal
  temperament, a result and not a target, with a gap wherever two measured notes
  were more than three semitones apart. Both lines now share one scale, so the
  tuning can be seen lying on the curve or departing from it.
- The operating manual and the working rules move to clavier-tuner-pro, where
  they are kept for both repositories: they name Pro's features and this
  repository is published, while the engine they govern lives here and is
  mirrored into Pro. A session working on the engine fetches `CLAUDE.md` and
  `docs/RULES.md` from there before touching it.
- `CLAUDE.md`: the operating manual, binding on both repositories. Its Core
  Directive — **the only truth is a verifiable, reproducible measurement from an
  uncompressed, unaltered source of sound** — is the law the rest follow from:
  no lossy audio or processing anywhere in the chain, a measurement is
  reproducible or it is not one, the recordings are evidence and are never edited, and
  where the ear and a measurement disagree the measurement is the suspect. With
  it: the verification order, the questions to answer before changing anything,
  build and test discipline, and a standing orders ledger of the ten failures of
  30 September and 1 October that produced these rules.
- **The partials shown on the tuning screen are measured from the strike you are
  hearing** (RULES.md 2). Every strike, the string's own partials are read from
  the ring and become the targets, anchored on the partial being tuned; they are
  discarded with the strike. The stored per-note partial table leaves the target
  path entirely — f1 and B stay, since the curve is built from them. Until today
  a table measured during sampling, hours earlier and possibly on another
  string, furnished the targets of the string now sounding, and a clean string's
  bells would not stand on one line. Measured on the 30 Sept recordings: one
  string's ratios repeat from strike to strike within 0.04–0.11 cents over all
  twelve partials, so deriving them afresh costs nothing in steadiness.
- `docs/RULES.md` gains the two standing laws decided at the instrument:
  **measurement has the primary role and modelling never overrides it** — no
  guard, threshold, cap or fallback decides in advance what the piano may
  produce, and a partial the strike produces is reported with its level, not
  dropped — and **foss is the measurement foundation**: the engine is
  byte-identical in both repositories, every engine change starts here and is
  propagated into Pro, never the reverse.

### 2026-09-30
- The probe gains a **play button on the tuning screen**, beside the recording
  button: it opens the file dialog and plays straight into the engine, so the
  scope, the partials and the Done button stay where they are while a recording
  runs. Switched on under Settings → Probe, off by default.
- **The probe** (Settings → Probe, docs/PROBE.md): a recording played in place
  of the microphone. `FeedableAudioSource` *is* an `AudioSource`, so the tap,
  the readers, the identifier and the screen cannot tell where the buffers came
  from — what the probe shows is what the piano would show. Real time, no
  resampling, the file repeating with a second of silence between passes so
  each begins with a clean onset. Any WAV the phone can reach, 48 kHz, 16-bit
  PCM or 32-bit float. For chasing at the desk what was seen at the instrument.
- `docs/RULES.md`: the engine's invariants, written down because the one that
  was broken today existed only in conversation — a bell is not pitch
  dependent, the partials are a live measurement and are not stored, a reading
  does not outlive its sound, the gate is a ratio and not a knob, physics is
  measured and not asserted. Each rule carries what it cost when it was broken.
- Reverted within the hour: a guard that placed a measured partial by the
  string's fitted inharmonicity when the stored reading disagreed with the fit.
  It rested on a claim that is false — that partial 2 cannot sit below twice
  partial 1 — and a clean F3 does exactly that, by 0.3 c,
  because a real string's fundamental runs about a cent sharp of the
  stiff-string model (measured: every other partial within 0.13 c, the
  fundamental +0.99). The guard then substituted a fitted series for good
  measurements and broke the one thing the partial display is for: on a clean
  string the bells must stand one above the other, and they do so only when
  each partial is read against that same string's own partials. Targets from
  the string's partials: spread 0.000 c. From the fit: 1.13 c.
- **Every partial on the tuning screen is placed from the partial being tuned.**
  Its target comes from the interval it must make; the note's place on the curve
  and a measured string's own table are different numbers, and the screen was
  taking the fundamental from one and the rest from another. The row being tuned
  could therefore disagree with the bell directly above it — on an F3,
  697.0 against 697.77 — and the partials of one clean string scattered over
  2.5 cents. Anchored, the same string's partials stand together within 0.24 c.
  The partials' cents were also measured against the bare harmonic k·f1, which
  no piano string sits on (F3 stands 11.7 c above it at partial 8), so every
  upper partial of a clean string read sharp.
- The partials table gains a **cents** column to a hundredth: 0.1 Hz is
  0.39 c at the fundamental and 0.08 c at C#7, so the Hz column alone had
  five times the resolution at the bottom of the table as at the top.
- A partial whose reading has expired loses the verdict on it too: a "false"
  call can no longer outlive the reading behind it. The hold is derived from
  seconds and the hop, not written as a count.
- A reading stands for half a second after its partial was last read, then
  goes: numbers no longer sit on the screen looking live seconds after the
  sound has died. Found at the piano, where it made the screen unusable as
  a measuring instrument.
- A partial called false stays false until its spread has clearly fallen
  (0.5 c out, 0.3 c back in): the list under the bell no longer flickers at
  the line. It reads "partials 1 3 5 · not 4".
- Reading memory as a setting (Settings → Precision: 0.15 / 0.3 / 0.6 / 1.2 s):
  how far back the bell looks; every reader takes it. The tuner's control
  over the averaging — a noisy room, a string that wanders.
- Octave width per region has a second value at the region's far end (the
  lowest key; C8 for the treble), interpolated by key from the near end's:
  a bass tuned wider the lower it goes is one setting, not a step. Unset,
  nothing changes. Settings → Stretch, "… at the lowest key".
- Recordings: the studies Stage 1 (one string per key) and Stage 2 (the
  other strings of the plain keys) for a piano investigated in stages.

### 2026-09-28
- The reading on the string's clean partials (`measure/CleanReading`): a
  measured string is read on partials 1–8 together — present, steady, in
  agreement with the partial being tuned — level-weighted; a partial that
  beats on its own is left out and named under the bell ("partials 2 4 5 ·
  3 beats"). An unmeasured string is read on its partial alone, or, when
  that one beats, on the steadiest other. Settings → Precision switch, on by
  default; a partial tapped under Partials is read alone. A measured string's
  partial targets come from its own table, not the B model.
- `docs/GLOSSARY.md`: the words the app uses, decided once — what was wrong
  and what replaces it, the trade's words kept, our own coinages named as
  such, screen by screen what changes; sources Reblitz, TuneLab 3.2,
  PianoMeter, PTG usage. The English pass over the tables follows it.
- Languages as infrastructure: catalogues (FOSS's table and Pro's, looked up
  the same way, each carrying a language whole or not at all), the regional
  chain de-CH → de → en, `Strings.missing()` for "not available yet",
  gettext .po export and import in `scripts/i18n.py`, a version per table.
- Record Strikes: the study *Every string* — left,
  centre and right of every key alone, then the key as it stands, only the
  strings the key has (the two- and three-string floors); the study *Drift*
  — the A's and C's as they stand, sixteen keys.

### 2026-09-27
- The microphone is a pump: `audio/AudioTap` opens the source and fans every
  buffer out to its taps. The pre-September analysis chain (`PartialMonitor`,
  `PartialAnalyzer`, Yin, PreciseF0, Goertzel, BeatRate, Scope, PartialLevel,
  and its 54 tests are deleted; nothing the app reads came from it. Core
  tests 132 → 81.

### 2026-09-25
- The key struck is identified by fitting a string (fundamental and B) to
  the peaks heard, from every key of the range as a start
  (`KeyIdentifier` replaces `NoteDetector`). Below C7: 225 169/173, Steinway
  D 38/40, Bösendorfer 290 34/34, Steinway B 73/73, Kawai upright 54/55.
- Following the key: from 8 hops after the strike, not once the level has
  fallen 30 dB, and after half a second only a lower key may replace the one
  named. What sounded before the strike is background.
- Sampling is the tuner's choice: any key struck is caught and shown green,
  Accept keeps it, a key struck again replaces its sample, Done opens at A4
  plus the app's set. No prescribed notes, no steady gate, no arrows.

### 2026-09-22
- The tuning engine: the note is an input, the partial is chosen by register,
  the target is synthesised, the reading is the phase of that partial against
  the target (`PhaseReader`: ±25 c band, 150 ms memory, restart on a strike,
  presence gate). The finder only says where.
- A new tuning runs hub → sampling → tuning. `InharmonicityCurve` (ln B
  linear per segment, cut at the wound/plain floor) gives every note a
  target before any note is tuned; a tuned partner is the check beside the
  target, never the source.
- Full Spectrum: every shown partial read by its own phase reader on a cents
  axis against the string's model.
- Follow the key on the new engine; the sampling screen; languages: every
  word the app shows in `i18n/strings.tsv` (English, German).
- Licence file: Apache License 2.0.

### 2026-09-21
- Bass tuning by the link partial below the temperament octave, down to the
  instrument's lowest key; recording button on the tuning screen (Settings).

### 2026-09-18 – 20
- Temperament first: FOSS finishes A3–A4 before any note outside it; the
  session then walks down the plain wire and up to C8.
- The tuning screen of docs/SCREEN.md: one note, the beat as motion.

### 2026-09-16
- Measured display: every reading shown as measured, 47 a second; the bell
  follows within 20 ms. No median.
- Continue last tuning: a sealed session file (AES-256-GCM under an Android
  Keystore key), versioned format.
- The hub on the clavierhaus stencil: concert grand photograph, Continue /
  New Tuning.
- Record Strikes: the wobble study protocol (single strings, two pianos).

### 2026-09-15
- Tuning session from A4 down, single strings; partial targets from the
  string itself; the readout view (blue target bell, orange live bells,
  green within 0.1 Hz); settings model with persistence.

### 2026-09-14
- Repository created: the open foundation.
