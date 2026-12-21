@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package at.clavierhaus.claviertuner.app

import androidx.compose.ui.window.ComposeUIViewController
import at.clavierhaus.claviertuner.TuningController
import at.clavierhaus.claviertuner.audio.createAudioSource
import at.clavierhaus.claviertuner.persistence.IosSaveFile
import at.clavierhaus.claviertuner.persistence.KeychainSealer
import at.clavierhaus.claviertuner.persistence.SessionStore
import at.clavierhaus.claviertuner.settings.KeyValueStore
import at.clavierhaus.claviertuner.settings.SettingsModel
import at.clavierhaus.claviertuner.settings.TunerSettings
import at.clavierhaus.claviertuner.ui.nowMs
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionRecordPermissionGranted
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.preferredLanguages
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIViewController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/*
 * The free app on the iPhone (31 Oct 2026): the phone's own parts, handed to the app ([TunerApp]), and the phone's
 * events forwarded to it -- the same app as Android's MainActivity mounts, drawn by the same screens. What is here is
 * only what an iPhone has.
 *
 * Not yet carried over: the home indicator's hiding while tuning (the status bar the iPhone hides by itself in
 * landscape). The saved tuning came on 1 Nov 2026: one sealed file in Application Support, its key in the keychain
 * (IosSaveFile, KeychainSealer), so Continue works after a restart as on Android. On 2 Nov 2026 came the crash note
 * (CrashNote.ios.kt), kept in the same folder, and the faces and the hub's photograph (PlatformParts.ios.kt).
 */

/** The tuner's settings in the phone's user defaults: the iPhone's preferences. */
private class UserDefaultsStore : KeyValueStore {
    private val d = NSUserDefaults.standardUserDefaults
    override fun get(key: String): String? = d.stringForKey("tuner.$key")
    override fun put(key: String, value: String) = d.setObject(value, "tuner.$key")
}

private object IosPhone : Phone {
    // the version and, as Android's test builds show it, the commit it was built from (30 Nov 2026): one line that names
    // the same code on both phones
    override val version: String
        get() {
            val info = NSBundle.mainBundle
            val name = (info.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String) ?: "dev"
            val commit = (info.objectForInfoDictionaryKey("ClavierCommit") as? String)?.trim().orEmpty()
            return if (commit.isEmpty()) name else "$name+$commit"
        }

    override fun language(): String = (NSLocale.preferredLanguages.firstOrNull() as? String) ?: "en"

    override fun hasMic(): Boolean = AVAudioSession.sharedInstance().recordPermission == AVAudioSessionRecordPermissionGranted

    override fun systemBars(hidden: Boolean, navigation: Boolean, status: Boolean) = Unit

    // no navigation bar, and the status bar hidden by the app itself (ClavierTunerApp.swift): nothing for Settings to switch
    override val hasSystemBars: Boolean get() = false
}

private val app: TunerApp by lazy {
    TunerApp(
        controller = TuningController(createAudioSource()) { nowMs() },
        // the free app's range is A0–C8 and cannot be changed, on the iPhone as on Android (Peter, 19 Oct 2026)
        settingsModel = SettingsModel(UserDefaultsStore(), lowestKeyFixed = TunerSettings.MIDI_A0, defaults = SettingsModel.NEW_PHONE, equalOnly = true, strobeOnly = true),
        sessionStore = SessionStore(IosSaveFile(), KeychainSealer()),
        phone = IosPhone,
    )
}

/** What the iOS app calls: `TunerEntry.shared.viewController()` in Swift (iosApp/). */
object TunerEntry {
    /** The view controller the iOS app shows: the tuner's screens. */
    fun viewController(): UIViewController = MainViewController()
}

/** The app's own folder under Application Support, where the saved tuning lies (IosSaveFile's default). */
private fun appFolder(): String =
    ((NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).firstOrNull() as? String) ?: "") +
        "/ClavierTuner"

/** The view controller the iOS app shows: the tuner's screens. */
fun MainViewController(): UIViewController {
    // the last crash's note, kept beside the saved tuning and shown on the next start (2 Nov 2026)
    CrashNote.install(IosPhone.version, appFolder())
    app.start(recreated = false)
    // the screen stays on while the app is in front: a tuner's hands are on the piano (Android: FLAG_KEEP_SCREEN_ON)
    UIApplication.sharedApplication.idleTimerDisabled = true
    AVAudioSession.sharedInstance().requestRecordPermission { granted ->
        if (granted) dispatch_async(dispatch_get_main_queue()) { app.micAllowed() }
    }
    val centre = NSNotificationCenter.defaultCenter
    centre.addObserverForName(UIApplicationDidBecomeActiveNotification, null, NSOperationQueue.mainQueue) { _ -> app.resume() }
    centre.addObserverForName(UIApplicationWillResignActiveNotification, null, NSOperationQueue.mainQueue) { _ -> app.pause() }
    // no back gesture of the system's own: every screen has its way home
    return ComposeUIViewController { TunerAppScreen(app) { } }
}
