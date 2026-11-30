# Where each licence text was read

Every file here is the licence as its authors published it, copied whole and unchanged. The app shows them under
About › Licences and thanks (`LicenceTexts`, generated from these files by `scripts/licences.py`; `texts.tsv` says which
file makes which text). Read on 30 November 2026:

| File | From |
|---|---|
| `Apache-2.0.txt` | this repository's own `LICENSE` (Kotlin, kotlinx.coroutines, Compose Multiplatform, Android Jetpack, Material Design icons, Skiko, Wuffs, piex) |
| `Allura-OFL.txt` | the Allura font's licence, as kept here since the font came (`ui/FONTS.md`) |
| `DejaVu.txt` | github.com/dejavu-fonts/dejavu-fonts, `LICENSE` |
| `Skia-BSD-3-Clause.txt` | github.com/google/skia, `LICENSE` |
| `HarfBuzz.txt`, `HarfBuzz-COPYING.unicode.txt` | github.com/harfbuzz/harfbuzz, `COPYING` and `COPYING.unicode` |
| `ICU.txt` | github.com/unicode-org/icu, `LICENSE` |
| `libjpeg-turbo-LICENSE.md`, `libjpeg-turbo-README.ijg` | github.com/libjpeg-turbo/libjpeg-turbo, `LICENSE.md` and the `README.ijg` it names |
| `libpng.txt` | github.com/pnggroup/libpng, branch libpng16, `LICENSE` |
| `libwebp.txt` | github.com/webmproject/libwebp, `COPYING` |
| `zlib.txt` | github.com/madler/zlib, `LICENSE` |
| `expat.txt` | github.com/libexpat/libexpat, `expat/COPYING` |
| `Adobe-DNG-SDK.txt` | android.googlesource.com/platform/external/dng_sdk at dbe0a67, `LICENSE` (the commit Skia's `DEPS` names) |

The iPhone's libraries are the ones Skia carries into Compose Multiplatform's iPhone build: Skia built by JetBrains'
skia-pack (`script/build.py`: expat, libjpeg-turbo, libpng, libwebp, zlib, HarfBuzz and ICU built from Skia's own copies)
with Skia's defaults for the iPhone (`gn/skia.gni`: Wuffs, piex and the DNG SDK on, FreeType off). On Android, Compose
draws with the phone's own Skia, which is part of Android and not shipped by the app.
