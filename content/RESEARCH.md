# Research format for Shepherd's Path

Shepherd's Path is an unofficial, offline Android companion (and fan website) for **Cult of the Lamb**
(Massive Monster / Devolver Digital): base game, all free updates (Relics of the Old Faith, Sins of the Flesh,
Unholy Alliance and later patches) and the paid **Woolhaven** expansion. Describe the game as it is on the current
patch; when an update changed something, describe the current state and mention the change in one clause only if
players are likely to meet old advice. The guide ships inside the app, so every page is read by players with no
network. Pages are written **for this app, in our own words**, from public guides and wikis.

## Rules

1. **Own words.** Never copy sentences from a source. Read, close the tab, then write. Names of places,
   characters, items, cards and rituals are fine. Every file is checked with
   `python3 tools/overlap_check.py <file>`: a row fails if it shares any 9-word run, or more than four 6-word runs,
   with one of its sources. Run it on your file and reword failing rows until it says `all clear`.
   cult-of-the-lamb.fandom.com may block curl (Cloudflare); if overlap_check cannot fetch a source, read it through
   the fandom API (`https://cult-of-the-lamb.fandom.com/api.php?action=parse&page=<Page>&prop=wikitext&format=json`)
   and check your wording against it by hand.
2. **No guessing.** If sources disagree, say so on the page. If a fact cannot be confirmed, leave it out. A row with
   only one usable source gets `"confidence": "medium"`; two agreeing sources `"high"`; doubtful rows `"low"` (they
   are dropped from the build, so use it rather than inventing).
3. **Sources.** 1–3 URLs per row, the pages you actually read (most specific page first). Good sources:
   cult-of-the-lamb.fandom.com (wiki, via its API), game8.co, ign.com, gamerant.com, thegamer.com, polygon.com,
   pcgamesn.com, rockpapershotgun.com, steamcommunity.com guides, the official patch notes (Steam news for app
   1313140, cultofthelamb.com). No Massive Monster artwork is used.
4. **Spoilers.** Write the `summary` (one sentence) so it does not spoil twists; the app hides the `body` of future
   story steps behind a tap, so the body may be frank.
5. Keep pages tight: a player reads them on a phone mid-run.

## Row format (one JSON array per file, UTF-8)

```json
{
  "kind": "MISSION",
  "region": "Darkwood",
  "category": "Darkwood",
  "title": "Leshy, Bishop of Chaos",
  "summary": "One sentence, no spoilers.",
  "body": "Markdown, see below",
  "missable": {"note": "What locks and why", "locks_after": "Exact title of the MISSION row after which it is gone"},
  "confidence": "high",
  "sources": ["https://..."]
}
```

- `kind`, one of:
  - `MISSION`: a main-story step, in story order (the opening, each land's runs and mini-bosses as one page per
    land where sensible, each Bishop fight, the finale, post-game, then the Woolhaven story).
  - `SIDE`: a side quest or NPC questline (Ratau, Plimbo's eyes, Fox's requests, Haro, Kudaai, Chemach, Sozo,
    Clauneck, Midas, Knucklebones players, the Lighthouse keeper, follower requests worth a page, Woolhaven quests).
  - `FOLLOWER`: one follower form (skin) to collect; `category` = how it is obtained (`Starting`, `Shrine`,
    `Dungeon`, `Quest`, `Twitch`, `DLC pack`, `Woolhaven`, `Event`, `Other`).
  - `DOCTRINE`: one commandment, ritual or doctrine reward; `category` = the doctrine (`Work and Worship`,
    `Possession`, `Sustenance`, `Afterlife`, `Law and Order`, `Sin`, `Winter`) or
    `Core rituals` for rituals not tied to a doctrine.
  - `TAROT`: one tarot card; `category` = `Base`, `Relics of the Old Faith`, `Sins of the Flesh`, `Unholy Alliance`,
    `Woolhaven` (whichever added it) .
  - `RELIC`: one relic; `category` = `Blessed`, `Dammed`, `Holy` or the source's grouping.
  - `FLEECE`: one fleece (crown cosmetic with a run modifier).
  - `WEAPON`: one weapon or curse family; `category` = `Weapon` or `Curse`.
  - `STRUCTURE`: one building or decoration worth a page; `category` = the build menu group.
  - `POI`: a place or NPC worth its own page (shops, shrines, the Lighthouse, Smuggler's Sanctuary, Pilgrim's
    Passage, Spider's Lair, Midas' cave, Woolhaven locations).
  - `REFERENCE`: mechanics, traits, necklaces, cooking, fishing, farming, Knucklebones rules, co-op, tips, builds;
    `category` = topic (`Followers`, `Traits`, `Necklaces`, `Food`, `Farming`, `Fishing`, `Knucklebones`,
    `Combat`, `Crusade tips`, `Co-op`, `Woolhaven`, `Tips`).
