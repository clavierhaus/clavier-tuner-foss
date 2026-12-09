#!/usr/bin/env python3
"""play.py -- Clavier Tuner on Google Play, from the files in this repository.

Peter, 9 Dec 2026: "We need to get started publishing the apps on Play and App store. Play first." Release tooling, as
appstore.py is: it reads no recording and measures nothing. Run on the X1, by release-play.sh or alone. In order:

  1. a Google token from the service account's key (a JSON file), signed by openssl (RS256): PLAY_KEY names the file;
     without it the newest service-account JSON in Clavierhaus/Google beside the repositories, else in ~/Downloads;
  2. one edit of the app (at.clavierhaus.claviertuner), which must exist in Play Console already: Google takes the first
     bundle of a new app only through Play Console's own page;
  3. the store listing in every language under fastlane/metadata/android/<locale>/ (title, short_description,
     full_description; en-US, de-DE, fr-FR), the same files F-Droid reads;
  4. the graphics of en-US, which Play shows in every language that has none of its own: icon.png (512x512, with alpha),
     featureGraphic.png (1024x500), and phoneScreenshots/*.png. F-Droid's screenshots are wider than Play takes (Play: the
     long side at most twice the short side; ours 2992x1344), so each is padded with black above and below to 16:9 here,
     as it is uploaded; the files in the repository are not changed;
  5. with --aab, the bundle (signed by the upload key, release-play.sh), its R8 mapping with --mapping, and a release of
     it on the track (--track: internal, alpha = closed testing, beta = open testing, production), named by its
     versionName, with the notes of changelogs/<versionCode>.txt in each language that has them;
  6. the edit committed. Without --submit nothing is sent for review: the changes wait in Play Console's Publishing
     overview, and a production release stays a draft. With --submit they are sent for review; a release on production is
     published when Google approves it, unless Managed publishing is on in Play Console (recommended: then Peter
     publishes by hand, as on the App Store).

Every step reads before it writes, so a second run changes only what differs.

    python3 scripts/play.py --check                       the files only, no network
    python3 scripts/play.py                               the listing and graphics, nothing sent for review
    python3 scripts/play.py --aab X.aab --mapping M.txt   and the bundle to internal testing
    python3 scripts/play.py --aab X.aab --track production --submit

Only the Python standard library and openssl, as testflight.py. Unverified until its first run against Google Play
(9 Dec 2026): the calls are those of the Google Play Developer API v3 as documented that day.
"""
import argparse
import base64
import glob
import hashlib
import json
import os
import struct
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request
import zlib

sys.stdout.reconfigure(line_buffering=True)
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
PACKAGE = "at.clavierhaus.claviertuner"
META = os.path.join(ROOT, "fastlane", "metadata", "android")
LOCALES = ["en-US", "de-DE", "fr-FR"]
GRAPHICS_LOCALE = "en-US"
API = os.environ.get("PLAY_API", "https://androidpublisher.googleapis.com")
SCOPE = "https://www.googleapis.com/auth/androidpublisher"
TRACKS = ["internal", "alpha", "beta", "production"]
# Play's limits, Play Console Help "Add preview assets" and "Create and set up your app", read 9 Dec 2026
LIMITS = {"title.txt": 30, "short_description.txt": 80, "full_description.txt": 4000}
NOTES_LIMIT = 500


def ok(msg):
    print(f"  \033[1mok\033[0m {msg}")


def say(msg):
    print(f"  -- {msg}")


def die(msg):
    print(f"  \033[1mx\033[0m  {msg}", file=sys.stderr)
    sys.exit(1)


def read(*parts):
    path = os.path.join(*parts)
    if not os.path.isfile(path):
        return None
    with open(path, encoding="utf-8") as f:
        return f.read().strip()


def gradle(field):
    text = read(ROOT, "androidApp", "build.gradle.kts")
    for line in text.splitlines():
        line = line.strip()
        if line.startswith(f"{field} = "):
            return line.split("=", 1)[1].strip().strip('"')
    die(f"{field} not found in androidApp/build.gradle.kts")


# -- PNG, by the standard library ------------------------------------------------------------------------------------

def chunks(data):
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a PNG")
    i = 8
    while i < len(data):
        n = struct.unpack(">I", data[i:i + 4])[0]
        yield data[i + 4:i + 8], data[i + 8:i + 8 + n]
        i += 12 + n


def chunk(kind, body):
    return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body) & 0xFFFFFFFF)


