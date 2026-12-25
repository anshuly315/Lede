#!/usr/bin/env bash
# Lede (audit, 24 Dec): one way to make a build that may leave this laptop. It refuses to go on at the first
# thing that is wrong, and it never installs or uploads anything itself: those stay the owner's decision.
#
#   bash tools/publish.sh
#
# Steps: sources committed? -> unit tests -> Nightly build (stops without the private key) -> the APK really is
# signed by Lede's key -> a second copy carrying the key rotation record (for a phone still on the old key)
# -> both in dist/ with their SHA-256. At the end it prints the commands to install them.
set -u
cd "$(dirname "$0")/.."
: "${JAVA_HOME:=C:\\Program Files\\Android\\Android Studio1\\jbr}"
export JAVA_HOME
LEDE_KEY="a737a80b1650cd177b0a0544458486cd60b59ad498906e7e2cde03ee3ab7c63c" # SHA-256 of the key's certificate (public)

stop() { echo "PUBLISH STOPPED: $1"; exit 1; }

changed=$(git status --porcelain -- app gradle build.gradle.kts settings.gradle.kts gradle.properties | grep -v '^??' | grep -v '\.kotlin/' || true)
[ -z "$changed" ] || stop "uncommitted changes in the app's sources; commit them first so the build matches a commit.
$changed"

# Lede (25 Dec): each build has a higher number than the one before (1.1.0.<commits so far>); with the same number the
# phone's update check has nothing newer to offer and refuses the download.
export CI_BUILD_NUMBER=$(git rev-list --count HEAD)

bash tools/check.sh --nightly || stop "the tests or the Nightly build failed (see above)."

apk=app/build/outputs/apk/github/nightly/app-github-nightly.apk
[ -s "$apk" ] || stop "no APK at $apk"
commit=$(git rev-parse --short HEAD)
mkdir -p dist
plain="dist/Lede-nightly-$commit.apk"
rotated="dist/Lede-nightly-$commit-rotated.apk"

signer=$(python -I - "$apk" <<'PY'
import os, subprocess, sys
sys.path.insert(0, "tools")
import sign_rotated
out = subprocess.run([sign_rotated.apksigner(), "verify", "--print-certs", sys.argv[1]], capture_output=True, text=True)
if out.returncode:
    sys.exit("does not verify: " + (out.stdout + out.stderr)[-400:])
print(" ".join(l.rsplit(":", 1)[1].strip() for l in out.stdout.splitlines() if "certificate SHA-256" in l))
PY
) || stop "the Nightly APK $signer"
[ "$signer" = "$LEDE_KEY" ] || stop "the Nightly APK is not signed by Lede's key alone (found: $signer)."
cp "$apk" "$plain"

python -I tools/sign_rotated.py "$apk" "$rotated" > dist/.sign.log 2>&1 || { cat dist/.sign.log; stop "signing with the rotation record failed."; }
grep -q "V3.0 Signer: certificate SHA-256 digest: $LEDE_KEY" dist/.sign.log || { cat dist/.sign.log; stop "the rotated APK does not name Lede's key as its signer."; }
rm -f dist/.sign.log

echo
echo "Built from commit $commit:"
sha256sum "$plain" "$rotated" | awk '{print "  " $2 "  sha256 " $1}'
cat <<TXT

Not installed, not uploaded. When the owner says so:
  over a Lede already on the private key:   adb install -r $plain
  over a Lede still on the old public key:  adb install -r $rotated
  so the phone can update itself:           push main, then bash tools/upload.sh <notes.md>
PUBLISH READY
TXT
