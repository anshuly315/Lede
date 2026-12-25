#!/usr/bin/env bash
# Lede (owner, 25 Dec: "push on GitHub so I can update from phone only"): puts the build made by tools/publish.sh
# where Lede Nightly's own update check looks, the "builds" branch of the public anshuly315/Lede-releases.
#
#   bash tools/publish.sh                 makes and checks dist/Lede-nightly-<commit>.apk
#   git push origin main                  the source first: a published build always matches a public commit
#   bash tools/upload.sh <notes.md>       the notes are what the phone shows under "See what's new"
#
# The branch holds one commit only (the newest build, release.json, a README with the download link) and is replaced
# each time, so the repository does not grow. "main" there (the starter feed) is never touched.
set -eu
cd "$(dirname "$0")/.."
repo=anshuly315/Lede-releases
stop() { echo "UPLOAD STOPPED: $1"; exit 1; }

notes=${1:-}
[ -s "$notes" ] || stop "say what is new in a small text file: bash tools/upload.sh <notes.md>"
commit=$(git rev-parse --short HEAD)
apk="dist/Lede-nightly-$commit.apk"
[ -s "$apk" ] || stop "no build of this commit ($apk). Run tools/publish.sh first."
git fetch -q origin main
git merge-base --is-ancestor HEAD origin/main || stop "this commit is not on GitHub yet. Push main first."

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
python -X utf8 -I - "$apk" "$(cygpath -m "$notes")" "$(cygpath -m "$work")" "$repo" "$commit" <<'PY'
import datetime, glob, hashlib, json, os, re, shutil, subprocess, sys
apk, notes, work, repo, commit = sys.argv[1:]
sdk = os.environ.get("ANDROID_HOME") or os.path.join(os.environ["LOCALAPPDATA"], "Android", "Sdk")
aapt = sorted(glob.glob(os.path.join(sdk, "build-tools", "*", "aapt2.exe")))[-1]
info = subprocess.run([aapt, "dump", "badging", apk], capture_output=True, text=True, encoding="utf-8").stdout
name, code, version = re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'", info).groups()
number = version.split("-")[0]
if name != "com.ay.lede.nightly" or int(code) <= 48 or number.count(".") != 3:
    sys.exit(f"UPLOAD STOPPED: {name} {version} ({code}) could not install as an update.")
data = open(apk, "rb").read()
file = f"Lede-{number}.apk"  # a new name each time: GitHub keeps serving an old file for some minutes
shutil.copyfile(apk, os.path.join(work, file))
now = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
body = open(notes, encoding="utf-8").read().strip()
url = f"https://raw.githubusercontent.com/{repo}/builds/{file}"
release = dict(html_url=f"https://github.com/{repo}/tree/builds", tag_name=number, name=f"Lede Nightly {number}", draft=False,
               prerelease=False, created_at=now, published_at=now, body=body,
               assets=[dict(name=file, content_type="application/vnd.android.package-archive", size=len(data), browser_download_url=url)])
json.dump(release, open(os.path.join(work, "release.json"), "w", encoding="utf-8", newline="\n"), ensure_ascii=False, indent=1)
sha = hashlib.sha256(data).hexdigest()
open(os.path.join(work, "README.md"), "w", encoding="utf-8", newline="\n").write(
    f"# Lede Nightly {number}\n\n**[Download {file}]({url})** ({len(data) / 1e6:.0f} MB, Android 10 or newer)\n\n{body}\n\n"
    f"Built from [`{commit}`](https://github.com/anshuly315/Lede/commit/{commit}). SHA-256 `{sha}`.\n"
    "Lede is free software under the GPL-3.0, built on Read You and Brief You.\n")
print(f"{file}: {len(data)} bytes, version code {code}")
PY
name=$(git config user.name); mail=$(git config user.email)
(
  cd "$work"
  git init -q -b builds
  git config core.autocrlf false
  git add -A
  git -c user.name="$name" -c user.email="$mail" commit -q -m "Lede Nightly, built from $commit"
  git push -q --force "https://github.com/$repo.git" builds
)
echo "Uploaded. The phone finds it with Help & info > Check (GitHub may need up to five minutes)."
echo "Page: https://github.com/$repo/tree/builds"
