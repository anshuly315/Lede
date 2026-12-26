#!/usr/bin/env python3
"""Opens a Lede backup that is behind a backup password, on a computer.

    python tools/open_lede_backup.py Lede-backup-2026-12-26.ledebackup opened.zip

It asks for the password and writes the ordinary ZIP that is inside. Needs the "cryptography" package
(pip install cryptography). The file: 8 bytes "LEDEBK1" and a zero, the number of rounds (4 bytes, big-endian),
a salt (16 bytes), a nonce (12 bytes), then the ZIP encrypted with AES-256-GCM; those first 40 bytes are also
the additional data. The key is PBKDF2-HMAC-SHA256 of the password (see brief/backup/BackupLock.kt).
"""
import getpass
import hashlib
import struct
import sys

MAGIC = b"LEDEBK1\x00"
HEAD = 8 + 4 + 16 + 12


def main() -> int:
    if len(sys.argv) != 3:
        print(__doc__)
        return 2
    data = open(sys.argv[1], "rb").read()
    if data[:2] == b"PK":
        print("This backup has no password: it is an ordinary ZIP already.")
        return 0
    if len(data) <= HEAD or data[:8] != MAGIC:
        print("This is not a Lede backup behind a password.")
        return 1
    rounds = struct.unpack(">i", data[8:12])[0]
    if not 1 <= rounds <= 5_000_000:
        print("This backup file is damaged.")
        return 1
    try:
        from cryptography.exceptions import InvalidTag
        from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    except ImportError:
        print('This needs the "cryptography" package: pip install cryptography')
        return 1
    password = getpass.getpass("Backup password: ")
    key = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), data[12:28], rounds, 32)
    try:
        plain = AESGCM(key).decrypt(data[28:40], data[HEAD:], data[:HEAD])
    except InvalidTag:
        print("That password doesn't open this backup (or the file was changed).")
        return 1
    open(sys.argv[2], "wb").write(plain)
    print("Written:", sys.argv[2])
    return 0


if __name__ == "__main__":
    sys.exit(main())
