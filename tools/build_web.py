#!/usr/bin/env python3
"""Copies the guide's content into the fan website's data folder (the shepherds-path-site repository).

  tools/build_web.py

Reads app/src/main/assets/content/{pack,choices,achievements}.json, checks each parses, and writes a compact copy to
site data/. site data/maps.json is written by tools/build_maps.py and is only checked here, not regenerated.
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/assets/content"
import os

# The website is its own repository (frenchtoastbig7-ux/shepherds-path-site), checked out next to this one by default.
SITE = Path(os.environ.get("SHEPHERDS_PATH_SITE") or ROOT.parent / "shepherds-path-site")
OUT = SITE / "data"
FILES = ["pack.json", "choices.json", "achievements.json"]


def main() -> int:
    OUT.mkdir(parents=True, exist_ok=True)
    for name in FILES:
        data = json.loads((SRC / name).read_text(encoding="utf-8"))
        text = json.dumps(data, ensure_ascii=False, separators=(",", ":"))
        (OUT / name).write_text(text, encoding="utf-8")
        print(f"site data/{name}: {len(text):,} bytes")
    maps = OUT / "maps.json"
    if not maps.exists():
        print("site data/maps.json is missing: run tools/build_maps.py first", file=sys.stderr)
        return 1
    count = len(json.loads(maps.read_text(encoding="utf-8"))["maps"])
    print(f"site data/maps.json: {count} maps (from tools/build_maps.py, left as is)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
