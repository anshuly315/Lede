#!/usr/bin/env bash
# Lede (audit, 24 Dec, TEST-01): the gate before a build goes anywhere. Runs Lede's unit tests and stops with a
# non-zero exit when one fails; with --nightly it then builds the Nightly, which itself stops unless the private
# signing key is in place (see app/build.gradle.kts).
#
#   tools/check.sh            tests only
#   tools/check.sh --nightly  tests, then :app:assembleGithubNightly
set -u
cd "$(dirname "$0")/.."
: "${JAVA_HOME:=C:\\Program Files\\Android\\Android Studio1\\jbr}"
export JAVA_HOME
log=build-check.log
tasks=(:app:testGithubDebugUnitTest --tests "me.ash.reader.brief.*")
./gradlew.bat "${tasks[@]}" --no-daemon > "$log" 2>&1
status=$?
python -I - <<'PY'
import glob, re
total = bad = 0
for path in glob.glob('app/build/test-results/testGithubDebugUnitTest/*.xml'):
    text = open(path, encoding='utf-8').read()
    m = re.search(r'tests="(\d+)".*?failures="(\d+)" errors="(\d+)"', text[:600])
    if not m: continue
    total += int(m.group(1)); bad += int(m.group(2)) + int(m.group(3))
    for t in re.finditer(r'<testcase name="([^"]+)" classname="([^"]+)"[^>]*>\s*<(?:failure|error) message="([^"]{0,300})', text):
        print('FAILED', t.group(2).split('.')[-1] + '.' + t.group(1), '|', t.group(3)[:240])
print('tests', total, 'failed', bad)
PY
if [ $status -ne 0 ]; then
  grep -E "^e: |What went wrong" -A2 "$log" | cut -c1-240 | head -20
  echo "CHECK FAILED: nothing may be published from this state. Full log: $log"
  exit 1
fi
if [ "${1:-}" = "--nightly" ]; then
  ./gradlew.bat :app:assembleGithubNightly --no-daemon >> "$log" 2>&1 || { grep -E "What went wrong" -A3 "$log" | cut -c1-240; echo "NIGHTLY BUILD FAILED"; exit 1; }
  echo "Nightly built: app/build/outputs/apk/github/nightly/app-github-nightly.apk"
fi
echo "CHECK PASSED"
