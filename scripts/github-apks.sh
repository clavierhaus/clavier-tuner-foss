#!/usr/bin/env bash
# Takes the APK out of every GitHub release whose version F-Droid already publishes, and out of every older one
# (Peter, 26 Dec 2026, 21:34: "I want to remove the ready apks from the github foss page. We have Play Store and
# F-Droid and that's enough").
#
# A release keeps its APK until F-Droid lists that version: F-Droid rebuilds each version from its tag and then
# publishes the signed APK it downloads from that release (fdroid/at.clavierhaus.claviertuner.yml, Binaries:), so an
# APK taken out too early stops F-Droid's build of it. The releases, their notes and the tags stay.
#
# Run on the X1, which publishes (a cloud session may not change releases): by hand, and by release-fdroid.sh after
# each release.
#
#   ./scripts/github-apks.sh          take out what F-Droid already has
#   ./scripts/github-apks.sh --dry    only say what it would take out
set -euo pipefail
REPO=clavierhaus/clavier-tuner-foss
APP=at.clavierhaus.claviertuner
DRY=0
[ "${1:-}" = "--dry" ] && DRY=1

newest="$(curl -fsS "https://f-droid.org/api/v1/packages/$APP" | python3 -c '
import json, sys
p = json.load(sys.stdin)["packages"]
print(max(p, key=lambda x: x["versionCode"])["versionName"])')"
echo "  F-Droid publishes up to $newest"

gh api --paginate "repos/$REPO/releases?per_page=100" \
  --jq '.[] | .assets[] | select(.name | test("^clavier-tuner-.*\\.apk$")) | "\(.id) \(.name)"' |
while read -r id name; do
  v="${name#clavier-tuner-}"; v="${v%.apk}"
  # numbers compared as numbers (1.10.0 is newer than 1.9.0); a name that is not plain numbers is kept
  if python3 -c 'import sys; a, b = (tuple(int(x) for x in s.split(".")) for s in sys.argv[1:3]); sys.exit(0 if a <= b else 1)' \
       "$v" "$newest" 2>/dev/null; then
    if [ "$DRY" -eq 1 ]; then
      echo "  would take out $name"
    else
      gh api -X DELETE "repos/$REPO/releases/assets/$id" >/dev/null && echo "  took out $name"
    fi
  else
    echo "  kept $name (F-Droid has not published $v yet)"
  fi
done
