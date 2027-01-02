#!/usr/bin/env python3
"""testflight.py -- what the testers read, and the build to the testers, once Apple has the upload.

Run by the testflight job of .github/workflows/build.yml after the upload (Peter, 10 Nov 2026: "Could you do this as a
release-ios.sh in foss as soon as new things happen?"). It reads no recording and measures nothing: it is release
tooling, as release.sh is. Since 2 Jan 2027 nothing in this repository runs it: the open source app has no testers, and
build.yml only uploads. It stays because appstore.py imports its token and calls, and because an edition's own release
scripts run it from their copy of this repository. In order:

  1. waits until App Store Connect has processed the build just uploaded (its version and build number), up to
     --wait minutes; a build Apple refuses (FAILED, INVALID) stops here;
  2. writes What to Test from <notes>/<locale>.txt for every such file (en-US is required); the file's first line must be
     the version, so notes left from an earlier version are refused rather than shown. The API names the field
     whatsNew, though TestFlight shows it as What to Test: "whatToTest" was refused with 409 on build 175, 10 Nov 2026;
  3. gives the build to every beta group (with --internal-only, to the team's own groups only, never to Beta App Review) that does not take every build by itself, and submits it to Beta App Review
     when an external group is among them and it has not been submitted yet.

Apple reviews one build of a version at a time (25 Nov 2026: 203 refused while 201 was in review). A build refused for
that stands on TestFlight with its notes and the team's own testers, given to the external groups but not yet reviewed
(Peter, 13 Dec 2026, 13:10: "Whenever I do a run either on github or codemagic, a new app release needs to be available as
update on testflight"). Two ways on from there:
  --supersede  an older build of the app waiting for or in Beta App Review is expired and this one submitted in its place,
               so the build Apple approves is the newest. For an app built when Peter starts a run (Plus, the recorder):
               a run while a review waits restarts that review, which is rare there;
  --newest     the catch-up, run on a schedule, nothing built: the newest processed build of the app, if it was never
               submitted, gets What to Test (from --notes, when their first line is its version and it has none), every
               group and Beta App Review, once no other build of the app is in review. For the open source app, built on
               every push: superseding there would restart a first review with every push, and it might never end.

Only the Python standard library and openssl: the App Store Connect token is signed by openssl (ES256) and its DER
signature turned into the raw r||s the token wants. ASC_API overrides the address, for a test against a stand-in.

    testflight.py --key AuthKey_X.p8 --key-id X --issuer Y --bundle-id at.clavierhaus.claviertuner \
                  --version 0.8.0 --build 171 --notes fastlane/metadata/ios/testflight
    testflight.py --key AuthKey_X.p8 --key-id X --issuer Y --bundle-id at.clavierhaus.claviertuner \
                  --newest --notes fastlane/metadata/ios/testflight
"""
import argparse
import base64
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

# lines in the order they happen, also when the log is a pipe (10 Nov 2026: the refusal stood above "processed")
sys.stdout.reconfigure(line_buffering=True)

API = os.environ.get("ASC_API", "https://api.appstoreconnect.apple.com")
WHAT_TO_TEST_MAX = 4000


def b64url(b: bytes) -> str:
    return base64.urlsafe_b64encode(b).rstrip(b"=").decode()


def der_to_raw(der: bytes) -> bytes:
    """ECDSA-Sig-Value ::= SEQUENCE { r INTEGER, s INTEGER } -> r||s, 32 bytes each."""
    def length(i):
        n = der[i]
        if n < 0x80:
            return n, i + 1
        k = n & 0x7F
        return int.from_bytes(der[i + 1:i + 1 + k], "big"), i + 1 + k
    assert der[0] == 0x30, "not a DER sequence"
    _, i = length(1)
    out = b""
    for _ in range(2):
        assert der[i] == 0x02, "not a DER integer"
        n, i = length(i + 1)
        v = der[i:i + n].lstrip(b"\x00")
        assert len(v) <= 32, "integer longer than 32 bytes"
        out += v.rjust(32, b"\x00")
        i += n
    return out


