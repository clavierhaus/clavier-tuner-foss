package at.clavierhaus.claviertuner.ui

import at.clavierhaus.claviertuner.i18n.K

/**
 * What the iPhone's build carries beside [fossCredits]' own (30 Nov 2026): Compose Multiplatform draws there with Skia,
 * brought by Skiko, and Skia brings the libraries it is built with for the iPhone: JetBrains' skia-pack builds expat,
 * libjpeg-turbo, libpng, libwebp, zlib, HarfBuzz and ICU from Skia's own copies, and Skia's defaults for the iPhone add
 * Wuffs, piex and Adobe's DNG SDK (ui/licenses/SOURCES.md). All are named, whether or not the linker keeps every one.
 */
actual val platformCredits: List<Credit> = listOf(
    Credit("Skiko", "JetBrains s.r.o. and contributors", "Apache License 2.0", K.credit_skiko, LicenceTexts.APACHE_2),
    Credit("Skia", "Google Inc.", "BSD 3-Clause", K.credit_skia, LicenceTexts.SKIA),
    Credit("HarfBuzz", "The HarfBuzz authors", "Old MIT licence", K.credit_harfbuzz, LicenceTexts.HARFBUZZ),
    Credit("ICU", "Unicode, Inc.", "Unicode License V3", K.credit_icu, LicenceTexts.ICU),
    Credit("libjpeg-turbo", "The libjpeg-turbo Project; the Independent JPEG Group", "IJG and BSD 3-Clause", K.credit_libjpegTurbo, LicenceTexts.LIBJPEG_TURBO),
    Credit("libpng", "The PNG Reference Library Authors", "PNG Reference Library License 2", K.credit_libpng, LicenceTexts.LIBPNG),
    Credit("libwebp", "Google Inc.", "BSD 3-Clause", K.credit_libwebp, LicenceTexts.LIBWEBP),
    Credit("zlib", "Jean-loup Gailly and Mark Adler", "zlib licence", K.credit_zlib, LicenceTexts.ZLIB),
    Credit("Expat", "Thai Open Source Software Center Ltd, Clark Cooper and the Expat maintainers", "MIT licence", K.credit_expat, LicenceTexts.EXPAT),
    Credit("Wuffs", "Google LLC", "Apache License 2.0", K.credit_wuffs, LicenceTexts.APACHE_2),
    Credit("piex", "Google Inc.", "Apache License 2.0", K.credit_piex, LicenceTexts.APACHE_2),
    Credit("DNG SDK", "Adobe Systems Incorporated", "DNG SDK License", K.credit_dngSdk, LicenceTexts.DNG_SDK),
)
