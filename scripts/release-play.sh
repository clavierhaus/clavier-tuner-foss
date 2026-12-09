#!/usr/bin/env bash
#
# release-play.sh -- Clavier Tuner to Google Play (Peter, 9 Dec 2026: "We need to get started publishing the apps on Play
# and App store. Play first."), run on the X1 after the F-Droid release of the same version.
#
#   ./scripts/release-play.sh                      the App Bundle of the released version to internal testing, with the
#                                                  store listing and graphics; nothing sent for review
#   ./scripts/release-play.sh --track production   the same bundle to production, as a draft
#   ./scripts/release-play.sh --track production --submit
#                                                  and sent for review (with Managed publishing on, Peter publishes)
#   ./scripts/release-play.sh --bundle-only        build and sign the bundle, upload nothing: the first bundle of the app
#                                                  goes up by hand in Play Console, which takes no first bundle by its API
#   ./scripts/release-play.sh --make-upload-key    once: the upload key, and its certificate for Play Console
#   ./scripts/release-play.sh --pepk PEPK.jar ENCRYPTION_KEY.pem
#                                                  once: the app signing key, encrypted for Play App Signing
#
# The keys (Peter, 9 Dec 2026, asked which key Play signs with: "Our F-Droid key"):
#   - the APP SIGNING KEY is the key that signs the GitHub and F-Droid APKs (androidApp/keystore.properties, as
#     release.sh reads it). Play is given a copy of it once, encrypted by Google's PEPK tool (--pepk), so the copies on
#     Play, F-Droid and GitHub are one app: a phone moves between them without an uninstall, which would delete a tuning
#     in progress. The choice cannot be changed after the first release on Play.
#   - the UPLOAD KEY only proves to Google that a bundle comes from us, and Google can replace it if it is lost. It is
#     its own key, made once by --make-upload-key, kept with its passwords in Clavierhaus/Google beside the repositories,
#     never in a repository.
#
# What a release does:
#   1. checks: the tag vX.Y.Z of the versionName exists (release.sh made it for F-Droid), the upload key and
#      the service-account key are where they belong, the listing files pass scripts/play.py --check;
#   2. builds :androidApp:bundleRelease in a FRESH worktree of the tag, as release.sh builds the APK, so the bundle holds
#      exactly the F-Droid release's code; signs it with the upload key (jarsigner, SHA-256), verifies the signature;
#   3. scripts/play.py: the listing, the graphics, the bundle and its R8 mapping, the release on the track.
#
set -euo pipefail
B=$'\033[1m'; X=$'\033[0m'
ok()  { printf '  %sok%s %s\n' "$B" "$X" "$*"; }
die() { printf '  %sx%s  %s\n' "$B" "$X" "$*" >&2; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]:-$0}")" && pwd)"
ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$ROOT"
GRADLE="androidApp/build.gradle.kts"
VERSION="$(sed -n 's/.*versionName = "\(.*\)"/\1/p' "$GRADLE")"
CODE="$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' "$GRADLE")"
TAG="v$VERSION"
KEYS="$(cd "$ROOT/.." && pwd)/Clavierhaus/Google"
UPLOAD_PROPS="$KEYS/clavier-tuner-upload.properties"
SIGNING_PROPS="androidApp/keystore.properties"

prop() { sed -n "s/^$2=//p" "$1" | head -n1; }