- `region`: exactly one of `Cult` (the cult grounds), `Darkwood`, `Anura`, `Anchordeep`, `Silk Cradle`,
  `Woolhaven`, or `""` for anywhere else / several regions (Pilgrim's Passage, the sea, map-wide).
  If Woolhaven turns out to have several named areas, still use `Woolhaven` and name the area in the body.
- `category`: for MISSION use `Opening`, `Darkwood`, `Anura`, `Anchordeep`, `Silk Cradle`, `Finale`, `Post-game`,
  `Woolhaven`. For other kinds see above.
- `missable`: only when something can be lost for good (or for the rest of this save). `locks_after` must be the
  exact `title` of a MISSION row when the lockout is tied to story progress; otherwise `""` and explain in `note`.
- Rows are kept **in file order**. For MISSION rows that order is the story order the app uses to know where the
  player is.

### Body layout for story steps and quests

```
**Where it starts:** who/where gives it, and any prerequisite.

**Objectives**
1. One step per line, in order, short and concrete.
2. ...

**Choices**: decisions and what each leads to (only if there are any).

**Where players get stuck**: the common trap, a fight tip.

**Missable**: what can be lost, or "Nothing reported."

**Reward**: what you get, where sources agree.
```

The app splits **Objectives** into a step-by-step play mode, so keep them as a numbered list.

### Body layout for collectibles (FOLLOWER, TAROT, RELIC, FLEECE, WEAPON, DOCTRINE, STRUCTURE)

```
**Effect:** what it does (for tarot: the effect at each upgrade level if it has them).

**How to get it:** where it comes from (unlock condition, shop, quest, shrine, DLC pack).

**Tips:** one or two sentences on when it is good or bad.
```

## Doctrine picks (`content/research/choices_doctrines.json`)

Every doctrine tier offers two exclusive picks; the doctrine planner lets the player log which they took.

```json
{
  "id": "short_snake_id",
  "quest": "Doctrine name + tier, e.g. Work and Worship I",
  "prompt": "How to unlock this tier (Crystal Doctrine Stone etc.) in a few words",
  "options": [{"id": "opt_id", "label": "Exact name of the pick", "outcome": "What it does, one or two sentences", "good": null}],
  "affects": ["work_worship" | "possession" | "sustenance" | "death" | "law_order" | "pleasure" (Sin) | "winter" | "story" | "other"],
  "confidence": "high",
  "sources": ["https://..."]
}
```

Real story decisions (for example the choice offered at the very end) go in the same file with `"affects": ["story"]`.

## Cult style advice (`content/builds/*.json`)

Optional per-page advice for the cult style the player chose: `{"kind", "title", "build": {"benevolent": "...",
"ruthless": "...", "devout": "..."}}`. Benevolent = happy, loyal followers, few sacrifices; Ruthless = fear,
sacrifice, harsh commandments; Devout = maximise faith and devotion. One or two sentences per key, only where the
advice really differs.

## Achievements (`content/research/achievements.json`)

```json
{"name": "Exact Steam name", "requirement": "What unlocks it, own words",
 "proves": {"mission": "Exact MISSION title it proves done", "entries": [{"kind": "TAROT", "title": "..."}]},
 "confidence": "high", "sources": ["https://steamcommunity.com/stats/1313140/achievements", "..."]}
```
