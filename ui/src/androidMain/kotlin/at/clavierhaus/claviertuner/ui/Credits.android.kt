package at.clavierhaus.claviertuner.ui

import at.clavierhaus.claviertuner.i18n.K

/**
 * What Android's build carries beside [fossCredits]' own (30 Nov 2026): Jetpack, whose Compose, Material 3 and AndroidX
 * libraries the screens run on there. Compose draws on Android with the phone's own Skia, which is part of Android and not
 * shipped by the app (ui/licenses/SOURCES.md).
 */
actual val platformCredits: List<Credit> = listOf(
    Credit("Android Jetpack", "The Android Open Source Project", "Apache License 2.0", K.credit_jetpack, LicenceTexts.APACHE_2),
)
