# Shepherd's Path — art prompts for Gemini

Spencer makes all art in Gemini, and Claude writes the prompts. Each prompt below gives the exact output size and
where the file goes. Drop the image at that path (or anywhere, and say where), and Claude will cut it, size it and
wire it in.

**Fan policy.** Shepherd's Path is unofficial, so no art may show the game's characters: no lamb hero, no Ratau, no
bishops, no One Who Waits. It also may not show the game's logo or lettering. Every prompt below already says this.
If Gemini slips one in anyway, regenerate.

## House style (pasted into every prompt)

> Style: hand-drawn 2D cartoon with thick, confident black ink outlines and flat cel shading. It should feel cute and
> creepy at once, like a storybook about a cult. The palette is night-black (#120C10) backgrounds, glowing scarlet
> (#E8293A) for the focal accent, bone-cream (#F2E6CF) highlights, deep-sea teal (#3FA39A), sage green (#9DB58A) and
> touches of dusty magenta (#7A3A6E). Motifs are spiky occult sigils, thorns, triangles, a single watching eye,
> candles and stained-glass arches. Use no text unless asked. Do not show any character or logo from Cult of the
> Lamb, and do not show a lamb or sheep. This is original art.

---

## 1. App icon: `art/icon-source.png`, 1024×1024

> [House style] A square app icon. In the centre is a bone-cream shepherd's crook, curled at the top, with a small
> scarlet three-pointed crown resting on the curl. Behind it is a round thorned sigil: a black disc rimmed by eight
> sharp ink thorns, and a faint scarlet glow behind the whole mark. The background is solid night-black (#120C10).
> Keep everything inside the central 66% so it survives a circular crop. Use bold, simple shapes that still read at
> 48 pixels. No text.

Claude then makes the adaptive icon layers, the monochrome icon, the Play 512 icon, and the site's `icon.svg` and
favicon from it.

## 2. Wordmark: `art/wordmark.png`, 2000×600, plain white background

> [House style] The words "SHEPHERD'S PATH" as a hand-lettered title. The letters are spiky and gothic but chunky and
> friendly. They are bone-cream with a thick black ink outline and a hard black drop shadow. A small scarlet crown
> sits over the apostrophe. Lay it out on one line and centre it. Put it on a plain flat pure-white background so it
> can be cut out. Do not imitate the Cult of the Lamb logo.

This goes in the site header, the splash and the feature graphic.

## 3. Play Store feature graphic: `fastlane/metadata/android/en-US/images/featureGraphic.png`, 1024×500

> [House style] A wide banner at night. A winding bone-cream footpath leads from the bottom left towards a small
> hill. On the hill is a ring of candles around a glowing scarlet thorned sigil. Dark pine silhouettes frame both
> sides, with teal mist in the valley. Leave the left 55% fairly calm and dark so a title can sit there. No text,
> no characters, no animals.

## 4. Social preview: `../shepherds-path-site/og.png`, 1200×630

> [House style] The same night scene as a feature banner, wider. A glowing scarlet thorned sigil sits on a hill
> ringed by candles, with a bone-cream path winding towards it and teal mist below. Leave the left half calm for a
> title. No text, no characters.

## 5. Land sigils (six images): `art/sigils/<land>.png`, 512×512 each, plain white background

Use this template for each one:

> [House style] A single round emblem. It is a black disc with a thick ink rim and a thin scarlet inner ring, and
> eight sharp black thorns radiating from the edge. Inside the disc, on a **{FIELD}** field, is a bold
> bone-cream **{CHARGE}**. Centre it on a plain flat pure-white background. No text.

| File | FIELD | CHARGE |
|---|---|---|
| `cult.png` | deep blood-black | three-pointed scarlet crown with a single eye in the middle point |
| `darkwood.png` | dark forest green | a single tall pine tree |
| `anura.png` | olive-sage green | a round-capped mushroom with three spots |
| `anchordeep.png` | deep-sea teal | three stacked curling waves |
| `silk-cradle.png` | dusty magenta | a spider web with eight spokes |
| `woolhaven.png` | pale frost grey (charge in dark slate instead of cream) | a six-armed snowflake |

These replace the code-drawn sigils on the map and the site, if you like them better.

## 6. Card frame, 9-slice: `art/frame-card.png`, 512×512, plain white background

> [House style] An empty rectangular frame for a UI card. It has a thick black ink outer border with slightly wobbly
> hand-drawn lines and a thin scarlet inner line. Each corner has a small thorn flourish. The inside is flat
> night-black (#1A1117). The four edges must be plain and even between the corners so the frame can be stretched.
> No text.

## 7. Tarot card frame: `art/tarot-frame.png`, 600×1000, plain white background

> [House style] An empty tarot card frame, portrait. It has a stained-glass arch at the top, a thick black ink border
> and a thin scarlet inner line, small thorns and a single watching eye at the top centre, and a blank banner at the
> bottom for a name. The centre is flat night-black and empty. No text.

This goes behind the tarot, relic and fleece pages.

## 8. Map sea texture (optional): `art/sea-tile.png`, 1024×1024, seamless

> A seamless tiling texture of dark deep-sea teal water (#0E2A2D to #24605E), with faint hand-drawn ink swell lines
> and a few tiny bone-cream sparkles, in flat cartoon style. It must tile with no visible seams. Nothing else in the
> image.

---

**Fonts** are not a Gemini job. The display face is New Rocker (SIL Open Font Licence). It is bundled in
`app/src/main/res/font/new_rocker.ttf` and `../shepherds-path-site/fonts/`, and its licence is in
`content/NEW_ROCKER_OFL.txt`.

## Delivered (2026-12-07)

All eight came back. The originals are in `art/`, and `art/` plus the cutting script settings are the source for
everything below:

- icon → `res/drawable-nodpi/ic_launcher_art.png` (adaptive foreground, sigil shrunk into the safe zone), Play
  `icon.png`, site `images/icon-*.png`
- wordmark → app map header (no playthrough yet), site header
- banner → Play `featureGraphic.png`, site `images/banner.jpg`
- link preview → site `images/og.jpg` (og:image)
- sigils → `res/drawable-nodpi/sigil_*.png` on the world map, site `images/sigils/`
- card frame → not used; the code-drawn ink frame does the same job more crisply at every size
- tarot frame → header card on tarot, relic and fleece pages (app and site)
- sea tile → world-map sea in the app and on the site
