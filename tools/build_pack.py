#!/usr/bin/env python3
"""Builds app/src/main/assets/content/pack.json, the guide that ships inside the app.

Input: one or more JSON files, each an array of rows with the keys
  kind, region, category, title, summary, body, confidence, sources
(the research format). Rows are kept in file order, which for missions is the story order.

  tools/build_pack.py VERSION content/research/main.json content/research/tarot.json ...

Rows are kept in argument order, then file order: list the main-quest files first, in story order.

Build advice in content/builds/*.json ({"kind", "title", "build"}) is attached the same way.
Choices in content/research/choices_*.json are merged (by id, first wins) into assets/content/choices.json.

Rules applied here so they are applied the same way every time:
  - rows marked low confidence are left out;
  - rows marked medium confidence say so on the page;
  - sources become a short "Sources" list at the foot of the page;
  - duplicate titles within a kind are dropped (first one wins).
The script prints what it kept and dropped; it never invents or rewrites content.
"""
import json, re, sys
from pathlib import Path

KINDS = {"MISSION", "SIDE", "FOLLOWER", "DOCTRINE", "TAROT", "RELIC", "FLEECE", "WEAPON", "STRUCTURE", "POI", "REFERENCE"}
REGIONS = {"", "Cult", "Darkwood", "Anura", "Anchordeep", "Silk Cradle", "Woolhaven"}
ROOT = Path(__file__).resolve().parent.parent
OUT = Path(__file__).resolve().parent.parent / "app/src/main/assets/content/pack.json"


def host(url: str) -> str:
    return re.sub(r"^www\.", "", re.sub(r"^https?://([^/]+).*$", r"\1", url))


def main() -> None:
    # Refuse a run that would replace the guide with an empty one: it needs a version and at least one research file.
    if len(sys.argv) < 3 or not sys.argv[1].isdigit():
        sys.exit("usage: tools/build_pack.py VERSION research-file [more...]  (nothing was written)")
    missing = [p for p in sys.argv[2:] if not Path(p).is_file()]
    if missing:
        sys.exit(f"no such research file: {', '.join(missing)}  (nothing was written)")
    version = int(sys.argv[1])
    maps = {}
    mapped = 0
    builds = {}
    for path in sorted((ROOT / "content/builds").glob("*.json")):
        for item in json.loads(path.read_text(encoding="utf-8")):
            if item.get("build"):
                builds[(item.get("kind"), item.get("title"))] = item["build"]
    advised = 0
    entries, seen, dropped = [], set(), {"low": 0, "bad": 0, "duplicate": 0}
    for path in sys.argv[2:]:
        for row in json.loads(Path(path).read_text(encoding="utf-8")):
            kind, title = str(row.get("kind", "")), str(row.get("title", "")).strip()
            region = str(row.get("region", "")).strip()
            if kind not in KINDS or not title or region not in REGIONS:
                dropped["bad"] += 1
                continue
            confidence = str(row.get("confidence", "medium")).lower()
            if confidence == "low":
                dropped["low"] += 1
                continue
            key = (kind, re.sub(r"[^a-z0-9]", "", title.lower()))
            if key in seen:
                dropped["duplicate"] += 1
                continue
            seen.add(key)
            body = str(row.get("body", "")).strip()
            if body and confidence != "high":
                body += "\n\n*Not yet cross-checked against a second source.*"
            sources = [s for s in row.get("sources", []) if isinstance(s, str) and s.startswith("http")][:3]
            if body and sources:
                body += "\n\n### Sources\n" + "\n".join(f"- [{host(s)}]({s})" for s in sources)
            entry = {
                "kind": kind, "region": region, "category": str(row.get("category", "")).strip() or "General",
                "title": title, "summary": str(row.get("summary", "")).strip(), "body": body,
            }
            if isinstance(row.get("level"), int) and row["level"] > 0:
                entry["level"] = row["level"]
            missable = row.get("missable") or {}
            if isinstance(missable, dict) and str(missable.get("note", "")).strip():
                entry["missable"] = {"note": str(missable["note"]).strip(), "locks_after": str(missable.get("locks_after", "")).strip()}
            if (kind, title) in builds and body:
                entry["build"] = builds[(kind, title)]
                advised += 1
            entries.append(entry)
    # A lockout must name a main quest the pack carries, or the app could never warn about it.
    quests = {e["title"].lower() for e in entries if e["kind"] == "MISSION"}
    unknown = sorted({e["missable"]["locks_after"] for e in entries if e.get("missable", {}).get("locks_after") and e["missable"]["locks_after"].lower() not in quests})
    for e in entries:
        if e.get("missable", {}).get("locks_after", "") in unknown:
            e["missable"]["locks_after"] = ""
    if unknown:
        print(f"locks_after naming no main quest (cleared): {unknown}")
    if not entries:
        sys.exit(f"no entries survived filtering (dropped {dropped}); nothing was written")
    OUT.write_text(json.dumps({"version": version, "entries": entries}, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    choices, ids = [], set()
    for path in sorted((ROOT / "content/research").glob("choices_*.json")):
        for c in json.loads(path.read_text(encoding="utf-8")):
            if not c.get("id") or c["id"] in ids or str(c.get("confidence", "medium")).lower() == "low" or not c.get("options"):
                continue
            ids.add(c["id"])
            choices.append({k: c[k] for k in ("id", "quest", "prompt", "options", "affects") if k in c})
    (OUT.parent / "choices.json").write_text(json.dumps({"choices": choices}, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"{len(choices)} choices")
    # The achievement table for Steam/Xbox sync ships beside the pack, without its research fields. A rule that names a
    # mission or entry the pack does not carry is dropped: it could never tick anything.
    table = ROOT / "content/research/achievements.json"
    if table.exists():
        have = {(e["kind"], e["title"]) for e in entries}
        rules = []
        for row in json.loads(table.read_text(encoding="utf-8")):
            proves = row.get("proves") or {}
            mission = proves.get("mission") if ("MISSION", proves.get("mission")) in have else None
            listed = [e for e in proves.get("entries", []) if (e.get("kind"), e.get("title")) in have]
            rule = {"name": row["name"], "requirement": row.get("requirement", "")}
            if row.get("also"):
                rule["also"] = row["also"]
            if mission or listed:
                rule["proves"] = {**({"mission": mission} if mission else {}), **({"entries": listed} if listed else {})}
            rules.append(rule)
        (OUT.parent / "achievements.json").write_text(json.dumps(rules, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
        print(f"{len(rules)} achievements, {sum(1 for r in rules if 'proves' in r)} that prove progress")
    by_kind = {}
    for e in entries:
        by_kind[e["kind"]] = by_kind.get(e["kind"], 0) + 1
    print(f"pack v{version}: {len(entries)} entries {by_kind}; with a write-up: {sum(1 for e in entries if e['body'])}; with a map: {mapped}; with build advice: {advised}; dropped {dropped}")


if __name__ == "__main__":
    main()
