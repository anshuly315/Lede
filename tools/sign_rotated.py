#!/usr/bin/env python3
"""Lede (audit, 24 Dec, SEC-01): signs an APK with Lede's private key, carrying the rotation record.

Until 24 Dec every Lede build was signed with Read You's public key (signature/reader.keystore, which anyone can
download). Lede now has its own key, kept outside the repository. A phone that still has a build signed with the
old key only accepts an update that proves the old key handed over to the new one: that proof is the rotation
record ("lineage"). This script signs with both keys and attaches it, so the APK installs over old installs
(Android 9 and later) and over new ones. Once a phone has such a build, it refuses anything signed with the old
key alone.

    python -I tools/sign_rotated.py <in.apk> [<out.apk>]

Reads signature/keystore.properties (the old public key), signature/keystore_release.properties (the private
key; not in git) and the lineage file next to the private keystore. No password is printed or passed on a
command line. Builds for release to other people must go through this script.
"""
import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def props(path):
    out = {}
    with open(path, encoding="utf-8", errors="replace") as f:
        for line in f:
            if "=" in line and not line.lstrip().startswith("#"):
                k, v = line.split("=", 1)
                out[k.strip()] = v.strip()
    return out


def apksigner():
    sdk = os.environ.get("ANDROID_HOME") or os.path.join(os.environ.get("LOCALAPPDATA", ""), "Android", "Sdk")
    tools = os.path.join(sdk, "build-tools")
    versions = sorted(os.listdir(tools), key=lambda v: [int(x) if x.isdigit() else 0 for x in v.split(".")])
    exe = "apksigner.bat" if os.name == "nt" else "apksigner"
    return os.path.join(tools, versions[-1], exe)


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    src = os.path.abspath(sys.argv[1])
    dst = os.path.abspath(sys.argv[2]) if len(sys.argv) > 2 else src[:-4] + "-rotated.apk"
    release_file = os.path.join(ROOT, "signature", "keystore_release.properties")
    if not os.path.isfile(release_file):
        sys.exit("No signature/keystore_release.properties: the private key is not set up on this computer.")
    old = props(os.path.join(ROOT, "signature", "keystore.properties"))
    new = props(release_file)
    old_store = os.path.abspath(os.path.join(ROOT, "app", old["storeFile"]))
    new_store = new["storeFile"] if os.path.isabs(new["storeFile"]) else os.path.abspath(os.path.join(ROOT, "app", new["storeFile"]))
    lineage = new.get("lineageFile") or os.path.join(os.path.dirname(new_store), "lede-rotation.lineage")
    for needed in (src, old_store, new_store, lineage):
        if not os.path.isfile(needed):
            sys.exit("Missing: " + needed)
    env = dict(os.environ, LEDE_OLD_STORE=old["storePassword"], LEDE_OLD_KEY=old["keyPassword"],
               LEDE_NEW_STORE=new["storePassword"], LEDE_NEW_KEY=new["keyPassword"])
    tool = apksigner()
    sign = [tool, "sign",
            "--ks", old_store, "--ks-key-alias", old["keyAlias"], "--ks-pass", "env:LEDE_OLD_STORE", "--key-pass", "env:LEDE_OLD_KEY",
            "--next-signer",
            "--ks", new_store, "--ks-key-alias", new["keyAlias"], "--ks-pass", "env:LEDE_NEW_STORE", "--key-pass", "env:LEDE_NEW_KEY",
            "--lineage", lineage,
            # The new key counts from Android 9, the first version that understands a rotation. (apksigner's own
            # default is Android 13.) Android 8 has no rotation: there the old key stays the app's identity.
            "--rotation-min-sdk-version", "28",
            "--out", dst, src]
    done = subprocess.run(sign, env=env, capture_output=True, text=True)
    if done.returncode:
        sys.exit("Signing failed:\n" + (done.stdout + done.stderr)[-1500:])
    check = subprocess.run([tool, "verify", "--print-certs", dst], env=env, capture_output=True, text=True)
    if check.returncode:
        sys.exit("The signed APK does not verify:\n" + (check.stdout + check.stderr)[-1500:])
    for line in check.stdout.splitlines():
        if "certificate DN" in line or "SHA-256" in line:
            print(line.strip())
    print("Signed:", dst)


if __name__ == "__main__":
    main()