class Asc:
    def __init__(self, key, key_id, issuer):
        self.key, self.key_id, self.issuer = key, key_id, issuer

    def token(self):
        # a fresh token per request: Apple accepts at most twenty minutes, and the wait for processing is longer
        now = int(time.time())
        head = b64url(json.dumps({"alg": "ES256", "kid": self.key_id, "typ": "JWT"}).encode())
        body = b64url(json.dumps({"iss": self.issuer, "iat": now, "exp": now + 600, "aud": "appstoreconnect-v1"}).encode())
        signing = f"{head}.{body}".encode()
        der = subprocess.run(["openssl", "dgst", "-sha256", "-sign", self.key], input=signing, capture_output=True, check=True).stdout
        return f"{head}.{body}.{b64url(der_to_raw(der))}"

    def call(self, method, path, params=None, data=None):
        url = API + path + ("?" + urllib.parse.urlencode(params) if params else "")
        req = urllib.request.Request(url, method=method, data=json.dumps(data).encode() if data is not None else None)
        req.add_header("Authorization", "Bearer " + self.token())
        if data is not None:
            req.add_header("Content-Type", "application/json")
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                raw = r.read()
                return r.status, (json.loads(raw) if raw else {})
        except urllib.error.HTTPError as e:
            raw = e.read()
            try:
                return e.code, json.loads(raw)
            except ValueError:
                return e.code, {"errors": [{"detail": raw.decode(errors="replace")[:300]}]}

    def ok(self, method, path, params=None, data=None):
        status, body = self.call(method, path, params, data)
        if status >= 400:
            sys.exit(f"  x  {method} {path}: {status} {why(body)}")
        return body


def why(body):
    return "; ".join(e.get("detail") or e.get("title") or str(e) for e in body.get("errors", [])) or json.dumps(body)[:300]


def notes(directory, version, strict=True):
    """What to Test per locale. strict: a note of another version or a missing en-US stops the run; otherwise (the
    catch-up) they leave the build without notes from here, and None says so."""
    def refuse(line):
        if strict:
            sys.exit(line)
        print(line.replace("  x  ", "  .. ", 1) + " (none written here)")
        return None
    found = {}
    for name in sorted(os.listdir(directory)):
        if not name.endswith(".txt"):
            continue
        text = open(os.path.join(directory, name), encoding="utf-8").read().strip()
        first = text.splitlines()[0].strip() if text else ""
        if first != version:
            return refuse(f"  x  {name} is for '{first}', the build is {version}: notes of another version are not sent")
        if len(text) > WHAT_TO_TEST_MAX:
            return refuse(f"  x  {name}: {len(text)} characters, TestFlight takes {WHAT_TO_TEST_MAX}")
        found[name[:-4]] = text
    if "en-US" not in found:
        return refuse(f"  x  {directory}/en-US.txt missing")
    return found


# where Beta App Review stands for external testers (BuildBetaDetail.externalBuildState)
IN_REVIEW = ("WAITING_FOR_BETA_REVIEW", "IN_BETA_REVIEW")
OPEN = ("BETA_APPROVED", "READY_FOR_BETA_TESTING", "IN_BETA_TESTING")
NOT_SUBMITTED = "READY_FOR_BETA_SUBMISSION"


def app_of(asc, bundle_id):
    apps = [x for x in asc.ok("GET", "/v1/apps", {"filter[bundleId]": bundle_id})["data"]
            if (x.get("attributes") or {}).get("bundleId") == bundle_id]
    if not apps:
        sys.exit(f"  x  no app {bundle_id} in App Store Connect")
    return apps[0]["id"]


def recent(asc, app, limit=20):
    """The app's newest processed builds that have not expired, newest first: id, number, version, uploaded, and the
    external state, read as scripts/review-state.py of the recorder reads them."""
    body = asc.ok("GET", "/v1/builds", {"filter[app]": app, "filter[expired]": "false", "filter[processingState]": "VALID",
                                        "sort": "-uploadedDate", "limit": limit, "include": "preReleaseVersion,buildBetaDetail"})
    included = {(x["type"], x["id"]): x.get("attributes") or {} for x in body.get("included", [])}

    def linked(b, name, kind):
        ref = ((b.get("relationships") or {}).get(name) or {}).get("data")
        return included.get((kind, ref["id"]), {}) if ref else {}
    out = []
    for b in body.get("data", []):
        at = b.get("attributes") or {}
        out.append({"id": b["id"], "number": at.get("version"), "uploaded": at.get("uploadedDate") or "",
                    "version": linked(b, "preReleaseVersion", "preReleaseVersions").get("version", "?"),
                    "external": linked(b, "buildBetaDetail", "buildBetaDetails").get("externalBuildState", "?")})
    return out


