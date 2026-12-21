package at.clavierhaus.claviertuner.ui

import at.clavierhaus.claviertuner.i18n.Strings
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every word a screen shows comes from the string table (i18n/strings.tsv), in every language the
 * table has -- German first since 13 Oct 2026 (Peter: the app is developed for the German-speaking
 * trade). This reads the source of `ui` (and the free app's `androidApp`) and fails on a word written straight into
 * a screen: a string literal with a word in it, as the first argument of the calls that put text
 * on a screen. Names that are the same in every language -- the brand, a licence's name -- are
 * the only words allowed there, listed in [SAME_IN_EVERY_LANGUAGE].
 *
 * It also asks the table for the keys Help reads by name, which the generated constants cannot check, in every
 * language.
 *
 * It stands in the screens' own tests (`:ui:testAndroidHostTest`) beside LawWallsTest since 21 Dec 2026, `:shared`'s until
 * then: that task names the folders this reads as its inputs, so a changed screen always runs it again. From `:shared`
 * Gradle answered it from its cache: GitHub was green on 20 and 21 Dec over a file this test fails on.
 */
class WordsWallTest {
    private val calls = Regex("""\b(Text|FitText|Chip|ReadOnlyRow|SwitchRow|StepperRow|SettingsSection|SettingsNote|ChoiceRow|ActionRow|TextRow|InfoButton|HomeHubItem|drawText)\(\s*"([^"]*)"""")
    /** What an entry's (i) opens (14 Oct 2026): an explanation is words on a screen like any other. */
    private val infos = Regex("""\b(info)\s*=\s*"([^"]*)"""")
    private val SAME_IN_EVERY_LANGUAGE = setOf("Clavier Tuner", "clavierhaus.at")
    /**
     * Our own tools, whose words need no translation: no tuner sees them. The recording for a product video (20 Dec 2026)
     * is given to a debug build only (MainActivity) and leaves with its file when the video is done; its name leaves this
     * list with it. A file is named here, never a word, so any other screen's words still fail.
     */
    private val OUR_OWN_TOOLS = setOf("androidApp/VideoRecorder.kt")

    private fun repoRoot(): File {
        var d: File? = File(System.getProperty("user.dir")).absoluteFile
        while (d != null && !File(d, "settings.gradle.kts").exists()) d = d.parentFile
        return d ?: throw AssertionError("not inside the repository")
    }

    @Test
    fun noScreenWritesAWordOfItsOwn() {
        val root = repoRoot()
        val found = ArrayList<String>()
        // The screens this repository's words are kept for: the ui library and, where this is the
        // free app's repository (ui/ at the root), its app. Where the library arrives as core/ui
        // (an edition that mounts it), the library is read and the edition's own screens are the
        // edition's to wall.
        val modules = if (File(root, "ui").isDirectory) listOf("ui" to File(root, "ui"), "androidApp" to File(root, "androidApp"))
            else listOf("ui" to File(root, "core/ui"))
        // the screens' code wherever its source sets put it: ui's common, Android and iOS sets since the port to the iPhone,
        // androidApp's main. From 31 Oct to 21 Dec 2026 only main was read, where ui had nothing left, and no screen of the
        // library was looked at; how many files were read is asked now, so an empty folder is no pass
        val sets = listOf("src/commonMain", "src/androidMain", "src/iosMain", "src/main")
        var read = 0
        for ((module, dir) in modules) for (set in sets) {
            File(dir, set).walkTopDown().filter { it.isFile && it.extension == "kt" && "$module/${it.name}" !in OUR_OWN_TOOLS }.forEach { f ->
                read++
                f.readLines().forEachIndexed { i, line ->
                    if (line.trimStart().startsWith("//") || line.trimStart().startsWith("*")) return@forEachIndexed
                    for (m in calls.findAll(line) + infos.findAll(line)) {
                        // what stands inside a string template's braces is code, not a word on the screen
                        val text = m.groupValues[2].replace(Regex("""\$\{[^}]*\}"""), "")
                        if (Regex("[A-Za-zÄÖÜäöüß]{3,}").containsMatchIn(text) && text !in SAME_IN_EVERY_LANGUAGE)
                            found += "$module/${f.name}:${i + 1}: ${m.groupValues[1]}(\"${m.groupValues[2]}\")"
                    }
                }
            }
        }
        assertTrue("only $read files of the screens found under $root", read > 30)
        if (found.isNotEmpty()) throw AssertionError("words written into a screen instead of the table (i18n/strings.tsv):\n  " + found.joinToString("\n  "))
    }

    /**
     * Help's lines read by name (QuickStart.kt: t("help..."), line("..."), named("...")), which the generated constants
     * cannot check, in every language; and the family it counts out (help.start.s1..5; help.qs.top.s1..5 until 7 Dec 2026,
     * when the two bars above C6 left the open source app). Since 23 Nov 2026 the source is read for its keys rather than a
     * written list, so a key Help names and the table lacks fails here.
     */
    @Test
    fun helpsLinesAreInTheTableInEveryLanguage() {
        val root = repoRoot()
        val src = listOf("ui", "core/ui").map { File(root, "$it/src/commonMain/kotlin/at/clavierhaus/claviertuner/app/QuickStart.kt") }
            .firstOrNull { it.isFile } ?: throw AssertionError("QuickStart.kt not found")
        val named = Regex("\"([a-z]+(?:\\.[A-Za-z0-9]+)+)\"").findAll(src.readText()).map { it.groupValues[1] }
            .filter { !it.endsWith(".") }.toSet()
        val counted = (1..5).map { "help.start.s$it" }
        val keys = named + counted
        assertTrue("only ${keys.size} keys found in ${src.path}", keys.size > 40)
        for (lang in Strings.languages) for (key in keys) {
            val text = Strings.get(lang, key)
            assertTrue("$key has no $lang text", text != key && text.isNotBlank())
        }
    }
}
