#!/usr/bin/env python3
"""The words the keyboard never offers (slurs): app/src/main/assets/dict/blocked.txt.

The list holds each word's hash (FNV-1a, 64 bits, over its lowercase form's UTF-16 units, as
dev.shebang.devboard.dict.BlockedWords computes it), so it does not spell the words out.

Usage: tools/blocked_words.py check WORD...   says whether each word is blocked
       tools/blocked_words.py add WORD...     blocks each word (give every form: plurals too)
       tools/blocked_words.py strip           takes blocked words out of the shipped word lists in assets/dict
build_wordlist.py leaves blocked words out of the lists it writes; the keyboard also drops them when it loads
its words, so learned words and imported lists cannot bring one back.
"""
import os
import struct
import sys

ASSETS = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "dict")
BLOCKED = os.path.join(ASSETS, "blocked.txt")
HEADER = "# Words never offered, glided, predicted or corrected to: one hash per line (tools/blocked_words.py).\n"


def fnv1a64(word):
    data = word.lower().encode("utf-16-le")
    h = 0xCBF29CE484222325
    for unit in struct.unpack(f"<{len(data) // 2}H", data):
        h ^= unit
        h = (h * 0x100000001B3) & 0xFFFFFFFFFFFFFFFF
    return h


def load():
    if not os.path.exists(BLOCKED):
        return set()
    with open(BLOCKED, encoding="utf-8") as fh:
        return {int(line, 16) for line in (l.strip() for l in fh) if line and not line.startswith("#")}


def is_blocked(word, hashes):
    return fnv1a64(word) in hashes


def save(hashes):
    with open(BLOCKED, "w", encoding="utf-8") as fh:
        fh.write(HEADER)
        fh.writelines(f"{h:016x}\n" for h in sorted(hashes))


def strip():
    hashes = load()
    for name in sorted(os.listdir(ASSETS)):
        if not (name.endswith(".txt") and (name.startswith("en_") or name.startswith("pack_"))):
            continue
        path = os.path.join(ASSETS, name)
        with open(path, encoding="utf-8") as fh:
            lines = fh.readlines()
        kept = [l for l in lines if not is_blocked(l.split("\t")[0], hashes)]
        if len(kept) != len(lines):
            with open(path, "w", encoding="utf-8") as fh:
                fh.writelines(kept)
        print(f"{name}: {len(lines) - len(kept)} removed")


def main():
    if len(sys.argv) < 2 or sys.argv[1] not in ("check", "add", "strip"):
        sys.exit(__doc__)
    if sys.argv[1] == "strip":
        strip()
        return
    hashes = load()
    for w in sys.argv[2:]:
        if sys.argv[1] == "add":
            hashes.add(fnv1a64(w))
        else:
            print(f"{w}: {'blocked' if is_blocked(w, hashes) else 'not blocked'}")
    if sys.argv[1] == "add":
        save(hashes)
        print(f"{len(hashes)} words blocked")


if __name__ == "__main__":
    main()