def header(data):
    """(width, height, bit depth, colour type, interlace) of a PNG."""
    for kind, body in chunks(data):
        if kind == b"IHDR":
            w, h, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            return w, h, depth, ctype, interlace
    raise ValueError("no IHDR")


def pad_to_16_9(data):
    """The screenshot with black rows added above and below so that it stands 16:9, its pixels untouched.

    No pixel is decoded: a PNG's rows are filtered against the row above, and the first row's "row above" is all zeros
    by the standard (PNG 9.2). A black row of 8-bit RGB is all zeros, so the first row of the picture decodes the same
    under black rows as at the top, and the rows below are filtered against their own neighbours, as before. Taller
    than 16:9 already, or not 8-bit RGB without interlace, it is refused, never converted."""
    w, h, depth, ctype, interlace = header(data)
    if (depth, ctype, interlace) != (8, 2, 0):
        raise ValueError(f"{w}x{h}: only 8-bit RGB without interlace is padded (depth {depth}, type {ctype}, interlace {interlace})")
    tall = -(-w * 9 // 16)
    if tall < h:
        raise ValueError(f"{w}x{h} is taller than 16:9; nothing to pad")
    row = 1 + 3 * w
    raw = zlib.decompress(b"".join(body for kind, body in chunks(data) if kind == b"IDAT"))
    if len(raw) != row * h:
        raise ValueError(f"{w}x{h}: {len(raw)} bytes of rows, {row * h} expected")
    above = (tall - h) // 2
    below = tall - h - above
    rows = bytes(row * above) + raw + bytes(row * below)
    out = [b"\x89PNG\r\n\x1a\n"]
    idat_written = False
    for kind, body in chunks(data):
        if kind == b"IHDR":
            out.append(chunk(kind, struct.pack(">II", w, tall) + body[8:]))
        elif kind == b"IDAT":
            if not idat_written:
                out.append(chunk(b"IDAT", zlib.compress(rows, 9)))
                idat_written = True
        else:
            out.append(chunk(kind, body))
    return b"".join(out)


def graphics():
    """[(image type, [png bytes])] for Play, en-US, in the order Play shows them."""
    base = os.path.join(META, GRAPHICS_LOCALE, "images")
    out = []
    icon = os.path.join(base, "icon.png")
    with open(icon, "rb") as f:
        data = f.read()
    w, h, depth, ctype, _ = header(data)
    if (w, h) != (512, 512) or (depth, ctype) != (8, 6) or len(data) > 1024 * 1024:
        die(f"icon.png must be 512x512, 32-bit with alpha, at most 1024 KB (it is {w}x{h}, depth {depth}, type {ctype}, {len(data)} bytes)")
    out.append(("icon", [data]))
    feature = os.path.join(base, "featureGraphic.png")
    with open(feature, "rb") as f:
        data = f.read()
    w, h, depth, ctype, _ = header(data)
    if (w, h) != (1024, 500) or ctype != 2:
        die(f"featureGraphic.png must be 1024x500 without alpha (it is {w}x{h}, type {ctype})")
    out.append(("featureGraphic", [data]))
    shots = sorted(glob.glob(os.path.join(base, "phoneScreenshots", "*.png")),
                   key=lambda p: (len(os.path.basename(p)), os.path.basename(p)))
    if not 2 <= len(shots) <= 8:
        die(f"Play takes 2 to 8 phone screenshots; {len(shots)} found")
    padded = []
    for p in shots:
        with open(p, "rb") as f:
            data = f.read()
        w, h, _, _, _ = header(data)
        if max(w, h) > 2 * min(w, h):
            data = pad_to_16_9(data)
            w, h, _, _, _ = header(data)
        if not (320 <= min(w, h) and max(w, h) <= 3840 and max(w, h) <= 2 * min(w, h)) or len(data) > 8 * 1024 * 1024:
            die(f"{os.path.basename(p)}: {w}x{h}, {len(data)} bytes is outside Play's screenshot limits")
        padded.append(data)
    out.append(("phoneScreenshots", padded))
    return out


def listing(locale):
    d = os.path.join(META, locale)
    texts = {}
    for name, limit in LIMITS.items():
        t = read(d, name)
        if t is None:
            return None
        if len(t) > limit:
            die(f"{locale}/{name}: {len(t)} characters, Play takes {limit}")
        texts[name] = t
    return {"language": locale, "title": texts["title.txt"], "shortDescription": texts["short_description.txt"],
            "fullDescription": texts["full_description.txt"]}


def notes(code):
    out = []
    for locale in LOCALES:
        t = read(META, locale, "changelogs", f"{code}.txt")
        if t is None:
            continue
        if len(t) > NOTES_LIMIT:
            die(f"{locale}/changelogs/{code}.txt: {len(t)} characters, Play takes {NOTES_LIMIT}")
        out.append({"language": locale, "text": t})
    if not any(n["language"] == "en-US" for n in out):
        die(f"no en-US/changelogs/{code}.txt: the release needs its notes")
    return out


# -- Google ----------------------------------------------------------------------------------------------------------

def key_file():
    named = os.environ.get("PLAY_KEY")
    if named:
        return named
    places = [os.path.join(os.path.dirname(ROOT), "Clavierhaus", "Google"), os.path.expanduser("~/Downloads")]
    for place in places:
        found = []
        for p in glob.glob(os.path.join(place, "*.json")):
            try:
                with open(p, encoding="utf-8") as f:
                    j = json.load(f)
            except (OSError, ValueError):
                continue
            if isinstance(j, dict) and j.get("type") == "service_account" and "private_key" in j:
                found.append(p)
        if found:
            return max(found, key=os.path.getmtime)
    die("no service-account key: set PLAY_KEY, or put the JSON from Google Cloud into Clavierhaus/Google beside the repositories")


def b64url(b):
    return base64.urlsafe_b64encode(b).rstrip(b"=").decode()


class Play:
    def __init__(self, path):
        with open(path, encoding="utf-8") as f:
            self.sa = json.load(f)
        self.access = None
        self.edit = None

    def token(self):
        if self.access:
            return self.access
        now = int(time.time())
        aud = self.sa.get("token_uri", "https://oauth2.googleapis.com/token")
        head = b64url(json.dumps({"alg": "RS256", "typ": "JWT"}).encode())
        claims = b64url(json.dumps({"iss": self.sa["client_email"], "scope": SCOPE, "aud": aud,
                                    "iat": now, "exp": now + 3600}).encode())
        signing = f"{head}.{claims}".encode()
        fd, pem = tempfile.mkstemp(suffix=".pem")
        try:
            os.fchmod(fd, 0o600)
            with os.fdopen(fd, "w") as f:
                f.write(self.sa["private_key"])
            sig = subprocess.run(["openssl", "dgst", "-sha256", "-sign", pem], input=signing,
                                 capture_output=True, check=True).stdout
        finally:
            os.unlink(pem)
        body = urllib.parse.urlencode({"grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer",
                                       "assertion": f"{signing.decode()}.{b64url(sig)}"}).encode()
        with urllib.request.urlopen(urllib.request.Request(aud, data=body), timeout=60) as r:
            self.access = json.load(r)["access_token"]
        return self.access

    def call(self, method, path, params=None, body=None, data=None, ctype=None, upload=False):
        base = f"{API}/upload/androidpublisher/v3/applications/{PACKAGE}" if upload else \
            f"{API}/androidpublisher/v3/applications/{PACKAGE}"
        q = dict(params or {})
        if upload:
            q["uploadType"] = "media"
        url = base + path + ("?" + urllib.parse.urlencode(q) if q else "")
        headers = {"Authorization": f"Bearer {self.token()}"}
        if body is not None:
            data = json.dumps(body).encode()
            ctype = "application/json"
        if ctype:
            headers["Content-Type"] = ctype
        req = urllib.request.Request(url, data=data, method=method, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=600) as r:
                raw = r.read()
                return r.status, (json.loads(raw) if raw else {})
        except urllib.error.HTTPError as e:
            raw = e.read()
            try:
                return e.code, json.loads(raw)
            except ValueError:
                return e.code, {"error": {"message": raw.decode(errors="replace")}}

    def ok(self, method, path, **kw):
        status, j = self.call(method, path, **kw)
        if status >= 300:
            die(f"{method} {path}: {status} {why(j)}")
        return j

    def e(self, path=""):
        return f"/edits/{self.edit}{path}"


def why(j):
    return (j.get("error") or {}).get("message", json.dumps(j)[:400])


def sha256(b):
    return hashlib.sha256(b).hexdigest()


def main():
    ap = argparse.ArgumentParser(description="Clavier Tuner on Google Play")
    ap.add_argument("--check", action="store_true", help="the files only, no network")
    ap.add_argument("--aab", help="the signed App Bundle to release")
    ap.add_argument("--mapping", help="R8's mapping.txt of that bundle")
    ap.add_argument("--track", default="internal", choices=TRACKS)
    ap.add_argument("--submit", action="store_true", help="send the changes for review")
    ap.add_argument("--no-listing", action="store_true", help="leave the store listing and graphics as they are")
    a = ap.parse_args()

    version, code = gradle("versionName"), int(gradle("versionCode"))
    texts = [t for t in (listing(loc) for loc in LOCALES) if t]
    if not any(t["language"] == "en-US" for t in texts):
        die("no en-US listing under fastlane/metadata/android/en-US")
    ok(f"listing in {', '.join(t['language'] for t in texts)}")
    images = graphics()
    ok("graphics: " + ", ".join(f"{k} {len(v)}" for k, v in images))
    release_notes = notes(code) if a.aab or a.check else None
    if release_notes:
        ok(f"notes of {version} ({code}) in {', '.join(n['language'] for n in release_notes)}")
    if a.check:
        ok("checked; nothing sent")
        return

    play = Play(key_file())
    play.edit = play.ok("POST", "/edits", body={})["id"]
    ok(f"edit {play.edit}")

    if not a.no_listing:
        for t in texts:
            path = play.e(f"/listings/{t['language']}")
            status, cur = play.call("GET", path)
            have = {k: cur.get(k) for k in ("title", "shortDescription", "fullDescription")} if status == 200 else {}
            want = {k: t[k] for k in ("title", "shortDescription", "fullDescription")}
            if have == want:
                ok(f"{t['language']}: listing as it is")
            else:
                play.ok("PUT", path, body=t)
                ok(f"{t['language']}: listing written")
        for kind, files in images:
            path = play.e(f"/listings/{GRAPHICS_LOCALE}/{kind}")
            status, cur = play.call("GET", path)
            have = [i.get("sha256") for i in (cur.get("images") or [])] if status == 200 else []
            if have == [sha256(b) for b in files]:
                ok(f"{kind}: as it is")
                continue
            if have:
                play.ok("DELETE", path)
            for b in files:
                play.ok("POST", f"/edits/{play.edit}/listings/{GRAPHICS_LOCALE}/{kind}", data=b, ctype="image/png", upload=True)
            ok(f"{kind}: {len(files)} uploaded")

    if a.aab:
        with open(a.aab, "rb") as f:
            aab = f.read()
        listed = play.ok("GET", play.e("/bundles")).get("bundles") or []
        known = {b.get("sha256"): b.get("versionCode") for b in listed}
        if sha256(aab) in known:
            got = known[sha256(aab)]
            ok(f"bundle already in Play ({got})")
        else:
            got = play.ok("POST", play.e("/bundles"), data=aab, ctype="application/octet-stream", upload=True).get("versionCode")
            ok(f"bundle uploaded ({got})")
        if int(got) != code:
            die(f"the bundle is versionCode {got}; this tree says {code}. Nothing is committed.")
        if a.mapping:
            with open(a.mapping, "rb") as f:
                play.ok("POST", play.e(f"/apks/{code}/deobfuscationFiles/proguard"), data=f.read(),
                        ctype="application/octet-stream", upload=True)
            ok("R8 mapping uploaded")
        status = "completed" if a.track != "production" or a.submit else "draft"
        release = {"name": version, "versionCodes": [str(code)], "status": status, "releaseNotes": release_notes}
        path = play.e(f"/tracks/{a.track}")
        st, j = play.call("PUT", path, body={"track": a.track, "releases": [release]})
        if st >= 300 and "draft app" in why(j):
            # an app that has never been published takes only drafts (Play: "Only releases with status draft may be
            # created on draft app"); Peter rolls the first one out in Play Console
            say(f"Play: {why(j)}")
            release["status"] = status = "draft"
            st, j = play.call("PUT", path, body={"track": a.track, "releases": [release]})
        if st >= 300:
            die(f"PUT {path}: {st} {why(j)}")
        ok(f"{a.track}: {version} ({code}), {status}")

    held = {} if a.submit else {"changesNotSentForReview": "true"}
    status, j = play.call("POST", play.e(":commit"), params=held)
    if status >= 300 and "changesNotSentForReview" in why(j):
        # Play says, for this app, which way its changes must go; the other way is taken and said
        held = {} if held else {"changesNotSentForReview": "true"}
        say(f"Play: {why(j)}")
        status, j = play.call("POST", play.e(":commit"), params=held)
    if status >= 300:
        play.call("DELETE", play.e())
        die(f"commit: {status} {why(j)}")
    if held:
        ok("committed; nothing sent for review: Play Console > Publishing overview > Send changes for review")
    else:
        ok("committed and sent for review")


if __name__ == "__main__":
    main()