TRACK=internal; SUBMIT=""; BUNDLE_ONLY=""; MODE=release
while [ $# -gt 0 ]; do
  case "$1" in
    --track) TRACK="$2"; shift 2 ;;
    --submit) SUBMIT=--submit; shift ;;
    --bundle-only) BUNDLE_ONLY=1; shift ;;
    --make-upload-key) MODE=make-upload-key; shift ;;
    --pepk) MODE=pepk; PEPK_JAR="${2:-}"; PEPK_PEM="${3:-}"; shift $(( $# >= 3 ? 3 : $# )) ;;
    *) die "unknown argument $1 (see the head of this script)" ;;
  esac
done

if [ "$MODE" = make-upload-key ]; then
  # once. keytool asks for the passwords and the name on the certificate; they are written to the properties file,
  # readable by Peter alone, beside the key.
  command -v keytool >/dev/null || die "keytool not found (it comes with the JDK)"
  [ -e "$UPLOAD_PROPS" ] && die "$UPLOAD_PROPS exists already: the upload key is made once"
  mkdir -p "$KEYS"; chmod 700 "$KEYS"
  STORE="$KEYS/clavier-tuner-upload.jks"
  read -r -s -p "  a password for the upload key (at least 6 characters): " PW; echo
  [ ${#PW} -ge 6 ] || die "too short"
  export CT_PW="$PW"
  keytool -genkeypair -v -keystore "$STORE" -storetype PKCS12 -alias upload -keyalg RSA -keysize 4096 -validity 10000 \
    -storepass:env CT_PW -keypass:env CT_PW -dname "CN=Clavierhaus GmbH, O=Clavierhaus GmbH, L=Vienna, C=AT"
  umask 077
  printf 'storeFile=%s\nstorePassword=%s\nkeyAlias=upload\nkeyPassword=%s\n' "$STORE" "$PW" "$PW" > "$UPLOAD_PROPS"
  keytool -export -rfc -keystore "$STORE" -storepass:env CT_PW -alias upload -file "$KEYS/upload_certificate.pem"
  unset CT_PW
  ok "upload key $STORE"
  ok "its certificate $KEYS/upload_certificate.pem: Play Console asks for it when the app signing key is given (--pepk)"
  exit 0
fi

if [ "$MODE" = pepk ]; then
  # once, at the first release of the app in Play Console: Play App Signing > "Use a different key" > "Export and upload
  # a key from Java keystore". Play Console gives pepk.jar and encryption_public_key.pem; this runs its command with the
  # F-Droid key. PEPK asks for the keystore's and the key's passwords: they are in androidApp/keystore.properties.
  [ -f "${PEPK_JAR:-}" ] && [ -f "${PEPK_PEM:-}" ] || die "usage: --pepk path/to/pepk.jar path/to/encryption_public_key.pem"
  [ -f "$SIGNING_PROPS" ] || die "$SIGNING_PROPS missing: the F-Droid key is named there"
  STORE="$(prop "$SIGNING_PROPS" storeFile)"; ALIAS="$(prop "$SIGNING_PROPS" keyAlias)"
  [ -f "$STORE" ] || die "the keystore $STORE named in $SIGNING_PROPS is not there"
  # Play takes an RSA key of 2048 bits or more
  export CT_PW="$(prop "$SIGNING_PROPS" storePassword)"
  LISTED="$(keytool -list -v -keystore "$STORE" -alias "$ALIAS" -storepass:env CT_PW)"
  unset CT_PW
  printf '%s\n' "$LISTED" | grep -Ei "public key algorithm|signature algorithm" | sed 's/^/  -- /'
  printf '%s\n' "$LISTED" | grep -q "RSA" || die "the F-Droid key is not RSA; Play App Signing takes RSA keys only"
  mkdir -p tmp
  OUT="$ROOT/tmp/clavier-tuner-signing-key-for-play.zip"
  rm -f "$OUT"
  java -jar "$PEPK_JAR" --keystore="$STORE" --alias="$ALIAS" --output="$OUT" --include-cert --rsa-aes-encryption \
    --encryption-key-path="$PEPK_PEM"
  ok "$OUT: upload it on Play Console's page, with $KEYS/upload_certificate.pem as the upload key's certificate"
  ok "then delete it: rm $OUT"
  exit 0
fi

case "$TRACK" in internal|alpha|beta|production) ;; *) die "--track is internal, alpha (closed testing), beta (open testing) or production" ;; esac
command -v jarsigner >/dev/null || die "jarsigner not found (it comes with the JDK)"
[ -f "$UPLOAD_PROPS" ] || die "no upload key: ./scripts/release-play.sh --make-upload-key, once"
git fetch -q origin --tags
git rev-parse -q --verify "refs/tags/$TAG" >/dev/null || die "no tag $TAG: Play gets the version F-Droid got, after release-fdroid.sh"
python3 scripts/play.py --check >/dev/null || die "scripts/play.py --check failed: run it alone to see why"
ok "$VERSION ($CODE) from $TAG ($(git rev-list -n1 --abbrev-commit "$TAG"))"

printf 'building the App Bundle of %s in a fresh worktree ...\n' "$TAG"
WT="$(mktemp -d "${TMPDIR:-/tmp}/ct-play.XXXXXX")/src"
git worktree add -q --detach "$WT" "$TAG"
[ -f local.properties ] && cp local.properties "$WT/"
( cd "$WT" && ./gradlew -q --no-daemon :androidApp:bundleRelease ) || die "the bundle build failed in $WT"
mkdir -p tmp
AAB="tmp/clavier-tuner-$VERSION.aab"
MAPPING="tmp/clavier-tuner-$VERSION-mapping.txt"
cp "$(ls "$WT"/androidApp/build/outputs/bundle/release/*.aab | head -n1)" "$AAB"
if [ -f "$WT/androidApp/build/outputs/mapping/release/mapping.txt" ]; then
  cp "$WT/androidApp/build/outputs/mapping/release/mapping.txt" "$MAPPING"
else
  MAPPING=""
fi
git worktree remove --force "$WT"; rm -rf "$(dirname "$WT")"

# the passwords go to jarsigner through the environment, never on its command line
export CT_UPLOAD_STOREPASS="$(prop "$UPLOAD_PROPS" storePassword)"
export CT_UPLOAD_KEYPASS="$(prop "$UPLOAD_PROPS" keyPassword)"
jarsigner -keystore "$(prop "$UPLOAD_PROPS" storeFile)" -storepass:env CT_UPLOAD_STOREPASS -keypass:env CT_UPLOAD_KEYPASS \
  -sigalg SHA256withRSA -digestalg SHA-256 "$AAB" "$(prop "$UPLOAD_PROPS" keyAlias)" >/dev/null
unset CT_UPLOAD_STOREPASS CT_UPLOAD_KEYPASS
jarsigner -verify "$AAB" >/dev/null || die "the bundle's signature does not verify"
ok "signed by the upload key: $AAB ($(sha256sum "$AAB" | cut -c1-16)...)"

if [ -n "$BUNDLE_ONLY" ]; then
  ok "nothing uploaded. The first release: Play Console > the app > Test and release > Internal testing > Create new release,"
  ok "set up Play App Signing there (--pepk), then add $AAB"
  exit 0
fi

python3 scripts/play.py --aab "$AAB" ${MAPPING:+--mapping "$MAPPING"} --track "$TRACK" $SUBMIT
