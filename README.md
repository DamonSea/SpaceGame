# Starfire

<p align="center">
  <img src="docs/media/gameplay.gif" alt="Starfire gameplay. The ship fires pixel lasers at waves of angry faces." width="400">
</p>

<p align="center">
  <b>A retro arcade space shooter written in Java.</b><br>
  Blast waves of angry faces, grab power-ups, and Rainbow Dash straight through danger.
</p>

<p align="center">
  <a href="https://github.com/DamonSea/Starfire/releases/latest"><b>⬇ Mac &amp; Windows apps</b></a>
  &nbsp;·&nbsp;
  <a href="CHANGELOG.md">What's new</a>
</p>

## Play it (no Java needed)

Download the Mac or Windows app from the [**Releases page**](https://github.com/DamonSea/Starfire/releases/latest).
Java is bundled inside, so there is nothing else to install. The steps for opening an unsigned app
the first time are listed on the release page.

## What's inside

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/media/menu.png" alt="Main menu" width="360"><br>
      <b>Two modes.</b> Classic is about surviving the waves.
    </td>
    <td align="center" width="50%">
      <img src="docs/media/menu-defense.png" alt="Main menu with Defense mode selected" width="360"><br>
      <b>Defense</b> costs you a heart for every enemy that slips past.
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/media/options.png" alt="Options screen" width="360"><br>
      <b>Make it yours.</b> Thruster colors, shot styles and colors, screen shake.
    </td>
    <td align="center">
      <img src="docs/media/crt.png" alt="Gameplay with the CRT filter and rainbow stars on" width="360"><br>
      <b>CRT filter and rainbow stars</b> for an old arcade cabinet feel.
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/media/pause.png" alt="Pause menu" width="360"><br>
      <b>Pause any time</b> to resume, change options or quit to the menu.
    </td>
    <td align="center">
      <img src="docs/media/game-over.png" alt="Game Over screen with a new best score" width="360"><br>
      <b>High scores</b> are saved for each mode.
    </td>
  </tr>
</table>

### Enemies

A new wave starts every 25 seconds. Enemies come faster and more often, and new kinds join in.

| Wave | Enemy | What it does |
|---|---|---|
| 1 | Angry Guy (red) | Falls straight down |
| 2 | Zigzagger (green) | Weaves side to side |
| 3 | Tank (purple) | Takes 3 hits |
| 4 | Shooter (orange) | Fires at you |
| 5 | Splitter (cyan) | Breaks into two fast Minis |

### Power-ups

Destroyed enemies sometimes drop a power-up, and Tanks drop them more often.

- **R** Rapid Fire, which stacks up to 3 times for faster and faster shooting
- **S** Spread Shot, which stacks if you grab another before it runs out (up to 9 shots)
- **O** Shield, which blocks one hit
- **♥** Extra Heart, up to 5

**Score multiplier.** Every Spread Shot and Rapid Fire stack you have going adds to your score
multiplier, shown under your score. Max out both and every kill is worth 7 times as much.
Let the timers run out and you're back to x1.

### Rainbow Dash

Dashing swooshes the ship sideways and makes it invincible for a moment. Anything you dash
through takes a hit, and enemy bullets in your path are wiped out. It recharges in 1.5 seconds,
and the ship flashes when it's ready.

## Controls

| Action | Keys |
|---|---|
| Move | ← / → or A / D |
| Shoot (hold to auto-fire) | Space, ↑ or W |
| Rainbow Dash | ↓ or S, plus a direction (or it goes the way you last moved) |
| Pick a mode | ← / → on the main menu |
| Pause menu | P or Esc, then ↑ / ↓ and Enter |
| Options | O on the main menu or while paused |
| Music on or off | M |

## How it started

Starfire began as an introductory Java programming assignment. The goal of the assignment was
to learn the basics of programming a game, like running a game loop, reading keyboard input,
drawing to the screen, checking for collisions and switching between a menu, gameplay and a
Game Over screen.

<p align="center">
  <img src="capture/Star%20Fire%20Running.png" alt="The original assignment version of Starfire" width="300">
  &nbsp;&nbsp;
  <img src="docs/media/gameplay.gif" alt="Starfire today" width="300"><br>
  <sub>The original assignment (left) and Starfire today (right)</sub>
</p>

The assignment version had the ship, the angry faces falling from the top, a single shot,
three hearts, a simple dash and plain text screens. Later on I came back to it and kept building.

1. **Bug fixes.** Shot enemies used to linger on screen, enemies moved at double speed, the
   window cut off the bottom of the play area, and the enemy art was being squished from 64 pixels
   down to 20.
2. **Gameplay.** Waves that ramp up, four new enemy types, power-ups, hit feedback like screen shake,
   a saved high score and a chiptune soundtrack.
3. **Arcade look.** A custom pixel font, pixel hearts, and a new menu, pause screen and Game Over screen.
4. **Options.** CRT filter, rainbow stars, thruster colors and screen shake.
5. **Defense mode,** a reworked Rainbow Dash, color-matched explosions, pixel-art laser shots and a
   proper pause menu.
6. **Releases.** Downloadable Mac and Windows apps built automatically on GitHub.
7. **Soundtrack and stacking.** Two new songs, power-ups that stack, and a score multiplier.
8. **New name.** The project started out as SpaceGame and is now called Starfire.

## Art and sound

- **Artwork.** The ship and the angry face enemies were drawn by me in [Piskel](https://www.piskelapp.com/).
  The other enemy types are recolors of the same sprite, made in code. The pixel font, hearts,
  lasers and thruster flames are drawn in code on the same 2x2 pixel grid so everything matches.
- **Music.** Two original chiptune songs, Hyperdrive and Neon Swarm, take turns while you play.
  They're written out note by note in `tools/compose_music.py`, which turns them into .wav files.
- **Sound effects.** The shooting and pop sounds come from the original assignment. The dash whoosh
  and power-up sound are generated by `tools/make_sounds.py`.

## Run it from source

You need **Java 21** or newer.

- **IntelliJ.** Open the folder and run `spacegame.SpaceGame`.
- **Terminal.** Run `./build.sh`, then `java -jar build/Starfire.jar`.

High scores and settings are saved in a `.starfire` folder in your home folder.

## Publishing a new version

1. Add a `## vX.Y.Z` section at the top of [`CHANGELOG.md`](CHANGELOG.md) listing what's new.
2. On GitHub, open **Actions**, pick **Build apps**, click **Run workflow**, type the version
   (for example `1.0.0`) and click **Run workflow**.

A few minutes later the Mac and Windows apps show up on the Releases page, with that version's
changelog section at the top. The download page text is in `packaging/RELEASE_NOTES.md`.

## Project layout

```
spacegame/
  SpaceGame.java          entry point, window and app icon
  GamePanel.java          game loop, screens, waves, collisions, drawing
  Player.java             the ship, movement, Rainbow Dash, shield
  Obstacle.java           an enemy, and how each type moves
  EnemyType.java          enemy stats (health, speed, points, color, unlock wave)
  Sprites.java            cuts up the sprite sheet and makes the recolors
  Projectile.java         laser shots and enemy bullets
  PowerUp.java, PowerUpType.java
  HUD.java, PixelFont.java    hearts, score and the pixel font
  Thruster.java, CrtFilter.java   visual options
  Settings.java, HighScore.java   saved settings and high scores
  GameMode.java           Classic and Defense
  SoundPlayer.java, MusicPlayer.java
  Star.java, Particle.java, ParticleExplosion.java, FloatingText.java
  InputManager.java, Assets.java
Images/                   ship and enemy sprites (drawn in Piskel)
Sounds/                   sound effects and music
tools/compose_music.py    writes the two soundtrack songs (Hyperdrive, Neon Swarm)
tools/make_sounds.py      generates the dash and power-up sounds
packaging/                app icons, icon script and release page text
docs/media/               README images
```
