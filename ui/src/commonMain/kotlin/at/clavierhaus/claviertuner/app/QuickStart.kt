package at.clavierhaus.claviertuner.app

import at.clavierhaus.claviertuner.i18n.K
import at.clavierhaus.claviertuner.i18n.t
import at.clavierhaus.claviertuner.tuning.NamedTemperament
import at.clavierhaus.claviertuner.ui.HelpTopic

/*
 * Help's topics (Peter, 12 Oct 2026: the way through a tuning; 22 Nov 2026, for Plus: "The Quick start should be what it
 * says: Get to tuning ASAP. All the other stuff can have separate entries and cover stuff more in depth"; 23 Nov 2026, of
 * the free app's two topics: "some of the one from Plus would belong there"). Quick start is five lines from A4 to the first
 * note; each topic after it covers one part of the work and what its settings do, in Plus's words where they are true of
 * this app's screens (StartScreen, TuningScreen, TunerSettingsScreen) and its own where they are not: no piano index, no red
 * dots, no pitch raise. A line that explains a setting starts with the setting's own name, so the name in Help is the name on
 * the page. It holds words and no logic, and is changed when the screens it names are (Settings and Help change together,
 * 22 Nov 2026). An edition adds its own topics after these (TunerSettingsScreen's extraHelpTopics).
 */

/**
 * Every topic of Help, in the order of the work: the Quick start with the work's parts as its sub-topics, then the settings
 * with Advanced under them (23 Nov 2026: the Quick start's A4 line and the A4 topic read alike side by side; nested, the
 * line is the summary and the sub-topic its detail). [rangeFixed]: the range is A0-C8 and cannot be changed (the open source app);
 * false where an edition sets the lowest key itself (Pro, down to C0). [temperaments]: the edition offers the temperament list
 * (Pro); the open source app is equal temperament only (Peter, 23 Nov 2026, 22:00) and has no topic on them. The two bars
 * above C6 and their topic left on 7 Dec 2026 (Peter, 21:32: the open source app carries only the strobe up there); an
 * edition that offers them says so in its own topic. [own]: an edition's own line in place of one of these, key for key,
 * where its screens are not this app's (TuningScreen's stripped), so that Help says what the tuner sees.
 */
internal fun helpTopics(rangeFixed: Boolean, temperaments: Boolean, own: Map<String, String> = emptyMap()): List<HelpTopic> {
    fun t(key: String): String = at.clavierhaus.claviertuner.i18n.t(own[key] ?: key)
    fun line(vararg keys: String): String = keys.joinToString(" ") { t(it) }
    fun named(label: String, vararg keys: String): String = t(label) + ": " + keys.joinToString(" ") { t(it) }
    return listOfNotNull(
    HelpTopic(t(K.settings_page_quickstart), listOf(
        t("help.start.h") to (1..5).map { t("help.start.s$it") },
    )),
    HelpTopic(t("help.a4.title"), listOf(
        t("help.a4.h1") to listOf(line("help.qs.a4.s2"), line("help.a4.s1")),
        t("help.a4.h2") to listOf(line("help.a4.s2")),
        t("help.a4.h3") to listOf(line("help.qs.a4.s5")),
    ), sub = true),
    HelpTopic(t("help.samp.title"), listOf(
        t("help.samp.h1") to listOf(line("help.samp.s1")),
        t("help.samp.h2") to listOf(line("help.qs.sampling.s1"), line("help.qs.sampling.s2"), line("help.qs.sampling.s3"), line("help.samp.s2")),
        t("help.samp.h3") to listOf(line("help.samp.s3")),
    ), sub = true),
    HelpTopic(t("help.oct.title"), listOf(
        t("help.oct.h1") to listOf(line("help.qs.octaves.s2"), line("help.qs.octaves.s4")),
        t("help.oct.h2") to listOf(line("settings.stretchThreeNote"), line("settings.stretchSixNote"), line("help.oct.s1")),
        t("help.oct.h3") to listOf(line("help.oct.s2"), line("help.oct.s3")),
    ), sub = true),
    if (temperaments) temperamentsTopic(sub = true) else null,
    HelpTopic(t("help.scr.title"), listOf(
        t("help.scr.h1") to listOf(line("help.scr.s1")),
        t("help.scr.h2") to listOf(line("help.scr.s5"), line("help.scr.s6"), line("help.scr.s7"), line("help.scr.s2"), line("help.qs.tuning.s5")),
        t("help.scr.h3") to listOf(line("help.scr.s8"), line("help.scr.s4"), line("help.qs.tuning.s3")),
        t("help.scr.h4") to listOf(line("help.scr.s3")),
    ), sub = true),
    HelpTopic(t("help.set.title"), listOf(
        t(K.settings_tab_tuning) to listOfNotNull(
            named("settings.temperamentFirst", "help.set.s1"),
            named("settings.stretchDefault", "help.set.s2"),
            named("settings.matchWindow", "help.adv.s5", "settings.note.reading"),
        ),
        t(K.settings_tab_stretch) to listOf(line("help.set.s4"), named("settings.bassTenFive", "settings.note.bassTenFive")),
        t(K.settings_tab_piano) to listOf(
            if (rangeFixed) named("settings.lowestKey", "settings.note.range") else named("settings.lowestKey", "help.set.s5"),
        ),
        t(K.settings_tab_app) to listOf(named("settings.page.language", "settings.language.note"),
            named("settings.page.tuningScreen", "settings.note.tuningScreen"), named("settings.attack", "settings.note.attack"),
            named("settings.page.display", "settings.note.bars")),
    )),
    HelpTopic(t(K.settings_tab_advanced), listOf(
        t(K.settings_tab_advanced) to listOf(
            named("settings.followKey", "help.adv.s1"),
            named("settings.cleanTogether", "help.adv.s2"),
            named("settings.highestPartial", "help.adv.s3"),
            named("settings.strobeTogether", "settings.note.strobeTogether"),
            named("settings.strobeSmoothing", "settings.note.strobeSmoothing"),
            named("settings.readingMemory", "help.adv.s4"),
        ),
    ), sub = true),
)
}

/**
 * The temperaments, one line each (Plus, 23 Nov 2026; in the free app since the same day): how one is chosen, and each one's
 * author, year and narrowed fifths, the way NamedTemperament defines it.
 */
private fun temperamentsTopic(sub: Boolean): HelpTopic = HelpTopic(
    t(K.help_temp_title),
    listOf(
        t(K.help_temp_h1) to listOf(t(K.help_temp_choose)),
        t(K.help_temp_h2) to NamedTemperament.entries.map { named -> temperamentName(named) + ": " + t("help.temp." + temperamentKey(named).removePrefix("temperament.")) },
    ),
    sub,
)
