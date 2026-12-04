# Star Fire

An arcade space shooter written in Java Swing. Blast waves of angry faces, grab power-ups, and Rainbow Dash through danger.

![Gameplay](capture/Star%20Fire%20Running.png)

## Play

Download the Mac or Windows app from the [Releases page](../../releases). Java is bundled inside, so there's nothing else to install.

## Modes

Pick a mode with ← / → on the main menu. Each mode has its own high score.

- **Classic:** survive the waves.
- **Defense:** don't let any enemy pass. Every enemy that reaches the bottom of the screen costs a heart, and shields and dashing don't protect you from these hits. Enemies spawn a little less often to make up for it.

## Controls

| Action | Keys |
|---|---|
| Move | A / D or ← / → |
| Shoot (hold to auto-fire) | Space, W or ↑ |
| Rainbow Dash: swoosh sideways, invincible, rams enemies and wipes out bullets (1.5s cooldown) | S or ↓ (+ a direction, otherwise the way you last moved) |
| Pause | P or Esc |
| Music on/off | M |
| Options (CRT filter, rainbow stars, thruster color, screen shake) | O on the menu or while paused |

## Enemies

New enemy types unlock as the waves go on:

| Wave | Enemy | What it does |
|---|---|---|
| 1 | Angry Guy (red) | Falls straight down |
| 2 | Zigzagger (green) | Weaves side to side |
| 3 | Tank (purple) | Takes 3 hits |
| 4 | Shooter (orange) | Fires at you |
| 5 | Splitter (cyan) | Breaks into two fast Minis |

## Power-ups

Enemies sometimes drop these (tanks drop them more often):

- **R**: Rapid Fire
- **S**: Spread Shot
- **O**: Shield, which blocks one hit
- **♥**: Extra Heart, up to 5

## Running from source

- **IntelliJ:** open the folder and run `spacegame.SpaceGame`.
- **Terminal:** run `./build.sh`, then `java -jar build/StarFire.jar` (needs Java 21+).

## Making a release

1. Add a `## vX.Y.Z` section to `CHANGELOG.md`.
2. On GitHub, go to **Actions → Build apps → Run workflow**, type the version (for example `1.0.0`) and click **Run**.

GitHub builds the Mac `.dmg` and Windows `.zip` and publishes them on the Releases page.

## Regenerating assets

- `python3 tools/make_sounds.py` rebuilds `Sounds/music.wav` and `Sounds/powerup.wav` (needs numpy).
- `python3 packaging/make_icon.py` rebuilds the app icons from the ship sprite (needs Pillow).
