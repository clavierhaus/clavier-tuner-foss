package at.clavierhaus.claviertuner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import at.clavierhaus.claviertuner.Brand
import at.clavierhaus.claviertuner.i18n.K
import at.clavierhaus.claviertuner.i18n.t

/**
 * One work of others the app is built with and ships, named under About › Licences and thanks (Peter, 30 Nov 2026, 03:48:
 * "Create the license section under About in settings and always add a proper thank you"). It measures nothing: it says
 * whose work it is, under which licence, the licence in full as its authors published it, and our thanks.
 */
class Credit(
    /** The work's name, as its authors write it. */
    val name: String,
    /** Who holds it, as its own notice says. */
    val holder: String,
    /** The licence's name. */
    val licence: String,
    /** The key of our thanks, shown in the app's language. */
    val thanks: String,
    /** The licence in full, in English as its authors published it ([LicenceTexts]). */
    val text: String,
)

/**
 * What every edition ships, on every phone: the language, the libraries the screens are built with, the icon and the two
 * typefaces; then what this platform carries beside them ([platformCredits]).
 */
fun fossCredits(): List<Credit> = listOf(
    Credit("Kotlin", "JetBrains s.r.o. and Kotlin Programming Language contributors", "Apache License 2.0", K.credit_kotlin, LicenceTexts.APACHE_2),
    Credit("kotlinx.coroutines", "JetBrains s.r.o. and contributors", "Apache License 2.0", K.credit_coroutines, LicenceTexts.APACHE_2),
    Credit("Compose Multiplatform", "JetBrains s.r.o. and contributors", "Apache License 2.0", K.credit_composeMultiplatform, LicenceTexts.APACHE_2),
    Credit("Material Design icons", "Google LLC", "Apache License 2.0", K.credit_materialIcons, LicenceTexts.APACHE_2),
    Credit("DejaVu Serif", "Bitstream, Inc.; DejaVu changes in the public domain", "Bitstream Vera licence", K.credit_dejavu, LicenceTexts.DEJAVU),
    Credit("Allura", "The Allura Project Authors", "SIL Open Font License 1.1", K.credit_allura, LicenceTexts.OFL_ALLURA),
) + platformCredits

/**
 * What this platform's build carries beside [fossCredits]' own: on Android, Jetpack; on the iPhone, Skia and the libraries
 * it brings. Kept apart so that each phone names only what it ships, and the iPhone app names no other platform (App Review
 * Guideline 2.3.10).
 */
expect val platformCredits: List<Credit>

/**
 * About's licences and thanks: one row per work, its name a door; a tap opens its holder, our thanks and its licence in
 * full, which scrolls. [credits] are the free app's ([fossCredits]) followed by an edition's own.
 */
@Composable
fun CreditsSection(credits: List<Credit>) {
    var open by remember { mutableStateOf<Credit?>(null) }
    SettingsSection(t(K.about_credits), info = t(K.about_credits_note))
    credits.forEach { c -> DoorRow(c.name, c.licence) { open = c } }
    open?.let { c ->
        // Dialog closes on a tap outside it and on Back, as the (i) windows do
        Dialog(onDismissRequest = { open = null }) {
            Column(
                Modifier.widthIn(max = 560.dp).background(Color(Brand.NEAR_BLACK), RoundedCornerShape(10.dp))
                    .verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(c.name, color = Color(Brand.WHITE), fontFamily = DejaVuSerif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(c.holder, color = Color(Brand.WHITE_MUTED), fontSize = 14.sp, lineHeight = 19.sp)
                Text(t(c.thanks), color = Color(Brand.ORANGE), fontFamily = DejaVuSerif, fontSize = 16.sp, lineHeight = 22.sp)
                Text(c.licence, color = Color(Brand.WHITE), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                // the licence as published, its own line breaks kept
                Text(c.text, color = Color(Brand.WHITE_MUTED), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
    }
}
