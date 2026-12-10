# Shepherd's Path — Google Play submission sheet

This sheet is for the Sovereign Edge Inc. Play Console (spencer@sovereignedgeinc.com, `/u/2/` in Chrome). It follows
the same path as Getaway Guide, Silent Path and Waking Path. Anything legal, such as accepting terms, confirming trader
status, paying a fee or entering a code, stays with Spencer.

## Build

| | |
|---|---|
| Package | `com.sovereignedge.shepherdspath` |
| Version | 0.1.1 (versionCode 2): the same build as GitHub Releases and F-Droid |
| Bundle | `app/build/outputs/bundle/release/app-release.aab` (about 16 MB, so Spencer picks it in the browser), copied to `~/Downloads/shepherds-path-0.1.1.aab` |
| Signing | Release key `~/.android-keys/shepherdspath-release.jks`, alias `shepherdspath`, cert SHA-256 `C4:B6:60:A0:…:40:6B:E6`. Use it as both the **app signing key** and the **upload key** through Play App Signing: App signing → Change key → Export and upload from Java keystore (PEPK). Spencer runs PEPK; the keystore password is `shepherdspath.storePassword` in `~/.gradle/gradle.properties` (`grep … \| cut -d= -f2 \| pbcopy`). Download this app's own `encryption_public_key.pem`. |
| Native symbols | The release build now ships `debugSymbolLevel = SYMBOL_TABLE`, so the "no debug symbols" warning should not appear. |
| Edition | One edition. Unlike the Project DeepWeb guides, nothing in this guide needs a separate Play pack. |

## Store listing (from `fastlane/metadata/android/en-US`)

- **App name:** Shepherd's Path (15/30)
- **Short description:** `short_description.txt` (74/80)
- **Full description:** `full_description.txt` (1,341/4,000)
- **App icon:** `images/icon.png` (512×512) **AI-generated** (Gemini)
- **Feature graphic:** `images/featureGraphic.png` (1024×500) **AI-generated** (Gemini)
- **Phone screenshots:** `images/phoneScreenshots/1-map … 6-story.png`, 1080×2160. These are real captures from the
  app. **1-map** and **4-tarot** are labelled AI-edited, because they show the Gemini-made sigils, sea tile and tarot
  frame. The other four are not labelled. Attach them from the asset library one at a time to keep the order: map,
  Now, doctrines, tarot, follower forms, story.
- **Category:** Books & Reference. **Tags:** guides, games.
- **Contact:** spencer@sovereignedgeinc.com; website https://waypoint.sovereignedgeinc.com (type the `https://`, or Play
  saves it as http).
- **Privacy policy:** https://github.com/sovereign-edge/shepherds-path/blob/main/PRIVACY.md

## App content declarations (the same facts as the other guides)

- **Ads:** none.
- **App access:** everything works without signing in.
- **Target audience:** 18+.
- **Data safety:** the offline-only guide collects and shares no data (no developer server, no account, no analytics).
  Because Google Play defines collection to include optional off-device transmissions to third-party services, assess
  **collection** and **sharing** separately in the Data safety form for each opt-in feature (all encrypted in transit;
  Sovereign Edge Inc. receives nothing):
  - *Optional AI chat / guide generation (Anthropic API):* sends user-entered questions and guide/playthrough context to
    `api.anthropic.com` under the user's own API key.
  - *Optional Steam sync (Steam Web API):* sends the user's Steam ID / vanity name and Steam Web API key to Steam to
    fetch unlocked achievements.
  - *Optional Xbox sync (Xbox Live):* sends the user's Xbox account credentials/tokens to Xbox Live to fetch unlocked
    achievements.
- **Advertising ID:** not used.
- **Government, financial or health features:** none.
- **News app:** no.
- **Trader status:** inherits the account's trader status.

## Content rating (IARC): suggested answers

IARC counts things that are **mentioned** in a guide's text, not only things shown. These counts come from a search of
the 0.1.1 guide (680 pages):

| Topic | Found | Suggested answer |
|---|---|---|
| Violence | 94 pages: sacrifice, execution, killing bosses, blood | Yes, referred to, fantasy and cartoon. No realistic gore is shown; the app has no images of it. |
| Drugs | 12 pages: the Brainwashing ritual (mushrooms) | Yes, referred to |
| Alcohol | 9 pages: Drinkhouse, drinks, drunk followers | Yes, referred to |
| Tobacco | none: the one "smoke" is a weapon's old name, Smoke Bomb | No |
| Gambling | 27 pages: Knucklebones dice bets, wagers | Referred to only. The app has **no** real or simulated gambling. |
| Sexual content | 42 pages: marriage, kissing (a Loyalty action), the "Rite of Lust" ritual name | Mild romantic references only. No nudity, no sexual content. |
| Crude humour | 21 pages: poop, vomit (cult hygiene) | Yes, if asked |
| Cannibalism | 13 pages: "follower meat", a cannibal trait | Counts under violence. Mention it if a free-text box asks. |
| Horror | 17 pages: demons, the occult | Yes, fantasy horror themes |
| Profanity | none | No |
| User interaction / online content | optional AI chat (user-written questions, AI answers) | Yes, as for Getaway Guide |

Expect about **ESRB Teen or Mature 17+, PEGI 12 to 16** (Silent Path came out Mature 17+, Waking Path Teen).
Questionnaire gotchas: Next stays disabled until you press the in-form **Save**, and reopening an unfinished
questionnaire unticks the terms box.

## Release

- **Track:** production. The org account needs no 12-tester closed test.
- **Countries:** all 178.
- **Managed publishing:** turn it **on** for this app before sending for review. New apps start with it off.
- **Release notes (en-US):** First release on Google Play: an offline guide to Cult of the Lamb and Woolhaven, with the
  story in order, a doctrine planner, every follower form, tarot card, relic and fleece, and a painted map of the lands.
- After approval, Spencer presses **Publish** on the Publishing overview.

## Not affiliated

The listing and the app both say Shepherd's Path is unofficial and not affiliated with, endorsed by or sponsored by
Massive Monster or Devolver Digital. Massive Monster has no written fan-content policy; it welcomes fan work and bans
selling fan merchandise. The app is free, has no ads and contains no game artwork.
