# Glossary — the words the app uses, decided once

The app is written for piano technicians, so it speaks their words. This
table decides each word once; the app's tables (`i18n/strings.tsv` in both
repositories), the READMEs and the technician-facing docs follow it, and a
new word on a screen cites its row here in the same commit. Engineering
docs may keep engineering words for what no technician names (a phase
reader is a phase reader), but wherever a technician has a word, theirs.

Sources: **R** = Reblitz, *Piano Servicing, Tuning, and Rebuilding* (glossary
and chapters 6–7, the trade's standard text); **TL** = TuneLab Piano Tuner
manual 3.2; **PM** = PianoMeter's published pages; **PTG** = usage in the
Piano Technicians Guild's publications; **ours** = a coinage of this
project, where the trade has no word because the thing is new. German
column: to be reviewed by a German-speaking technician (Peter) before the
German pass; a word marked ? is a proposal. French: §10 (21 Nov 2026), every
word of the tables above with its French and the French source.

## 1. Words that were wrong, and what replaces them

| Was | Is (English) | German | Source | Why |
|---|---|---|---|---|
| corpus | recordings | Aufnahmen | R has no such word; "Korpus" is the piano's case in German | a set of recordings is recordings |
| take | recording | Aufnahme | — | film word |
| hub | home | Start | — | ours, unexplained |
| New Tuning | (gone; a tuning starts from a piano) | — | 28 Sept | |
| sampling, "Sampling your piano" | measuring, "Measuring your piano" | messen, "Ihr Klavier wird gemessen" | TL "measure inharmonicity", PM "measure the piano" | what the technician does; "sample" is the statistician's word |
| sample (a string) | measure (a string); a measured string | eine gemessene Saite | TL, PM | |
| listening partial | the partial being tuned | der gestimmte Teilton | TL "partial number for each note" | |
| Full Spectrum | Partials | Teiltöne | TL's "spectrum display" is a different picture (energy over frequency); ours shows partials read by phase | the button shows partials, so it says so |
| strings alone / as it stands | muted / unmuted | mit Keil / ohne Keil ? | R "mute"; TL "muting" | what the technician did |
| wedge | mute, wedge mute; the felt strip is the temperament strip | Stimmkeil; Dämpfstreifen (Filzstreifen) | R "wedge mute", "temperament strip", "tuning mute" | |
| Customer care | Customers | Kunden | — | |
| ledger | history | Verlauf | — | what a technician keeps for a piano |
| regimen | checklist | Checkliste | R uses "checklist for quick reference" | a list of steps to follow or not |
| Record Strikes | Recordings | Aufnahmen | — | the screen records; "strike" is the physicist's word for what a technician calls playing a note |
| strike (noun, a struck note) | note played, a blow (test blow is the trade's) | Anschlag; Probeschlag | R "test blows" | in the app's prose: "play the key" |
| stretch (the computed tuning) | tuning curve; stretch stays for the amount | Stimmkurve; Spreizung | TL "tuning curve", "stretch"; PM "stretch" | both are the trade's; the curve is the thing, stretch is its size |
| target (a note's) | offset from ET stays internal; on screen the note's pitch is "the target" — keep | Zielton ? | TL "offset", "desired pitch" | "target" is understood; do not say "offset" to a technician |
| the tuner's width | the octave's width | Oktavbreite ? | TL/PM: octaves "wide"/"narrow" | |
| inventory | Pianos | Klaviere | PM "piano files"; a dealer's inventory is stock | "the pianos you look after" |
| lowest unwound string | lowest plain string | tiefste blanke Saite | R "wound string", "plain wire"; TL marks the same place as "highest wound string" | say either, never "unwound" |
| compass | range | Tonumfang | Peter, 27 Oct 2026 | a nautical instrument, not a piano word; the only place it stands, so it is never used again |
| curve breaks (settings) | struts (each as the first note above it) | Streben ? (Gussrahmen-Streben) | R "plate strut" | what the technician sees |

## 2. Words the trade owns, kept as they are

| Word | German | Source | Note |
|---|---|---|---|
| partial (1st, 2nd …); fundamental | Teilton; Grundton | R, TL, PM | never "harmonic" for a piano string |
| coincident partials | koinzidierende Teiltöne ? | R | the pair an interval is tuned by |
| inharmonicity; inharmonicity constant (B) | Inharmonizität; Inharmonizitätskonstante | R, TL | |
| beats, beats per second; beatless | Schwebungen; schwebungsfrei | R | |
| false beat, false-beating string | unreine Saite (the string; Peter, 10 Nov 2026: "Unreine Saiten is the correct term", where *unsaubere* stood); Schwebung der Saite in sich | R "false beats", PTG "false string" | a string that beats alone; said of one string, never of a note's strings together |
| wild string | — | PTG usage | a string whose false beat is bad enough to be a defect |
| unison; monochord / bichord / trichord unison | Chor; einchörig / zweichörig / dreichörig | R | "three-string unison" in prose is fine; the field says trichord |
| temperament; temperament octave; equal temperament (ET) | Temperatur; Temperaturoktave; gleichstufige Stimmung | R | |
| cent | Cent | R | |
| pitch; pitch standard (A4 = 440) | Tonhöhe; Kammerton | R | "reference" on the app's hub is the pitch standard: say A4 |
| pitch raise; over-pull | grobe Vorstimmung; Überziehen | R, TL "over-pull" | *Stimmung anheben* until 22 Dec 2026 (Peter: "Grobe Vorstimmung"); German tuners' own pages say *Vorstimmung*, *Höherstimmung*, *Tonhöhenkorrektur*, read that day |
| octave types 2:1, 4:2, 6:3, 8:4, 10:5; wide / narrow | Oktavtypen …; weit / eng | TL, PM, PTG | |
| stretch | Spreizung | TL, PM | the amount; see §1 |
| tuning curve | Stimmkurve | TL | |
| tuning lever (not "hammer") | Stimmhammer | R "tuning lever" | note the German is the hammer |
| tuning pin, pinblock, hitch pin, agraffe, bridge (bass, long/treble), plate, plate strut, soundboard | Stimmwirbel, Stimmstock, Anhangstift, Agraffe, Steg (Bass-, Diskantsteg), Gussrahmen, Strebe, Resonanzboden | R | |
| bass, tenor, treble; the break (bass break, tenor break) | Bass, Tenor, Diskant; Übergang / Bruch ? | R, TL "split-scale break" | regions of the range |
| wound string; plain (wire) string | umsponnene Saite; blanke Saite | R | |
| stringing scale, scale | Mensur | R | the piano's scale, as the record calls it |
| range (A0–C8) | Tonumfang | R "88-key"; Peter, 27 Oct 2026 | the keys from the lowest to the highest |
| speaking length | klingende Länge | R | |
| electronic tuning device (ETD) | elektronisches Stimmgerät | R | |
| tuning file | Stimmdatei | TL, PM | what other devices call a piano's saved tuning; ours is the piano's record |
| test blow | Probeschlag | R | the hard blow that shows whether a pin has set |
| setting the pin / setting the string | Wirbel setzen | R | |
| regulating; voicing (tone regulating) | Regulierung; Intonation | R | |
| aural tuning; tuning by ear | Gehörstimmung; nach Gehör | R | |
| mute; wedge mute; temperament strip; Papps mute | Stimmkeil; Dämpfstreifen; — | R | |

## 3. Our own words, kept because the thing is new — and said as such

| Word | German | What it names |
|---|---|---|
| reading | Anzeige / Messwert ? | what the display shows for the partial being tuned: its deviation, as measured, 47 times a second |
| the partial's own beat (own beat) | Eigenschwebung ? | a partial that beats on a string alone — a false beat, named per partial |
| string record | Saitenprotokoll ? | what one measured string leaves behind: partials, offsets, false beats |
| the piano's fingerprint | — (prose only) | the partial ratios of all its strings, which only new wire changes |
| measure while tuning | beim Stimmen messen | the minimal checklist: every note tuned is a note measured |
| octave partial (Settings › Strobe › Bands: All partials / Octave partial) | Oktavteilton (Bänder: Alle Teiltöne / Oktavteilton) | the partial on which a note meets its octave by the octave type -- 4:2: the upper note's 2, the lower note's 4; in A3–A4 and on A4, partial 2 (Gregor and Peter, 28 Oct 2026) |
| the steps before tuning: A4 / Sampling / Tuning | A4 / Vermessen / Stimmen | ours | the step line at the top of those screens; an earlier step is a way back and nothing measured is lost |
| what the strobe shows, beside it on the tuning screen: One strobe / Limit to N / All partials | Ein Strobe / Nur N / Alle Teiltöne | ours | three lines, one active (Peter, 31 Oct 2026); "One strobe, averaged" is the octave partial's band moved by the clean partials together, and replaces the choice "Octave partial" under Settings › Strobe, which leaves the screen |

## 4. Screen by screen, what changes

Home: *Continue tuning · Pianos*. Pianos: *Customers … · Piano ·
Scale · Checklist · History*; Settings tabs: *Temperament · Piano · About ·
Customers · License*; the measuring screen: *Measuring your piano — play any
key; Keep; Done*; the tuning screen's button: *Partials*; Recordings (was Record Strikes): the
studies *Every string · Drift · Range · Reference · Wobble*.

## 5. Not decided yet

"Accept" vs "Keep" for the measured string *(settled 12 Oct 2026: Accept — §6)*; "Progress" for the keyboard
picture — decided so far (28 Sept): *Verlauf* is History, so the keyboard
picture is *Fortschritt* in German and keeps "Progress" in English until a
better word is found; the German for the coinages in §3. These are settled when the screen
that shows them is next touched, and the row is added here first.

## 6. 12 October 2026 — the two answers to a value

Peter, 12 Oct 2026: the button names its act; the other one says *Cancel*.

| ours | the word | German | source | note |
|---|---|---|---|---|
| Accept | taking a measured value: a sample, a reading | Übernehmen ? | Peter, 12 Oct 2026 | settles §5; *Keep* is retired from the measuring screen (§4) |
| Cancel | the other answer: what was caught is dropped and a new strike is wanted | Abbrechen | Peter, 12 Oct 2026 | on the sampling page it drops the strike's catch and its sample; on a window it leaves things as they were |
| the act's own name | a confirming button says what it does: *Set A4 again*, *Save*, *Add entry* | — | Peter, 12 Oct 2026 | never *OK*, never *Keep* |

## 7. 14 October 2026 — the German words, decided

Peter, 14 Oct 2026, for the German-first localisation. These settle the German
column wherever an earlier row carries a "?" for the same thing.

| ours | Deutsch | note |
|---|---|---|
| address | *Sie, Ihr, Ihre* | explanations address the tuner with *Sie*; short orders stay in the infinitive (*Taste anschlagen*) |
| note names | A1, A#1, C4 … **H** for B | only the screen; files and the recordings keep B (`noteName` vs `Notes.name`) |
| sampling, to sample, a sample | *Vermessen*, *messen*, *Messpunkt* | not *Sampling*: on Clavio it was read as recording sounds for playback |
| Continue Tuning / New Tuning | *Stimmung fortsetzen* / *Neue Stimmung* | the home screen's doors |
| match window | *Toleranz* | |
| reading memory | *Mittelungszeit* | |
| the curve's breaks | *Übergänge*; *Bassübergang*, *Tenorübergang* | a break by the place it stands |
| bells; the anchor line | *Glockenkurven*; *Vertikalachse* | |
| Accept / Cancel | *Übernehmen* / *Abbrechen* | §6 |
| Progress | *Fortschritt* | §5 |

## 8. 10 November 2026 — the check of single strings

Peter: "We should make it clear in wording that this is strictly about single strings only. False beat and unreine
Saite." Every word of the check names one string, alone, the others muted. *Since 12 Nov 2026 the check is Pro's and
its words are in Pro's table; they stand here as the words it was given.*

| Word | German | Where |
|---|---|---|
| False Beats (the home screen's door) | *Unreine Saiten* | the check of single strings, one at a time |
| False beats · single strings | *Unreine Saiten · Einzelsaiten* | the check's heading |
| Check string | *Saite prüfen* | the tuning screen's button: one string of the key on screen |
| take out of the reading (a partial) | *aus der Anzeige nehmen* | the tuner's choice; the partial is grey on the tuning screen and not read |
| judged (a partial) | *beurteilt* | heard long enough that a false beat on it would have been claimed |
| no false beat found / too short to judge | *keine Schwebung in sich gefunden* / *zu kurz für ein Urteil* | never "clean": one strike says only what it judged |
| L, C, R (which string, if the tuner says) | *L, M, R* | never required |

## 9. 10 November 2026 — the bass's octave type suggested by the sampling

| Word | German | Where |
|---|---|---|
| Suggested for the bass: 10:5 | *Vorschlag für den Bass: 10:5* | the window behind the tuning line, after the sampling |
| Use 10:5 | *10:5 verwenden* | takes the suggestion; the type stays the tuner's |
| No suggestion for the bass yet | *Noch kein Vorschlag für den Bass* | no two bass keys an octave apart sampled |

*Retired 28 December 2026:* the app suggests no octave type any more, and these three lines left it with the
suggestion. The bass's type is the tuner's choice under Octaves (*Oktaven*).

## 10. 21 November 2026 — French

French became the third language of the screens without a French column here: the strings were translated
first and the glossary was not asked (Peter, 21 Nov 2026: "We have decided to have French as a third language
weeks ago and the glossary should be in French as well"). This section is that column, made from the French
trade's own texts; the French strings follow it from the same day (below, *changed*).

Sources: **IT** = ITEMM, Le Mans, the French school of the trade (course outlines: "construction de la
partition", "techniques d'extension des octaves", "l'étirement des octaves (stretching) dès la partition",
"mise au diapason", "accord des unissons"); **WP** = fr.wikipedia, *Inharmonicité du piano* (partiel vs
harmonique, inharmonicité, corde filée, sans battement, plan de cordes); **TH** = Thureau Pianos, *partiels,
battements et consonance* (coïncidence de partiels, cheville, accordeur électronique); **PL** = pianolab.fr,
*techniques d'accordage* (partition, étirement, unissons, bandes de feutre, coins, clé d'accord, marteau
d'accordage, calage de cheville); **PMU** = Pianos Mullet, *glossaire* (cheville, sommier, agrafe, chevalet,
cadre en fonte, barre, table d'harmonie, chœur, longueur vibrante, étouffoir); **DP** = DP Pianos, *lexique*
(unisson, cordes filées, étendue, harmonisation, réglage); **MP** = monpiano.free.fr, *dictionnaire*
(battement, intervalle pur, diapason, La3 = 440 Hz); **PEF** = piano-e-forte, *glossaire* (partiel,
inharmonicité, clé d'accord). A word marked ? is a proposal no source above shows; it waits for a French-
speaking technician. Address: *vous*; short orders in the imperative (*Frappez une touche*).

| English | German | French | Source |
|---|---|---|---|
| partial (1st, 2nd …); fundamental | Teilton; Grundton | partiel; fondamental | WP, TH, PEF — never *harmonique* for a piano string (WP) |
| coincident partials | koinzidierende Teiltöne ? | partiels coïncidents | TH "coïncidence de partiels" |
| inharmonicity; inharmonicity constant (B) | Inharmonizität; Inharmonizitätskonstante | inharmonicité; coefficient d'inharmonicité (B) ? | WP, TH ("facteur" in WP) |
| beats, beats per second; beatless | Schwebungen; schwebungsfrei | battements, battements par seconde; sans battement | MP, WP, PL |
| false beat; false-beating string | Schwebung der Saite in sich; unreine Saite | faux battement; corde à faux battement ? | trade usage ?; no source above defines it |
| unison; trichord | Chor; dreichörig | unisson; chœur (the strings of one note); trois cordes | DP, IT, PMU |
| temperament; temperament octave; equal temperament | Temperatur; Temperaturoktave; gleichstufige Stimmung | tempérament; **partition**; tempérament égal | IT, PL — the French trade's own word for the temperament octave |
| cent | Cent | cent | WP |
| pitch; pitch standard (A4 = 440) | Tonhöhe; Kammerton | hauteur; diapason | TH, MP, DP |
| pitch raise | grobe Vorstimmung | mise au diapason | IT — *remontée de diapason* is in no source above; German changed 22 Dec 2026, English and French are their trades' own words and stay |
| octave types 2:1, 4:2, 6:3, 8:4, 10:5; wide / narrow | Oktavtypen; weit / eng | types d'octave 2:1, 4:2 …; large / étroite | ours from TL; "octave dilatée" WP |
| double octave | Doppeloktave | double octave | — |
| stretch | Spreizung | **étirement** (des octaves) | IT "l'étirement des octaves (stretching)", PL "étirement de l'accordage"; WP "dilatation" |
| extra stretch (the width setting) | Zusätzliche Spreizung | étirement ajouté | ours, from the above; *étirement supplémentaire* until 22 Nov 2026, cut on the smallest phone at text ×1.3 |
| tuning curve | Stimmkurve | courbe d'accord ? | — |
| tuning lever | Stimmhammer | clé d'accord; marteau d'accordage | PL, PEF, PMU |
| tuning pin, pinblock, hitch pin, agraffe, bridge, plate, plate strut, soundboard | Stimmwirbel, Stimmstock, Anhangstift, Agraffe, Steg, Gussrahmen, Strebe, Resonanzboden | cheville, sommier (de chevilles), pointe d'accroche ?, agrafe, chevalet, cadre (en fonte), barre (du cadre), table d'harmonie | PMU, DP, TH |
| bass, tenor, treble; break | Bass, Tenor, Diskant; Übergang | basses, médium, aigus; rupture ? | TH, PL ("le médium, l'aigu et le grave") |
| wound string; plain string | umsponnene Saite; blanke Saite | corde filée; corde non filée (corde simple ?) | WP, DP, PMU; WP says "monofilament" |
| stringing scale | Mensur | plan de cordes | WP |
| range | Tonumfang | étendue | DP "étendue des sons, du grave à l'aigu" |
| speaking length | klingende Länge | longueur vibrante | PMU |
| electronic tuning device | elektronisches Stimmgerät | accordeur électronique | TH |
| test blow | Probeschlag | coup d'essai ? | PL describes it ("frapper fortement") without naming it |
| setting the pin | Wirbel setzen | calage de cheville | PL |
| regulating; voicing | Regulierung; Intonation | réglage; harmonisation | DP |
| aural tuning | Gehörstimmung | accord à l'oreille | — |
| mute; wedge mute; temperament strip | Stimmkeil; Dämpfstreifen | coin; coin; bande de feutre | PL ("bandes de feutre … coins … sourdines"); *sourdine* is also the moderator pedal (PMU, MP), so the screens say *coin* |
| damper; to mute the other strings | Dämpfer; abdämpfen | étouffoir; étouffer les autres | PMU, DP |
| tuning (the act; one tuning) | Stimmen; Stimmung | accordage; accord | DP, PL |
| sampling / measuring the piano | Vermessen | mesure | ours (§7) |
| reading | Anzeige | lecture; mesure | ours |
| strobe | Strobe | stroboscope | ours |
| Progress | Fortschritt | Progression | ours |
| Accept / Cancel / Done | Übernehmen / Abbrechen / Fertig | Accepter / Annuler / Terminé | §6 |
| Settings | Einstellungen | Réglages | — |
| Home | Start | Accueil ? | — |

**Note names: A4, decided 21 Nov 2026** (Peter: "French tuners use english language etd, so A4 is A4"). The
trade's solfège (do, ré, mi; "La3 à 440 Hz", MP) is not used on the screens; French shows the letter names and
octave numbers of the English screens.

**Changed in the French strings, 21 Nov 2026** (foss `i18n/strings.tsv`): *Stretch* → *Étirement* (the
tab, *Étirement ajouté* (first *Étirement supplémentaire*, too long for the smallest phone, 22 Nov 2026), *Étirement en six points*, *Étirement des nouveaux accords*); *Octave du
tempérament* → *Partition*, and *l'octave du tempérament* → *la partition* in the notes and the help;
*Le tempérament d'abord* → *La partition d'abord*; *sourdine* → *coin* for a mute and *étouffées* for strings
muted; *remontées de diapason* → *mises au diapason*; *corde simple* → *corde non filée*, one word for one
thing.

## 11. 2 January 2027 — the bass on 10:5, the tuner's switch

| Word | German | French | Where |
|---|---|---|---|
| Bass on 10:5 (grands over 200 cm) | *Bass auf 10:5 (Flügel über 200 cm)* | *Basses en 10:5 (pianos à queue de plus de 200 cm)* | the switch where the octave types are set: Octaves, and Settings › Stretch |

Named by what it does, with whom it is for in brackets; never "suggested" or *Vorschlag*, which were the sampling's
words (§9, retired) and are not used for it. It is the tuner's statement about his piano, not the app's: the switch
"Grand 210 cm or longer" of 31 October 2026 left on 9 November because a tester read its line as the app's idea of his
upright.