def write_notes(asc, build, texts):
    have = {x["attributes"]["locale"]: x for x in asc.ok("GET", f"/v1/builds/{build}/betaBuildLocalizations")["data"]}
    for locale, text in texts.items():
        if locale in have:
            asc.ok("PATCH", f"/v1/betaBuildLocalizations/{have[locale]['id']}",
                   data={"data": {"type": "betaBuildLocalizations", "id": have[locale]["id"], "attributes": {"whatsNew": text}}})
        else:
            asc.ok("POST", "/v1/betaBuildLocalizations",
                   data={"data": {"type": "betaBuildLocalizations", "attributes": {"locale": locale, "whatsNew": text},
                                  "relationships": {"build": {"data": {"type": "builds", "id": build}}}}})
        print(f"  ok What to Test, {locale}")


def has_notes(asc, build):
    return any((x["attributes"].get("whatsNew") or "").strip()
               for x in asc.ok("GET", f"/v1/builds/{build}/betaBuildLocalizations")["data"])


def submit(asc, app, build, supersede, lenient):
    """Beta App Review for the build. Refused because another build of the version is in review: with supersede, the
    older ones waiting there are expired and the build submitted in their place; without, it waits for the catch-up.
    lenient (the catch-up): any other refusal is said and left for its next run, not a failed run."""
    sent = asc.ok("GET", "/v1/betaAppReviewSubmissions", {"filter[build]": build})["data"]
    if sent:
        print(f"  ok Beta App Review: {sent[0]['attributes'].get('betaReviewState', 'submitted')}")
        return
    request = {"data": {"type": "betaAppReviewSubmissions", "relationships": {"build": {"data": {"type": "builds", "id": build}}}}}
    for attempt in range(4):
        status, body = asc.call("POST", "/v1/betaAppReviewSubmissions", data=request)
        if status < 400:
            print("  ok Beta App Review: submitted (external testers get it once Apple approves)")
            return
        busy = status == 422 and "in beta review" in why(body).lower()
        if not busy:
            line = f"POST /v1/betaAppReviewSubmissions: {status} {why(body)}"
            if lenient:
                print(f"  .. Beta App Review: not submitted, {line}")
                return
            sys.exit(f"  x  {line}")
        if not supersede:
            print(f"  .. Beta App Review: not submitted, {why(body)}; the catch-up submits the newest build once that "
                  "review is done")
            return
        if attempt == 0:
            builds = recent(asc, app)
            mine = next((b for b in builds if b["id"] == build), None)
            older = [b for b in builds if b["id"] != build and b["external"] in IN_REVIEW
                     and mine is not None and b["uploaded"] < mine["uploaded"]]
            if not older:
                print(f"  .. Beta App Review: not submitted, {why(body)}; no older build of the app waits there to give way")
                return
            for b in older:
                asc.ok("PATCH", f"/v1/builds/{b['id']}", data={"data": {"type": "builds", "id": b["id"], "attributes": {"expired": True}}})
                print(f"  ok {b['version']} ({b['number']}) expired: it stood in Beta App Review ({b['external']}), this "
                      "newer build takes its place")
        time.sleep(20)
    sys.exit(f"  x  POST /v1/betaAppReviewSubmissions: still {why(body)} after the older builds expired")


def give(asc, app, build, internal_only, supersede, lenient):
    """The build to every beta group that does not take every build by itself (external ones skipped with
    internal_only), then Beta App Review when an external group is among them."""
    groups = asc.ok("GET", "/v1/betaGroups", {"filter[app]": app, "limit": 200})["data"]
    external = False
    for g in groups:
        at = g["attributes"]
        if at.get("isInternalGroup") and at.get("hasAccessToAllBuilds"):
            print(f"  ok {at['name']}: takes every build by itself")
            continue
        if internal_only and not at.get("isInternalGroup"):
            print(f"  .. {at['name']}: external, passed over (--internal-only)")
            continue
        asc.ok("POST", f"/v1/betaGroups/{g['id']}/relationships/builds", data={"data": [{"type": "builds", "id": build}]})
        print(f"  ok {at['name']}: build given")
        external |= not at.get("isInternalGroup")
    if not groups:
        print("  .. no tester group in App Store Connect: the build waits there")
    if external:
        submit(asc, app, build, supersede, lenient)


