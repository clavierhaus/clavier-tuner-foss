#!/usr/bin/env python3
"""The app icon, written once from one drawing: the strobe over the keys, "clavier tuner" between them.

Peter, 15 Dec 2026, of the white C and the two-line wordmark ("I see them as placeholders. For publishing we should
create something more suitable and recognizable"), chose the strobe over a piano octave and asked for the name in the
space between; 12:43, of the first drawing's four: "Es müssen 5 schwarze Tasten sein." The name is DejaVu Serif Bold, as the hub's wordmark, the "vie" in the app's orange, drawn as outlines.

Writes, from the geometry below (a 100 x 100 tile):
  androidApp/src/main/res/drawable/ic_launcher_foreground.xml   the adaptive icon's foreground, in colour
  androidApp/src/main/res/drawable/ic_launcher_monochrome.xml   the same shapes in one colour, for themed icons
  iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/icon-1024.png   1024 x 1024, no alpha
  fastlane/metadata/android/en-US/images/icon.png                  512 x 512, with alpha (Google Play, F-Droid)
Needs fontTools, DejaVu Serif Bold and rsvg-convert. Run: python3 scripts/icon.py
"""
import os, subprocess, sys
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"
ORANGE, WHITE, BLACK = "#FF9630", "#FFFFFF", "#000000"
LEFT, WIDTH = 14.0, 72.0            # the content's column in the tile
STROBE_Y, STROBE_H = 12.0, 18.0     # eight bars, 5 wide, every 9
BASELINE = 48.5                     # of the name
KEYS_Y, KEYS_H, BLACK_H = 58.0, 28.0, 17.0


def rect(x, y, w, h):
    return f"M{x:.2f} {y:.2f}h{w:.2f}v{h:.2f}h{-w:.2f}z"


def strobe():
    return "".join(rect(17 + 9 * i, STROBE_Y, 5, STROBE_H) for i in range(8))


def keys():
    """One octave, C to B: seven white keys with their gaps, and the five black keys cut out, two and three. No shape
    overlaps another, so one colour draws it."""
    white = WIDTH / 7
    gaps = [(LEFT + white * i - 0.6, LEFT + white * i + 0.6) for i in range(1, 7)]
    blacks = [(LEFT + white * i - 3, LEFT + white * i + 3) for i in (1, 2, 4, 5, 6)]

    def row(cuts, y, h):
        out, x = "", LEFT
        for a, b in sorted(cuts):
            if a > x:
                out += rect(x, y, a - x, h)
            x = max(x, b)
        if x < LEFT + WIDTH:
            out += rect(x, y, LEFT + WIDTH - x, h)
        return out

    merged = []                       # a gap under a black key is part of that cut
    for a, b in sorted(gaps + blacks):
        if merged and a <= merged[-1][1]:
            merged[-1] = (merged[-1][0], max(merged[-1][1], b))
        else:
            merged.append((a, b))
    return row(merged, KEYS_Y, BLACK_H) + row(gaps, KEYS_Y + BLACK_H, KEYS_H - BLACK_H)


def name():
    """The three parts of the name as outlines, scaled to the column's width: (path, colour) each."""
    font = TTFont(FONT)
    glyphs, cmap, hmtx = font.getGlyphSet(), font.getBestCmap(), font["hmtx"]
    parts = [("cla", WHITE), ("vie", ORANGE), ("r tuner", WHITE)]
    total = sum(hmtx[cmap[ord(c)]][0] for text, _ in parts for c in text)
    s = WIDTH / total
    out, x = [], 0
    for text, colour in parts:
        pen = SVGPathPen(glyphs, lambda v: f"{v:.2f}")
        for c in text:
            g = cmap[ord(c)]
            glyphs[g].draw(TransformPen(pen, (s, 0, 0, -s, LEFT + x * s, BASELINE)))
            x += hmtx[g][0]
        out.append((pen.getCommands(), colour))
    return out


def shapes():
    return [(strobe(), ORANGE)] + name() + [(keys(), WHITE)]


def vector(colours):
    # The adaptive icon's layer is 108 dp with only its middle sure to be seen under every mask: the tile is drawn at
    # 0.61 of the layer about its centre, so the corners of the strobe and the keys stay inside a round mask.
    k = 108 * 0.61 / 100
    off = 54 - 50 * k
    paths = "".join(
        f'        <path android:fillColor="{(c if colours else WHITE).replace("#", "#FF")}" android:pathData="{d}" />\n'
        for d, c in shapes())
    return ('<?xml version="1.0" encoding="utf-8"?>\n<!-- Written by scripts/icon.py: change the drawing there. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="108dp"\n    android:height="108dp"\n'
            '    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
            f'    <group android:scaleX="{k:.4f}" android:scaleY="{k:.4f}" android:translateX="{off:.3f}" android:translateY="{off:.3f}">\n'
            f'{paths}    </group>\n</vector>\n')


def png(path, size, alpha):
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 100 100">'
           f'<rect width="100" height="100" fill="{BLACK}"/>'
           + "".join(f'<path fill="{c}" d="{d}"/>' for d, c in shapes()) + "</svg>")
    subprocess.run(["rsvg-convert", "-o", path], input=svg.encode(), check=True)
    if not alpha:                     # the App Store refuses an icon with an alpha channel
        subprocess.run(["convert", path, "-alpha", "off", f"PNG24:{path}"], check=True)
    else:                             # Google Play asks for 32 bit
        subprocess.run(["convert", path, f"PNG32:{path}"], check=True)


def main():
    res = os.path.join(ROOT, "androidApp/src/main/res/drawable")
    with open(os.path.join(res, "ic_launcher_foreground.xml"), "w") as f:
        f.write(vector(True))
    with open(os.path.join(res, "ic_launcher_monochrome.xml"), "w") as f:
        f.write(vector(False))
    png(os.path.join(ROOT, "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/icon-1024.png"), 1024, False)
    png(os.path.join(ROOT, "fastlane/metadata/android/en-US/images/icon.png"), 512, True)


if __name__ == "__main__":
    sys.exit(main())
