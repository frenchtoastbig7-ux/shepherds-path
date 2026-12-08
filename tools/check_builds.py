#!/usr/bin/env python3
"""Checks build advice before it goes into the pack.

  tools/check_builds.py content/builds/missions_1.json [more files...]

Each file is a JSON array of {"kind", "title", "build": {...}}. "build" holds advice that only applies to players who
chose that build in their playthrough setup (a balanced cult sees all three). Every key is optional; leave a key out
when the page gives no real difference for it. An empty object is a valid answer.

  "benevolent"  a kind cult: happy, loyal followers, few sacrifices
  "ruthless"    a harsh cult: fear, sacrifice, punishing commandments
  "devout"      a faith-first cult: maximise faith and devotion

Each value is one or two plain sentences, at most 240 characters, written as advice . Fails on unknown keys, over-long or
empty text, titles with no walkthrough, and advice that names a step number the walkthrough does not have.
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
KEYS = {"benevolent", "ruthless", "devout"}


def walkthroughs() -> dict:
    found = {}
    for path in sorted((ROOT / "content/research").glob("*.json")):
        if path.name.startswith(("choices_", "achievements", "places")):
            continue
        for row in json.loads(path.read_text()):
                found[(row["kind"], row["title"])] = len(re.findall(r"(?m)^\s*\d{1,2}[.)]\s", row.get("body", "")))
    return found


def main() -> int:
    known, failed, total, tips = walkthroughs(), 0, 0, 0
    for file in sys.argv[1:]:
        for entry in json.loads(Path(file).read_text()):
            total += 1
            key, out = (entry.get("kind"), entry.get("title")), []
            build = entry.get("build")
            if key not in known:
                out.append("no walkthrough with this kind and title")
            if not isinstance(build, dict):
                out.append("build is not an object")
                build = {}
            for name, text in build.items():
                tips += 1
                if name not in KEYS:
                    out.append(f"unknown key {name!r}")
                if not isinstance(text, str) or not text.strip() or len(text) > 240:
                    out.append(f"{name}: empty or over 240 characters")
                elif key in known:
                    for step in re.findall(r"\bstep (\d+)", text.lower()):
                        if not 1 <= int(step) <= known[key]:
                            out.append(f"{name}: mentions step {step}, walkthrough has {known[key]}")
            if out:
                failed += 1
                print(f"FAIL {entry.get('title')}:")
                for line in out:
                    print(f"    {line}")
    print(f"{failed} of {total} failing" if failed else f"all {total} clear ({tips} pieces of advice)")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