def newest(asc, app, notes_dir, supersede):
    """The catch-up: the newest processed build to every tester, if it was never submitted and nothing blocks it."""
    builds = recent(asc, app)
    if not builds:
        print("  .. no processed build on TestFlight")
        return
    b = builds[0]
    label = f"{b['version']} ({b['number']})"
    if b["external"] in IN_REVIEW:
        print(f"  ok {label}: in Beta App Review ({b['external']})")
        return
    if b["external"] in OPEN:
        print(f"  ok {label}: external testers have it ({b['external']})")
        return
    if b["external"] != NOT_SUBMITTED:
        print(f"  .. {label}: {b['external']}, nothing to do from here")
        return
    blocking = [x for x in builds[1:] if x["external"] in IN_REVIEW]
    if blocking and not supersede:
        print(f"  .. {label}: not submitted yet; {blocking[0]['version']} ({blocking[0]['number']}) is in Beta App Review "
              f"({blocking[0]['external']}), the next look tries again")
        return
    print(f"  .. {label}: never submitted, now")
    if notes_dir and not has_notes(asc, b["id"]):
        texts = notes(notes_dir, b["version"], strict=False)
        if texts:
            write_notes(asc, b["id"], texts)
    give(asc, app, b["id"], internal_only=False, supersede=supersede, lenient=True)


def main():
    a = argparse.ArgumentParser()
    a.add_argument("--key", required=True)
    a.add_argument("--key-id", required=True)
    a.add_argument("--issuer", required=True)
    a.add_argument("--bundle-id", required=True)
    a.add_argument("--version", help="the build's version (not with --newest)")
    a.add_argument("--build", help="the build's number (not with --newest)")
    a.add_argument("--notes", help="the folder of What to Test, <locale>.txt; required but with --newest")
    a.add_argument("--internal-only", action="store_true",
                   help="give the build to the team's own (internal) groups only: an external group is passed over and "
                        "nothing goes to Beta App Review, for an app kept private")
    a.add_argument("--supersede", action="store_true",
                   help="when Beta App Review is busy with an older build of the app, expire that build and submit this one")
    a.add_argument("--newest", action="store_true",
                   help="the catch-up: nothing uploaded, the newest processed build to every tester if it was never submitted")
    a.add_argument("--wait", type=float, default=45, help="minutes to wait for Apple's processing")
    a.add_argument("--poll", type=float, default=30, help="seconds between two looks")
    o = a.parse_args()
    if o.newest:
        if o.internal_only or o.version or o.build:
            sys.exit("  x  --newest takes the newest build itself: no --version, --build or --internal-only")
        asc = Asc(o.key, o.key_id, o.issuer)
        newest(asc, app_of(asc, o.bundle_id), o.notes, o.supersede)
        return
    if not (o.version and o.build and o.notes):
        sys.exit("  x  --version, --build and --notes are needed, or --newest")
    texts = notes(o.notes, o.version)       # refused before anything is asked of Apple
    asc = Asc(o.key, o.key_id, o.issuer)
    app = app_of(asc, o.bundle_id)

    # 1. the build, once processed
    deadline = time.time() + o.wait * 60
    build = None
    while True:
        found = asc.ok("GET", "/v1/builds", {"filter[app]": app, "filter[version]": o.build,
                                              "filter[preReleaseVersion.version]": o.version, "limit": 1})["data"]
        state = found[0]["attributes"].get("processingState") if found else "not there yet"
        if state == "VALID":
            build = found[0]["id"]
            break
        if state in ("FAILED", "INVALID"):
            sys.exit(f"  x  Apple's processing of {o.version} ({o.build}): {state}")
        if time.time() > deadline:
            sys.exit(f"  x  {o.version} ({o.build}) still {state} after {o.wait:g} minutes: uploaded, notes not set")
        print(f"  .. {o.version} ({o.build}): {state}", flush=True)
        time.sleep(o.poll)
    print(f"  ok {o.version} ({o.build}) processed")

    # 2. What to Test, per language
    write_notes(asc, build, texts)

    # 3. the testers, and Beta App Review
    give(asc, app, build, o.internal_only, o.supersede, lenient=False)


if __name__ == "__main__":
    main()
