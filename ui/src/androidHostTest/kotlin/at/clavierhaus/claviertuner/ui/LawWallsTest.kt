package at.clavierhaus.claviertuner.ui

import java.io.File
import org.junit.Test

/**
 * The law walls of the screens, as a test that only tightens.
 *
 * Two laws of the screen can be checked in the source without a device: nothing
 * scrolls, and no text is ever cut (docs/UI.md). This test reads every Kotlin
 * file of the `ui` and `androidApp` modules and counts the constructs that
 * break them. Each file's count is held in [ALLOWED], the violations standing
 * on the day the wall was raised; a file may never exceed its number, and when
 * a file is mended the number is lowered here in the same commit — the test
 * fails in both directions, so the list only ever shrinks and the record stays
 * honest. A new file starts at zero.
 *
 * It runs on the JVM and needs no device: it finds the repository by walking up
 * to `settings.gradle.kts`. It stands in the screens' own tests
 * (`:ui:testAndroidHostTest`, since 30 Nov 2026; `:shared`'s until then), which
 * name the folders it reads as their inputs, so a change to a screen runs it
 * again without running the engine's tests, and Gradle never answers it from
 * its cache for a screen that changed.
 */
class LawWallsTest {
    /** What breaks which law, as it appears in Compose source. */
    private val walls = listOf(
        "verticalScroll(" to "scrolls",
        "horizontalScroll(" to "scrolls",
        "LazyColumn(" to "scrolls",
        "LazyRow(" to "scrolls",
        "TextOverflow.Ellipsis" to "cuts text",
        Regex("""maxLines\s*=\s*1\b""") to "cuts text",
    )

    /** The violations standing on 2 October 2026, per file. Lower, never raise. */
    private val ALLOWED = mapOf(
        // TuningScreenParts lost one with RecordButton, and RecordStrikesScreen's two
        // left with the file, when the recorder went to Pro on 5 Oct 2026
        "ui/TuningScreenParts.kt" to 8,
        "ui/HubParts.kt" to 4,
        "ui/BasicHub.kt" to 1,
    )

    /**
     * Files the walls do not stand in. Help scrolls and wraps by Peter's word of 12 Oct 2026 ("For
     * all stuff under Help, that rule does not apply"); its parts live in this one file so that the
     * exemption is a name and not a judgement, and a scroll in any other file still fails here.
     */
    private val EXEMPT = setOf(
        "ui/HelpParts.kt",
        // the settings' tabs, each one list that scrolls (Peter, 23 Nov 2026: "Strike the law about scrolling for the
        // settings tabs"): the one frame that draws them
        "ui/SettingsGear.kt",
    )

    private fun repoRoot(): File {
        var d: File? = File(System.getProperty("user.dir")).absoluteFile
        while (d != null && !File(d, "settings.gradle.kts").exists()) d = d.parentFile
        return d ?: throw AssertionError("not inside the repository: no settings.gradle.kts above ${System.getProperty("user.dir")}")
    }

    private fun count(text: String): Int = walls.sumOf { (needle, _) ->
        when (needle) {
            is String -> text.windowed(needle.length).count { it == needle }
            is Regex -> needle.findAll(text).count()
            else -> 0
        }
    }

    @Test
    fun nothingScrollsAndNoTextIsCutBeyondWhatStoodWhenTheWallWasRaised() {
        val root = repoRoot()
        val found = HashMap<String, Int>()
        // the screens' code, wherever its source sets put it: ui's common, Android and iOS sets since the port to the
        // iPhone (31 Oct 2026), androidApp's main
        val dirs = listOf("ui/src/commonMain", "ui/src/androidMain", "ui/src/iosMain", "androidApp/src/main")
        for (dir in dirs) {
            val module = dir.substringBefore('/')
            File(root, dir).walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { f ->
                val n = count(f.readText())
                if (n > 0 && "$module/${f.name}" !in EXEMPT) found["$module/${f.name}"] = n
            }
        }
        val problems = ArrayList<String>()
        for ((file, n) in found) {
            val allowed = ALLOWED[file] ?: 0
            if (n > allowed) problems += "$file: $n (allowed $allowed) — a new scroll or cut; mend it, or say why in docs/UI.md and raise nothing"
        }
        for ((file, allowed) in ALLOWED) {
            val n = found[file] ?: 0
            if (n < allowed) problems += "$file: $n (allowed $allowed) — mended; lower the number in LawWallsTest.ALLOWED so the wall holds"
        }
        if (problems.isNotEmpty()) throw AssertionError("the law walls:\n  " + problems.joinToString("\n  "))
    }
}
