# Shepherd's Path

An unofficial, fan-made Android companion for Cult of the Lamb, with its free updates (Relics of the Old Faith, Sins
of the Flesh, Unholy Alliance) and the Woolhaven expansion. The guide ships inside the app and works offline: the
story in play order, side quests, follower forms, doctrines, tarot cards, relics, fleeces, weapons, structures and
reference pages, with your progress, doctrine picks and journal kept per playthrough. AI is an optional extra on top,
never a requirement. The app contains no game artwork.

> Not affiliated with, endorsed by or sponsored by Massive Monster or Devolver Digital. Cult of the Lamb is a
> trademark of its owners.

## What it does

- **Map (home).** A schematic map of the lands of our own design: the cult grounds in the middle, Darkwood, Anura,
  Anchordeep and Silk Cradle around them, Woolhaven's mountains to the north and the small islands out at sea
  (Pilgrim's Passage, the Lighthouse, Midas's cave and more). Each land has a sigil with its progress; guide pages are
  pinned to the place their text names. It is not traced from the game (see `content/maps/README.md`); a player can
  import a picture of their own map instead.
- **Now.** The companion tab for the active playthrough: the next story step and how far through the land you are,
  warnings about anything you are about to lose for good, suggestions to go with it, progress on the goals you chose,
  and a journal.
- **Doctrine planner.** Every doctrine tier (Work and Worship, Possession, Sustenance, Afterlife, Law and Order, Sin,
  Winter) with its two picks and what each does; log the one you took. Real story decisions are listed too, with their
  outcomes covered until tapped.
- **Collections.** Follower forms with how to get each, tarot cards, relics, fleeces, weapons and curses, structures.
- **Play mode.** A walkthrough one objective at a time in large type, with the screen kept awake.
- **Playthroughs.** A guided setup asks how you want to play, which collections you are going after, your cult style
  (benevolent, ruthless, devout or balanced), difficulty, solo or co-op, and whether Woolhaven is part of this run.
  Doctrine and follower pages then show advice for the style you chose.
- **Steam and Xbox sync (optional).** Catch a playthrough up from unlocked achievements. Steam reads a public
  profile's achievements page with no sign-in; Xbox signs in with Microsoft (see below).
- **AI button (optional).** Hands your question, with your playthrough, to the assistant you already use.

## What's in the guide

See the counts printed by `tools/build_pack.py`; the current pack covers the story (base game, post-game and
Woolhaven), all 57 Steam achievements, every tarot card, relic, fleece and follower form the sources list, all seven
doctrine trees and the core rituals, side quests, places, structures and reference pages.

## How accurate it is

The guide was researched from public guides and wikis and has not been played through against the game. Pages rest on
one or two sources each, listed at the foot of the page; single-source pages say so, and where sources disagree the
page gives both. Every page can be edited in the app.

## The built-in guide

`app/src/main/assets/content/pack.json` is loaded into the database on first run and again whenever an update carries a
newer version. An update refreshes built-in pages only: ticks, doctrine picks, notes and entries the player added are
kept.

Research lives in `content/research/` in the format described in `content/RESEARCH.md`. Build the pack with
`tools/build_pack.py VERSION <files...>`, the story file first; it also writes `choices.json` and `achievements.json`
beside the pack. `tools/overlap_check.py` checks that text is in the project's own words, and `tools/check_builds.py`
validates cult-style advice in `content/builds/`. The map is built from `content/maps/region_maps.json` with
`tools/build_maps.py`.

## Xbox sync

Off unless the build has a Microsoft app registration: set `shepherdspath.xboxClientId` in
`~/.gradle/gradle.properties` to the client id of an Entra app registration (personal Microsoft accounts, mobile
redirect `msal<clientId>://auth`, no secret).

## Building

JDK 21 and the Android SDK. `./gradlew :app:assembleDebug`, tests with `./gradlew :app:testDebugUnitTest`. Release
signing reads `shepherdspath.storeFile`, `shepherdspath.storePassword`, `shepherdspath.keyAlias` and
`shepherdspath.keyPassword` from `~/.gradle/gradle.properties`.

## Licence

Apache License 2.0. © 2026 Sovereign Edge Inc. See LICENSE and NOTICE.
