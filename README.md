# Arms of Another World

A NeoForge 1.21.1 mod about weapons from other worlds. Each weapon is a class: holding it gives you its own combo
attacks on the left mouse button, a passive, three abilities and an ultimate that show up in the HUD. Abilities cost
nothing but cooldowns, and your mastery of each class is kept on you, not on the weapon.

Requires Minecraft 1.21.1, NeoForge 21.1.267 or newer, Java 21, and [GeckoLib](https://modrinth.com/mod/geckolib) 4.9 or
newer for the animated models. `runClient` and `runServer` fetch it themselves; a normal install needs its jar in the mods
folder.

## Layout

- `src/framework/`: the reusable layer under the mod. It knows no class, weapon or mod name.
- `src/main/`: the mod itself. It depends on the framework, never the other way round.
- `src/test/`: unit tests that run without the game.
- `src/gametest/`: in-game tests, run on a headless server and not packaged into the jar.
- `docs/`: the [concept design document](docs/CONCEPT_DESIGN_DOCUMENT.md) and the
  [game design document](docs/GAME_DESIGN_DOCUMENT.md).

## Build

```
./gradlew build
```

The jar is written to `build/libs/armsofanotherworld-<version>.jar`.

## Test

```
./gradlew test               # unit tests
./gradlew runGameTestServer  # in-game tests, exits non-zero on failure
```

## Run

```
./gradlew runClient
./gradlew runServer          # needs run/eula.txt containing eula=true
```

### Screenshots (development)

```
./gradlew runClientShots
```

Starts the client in its own game folder (`runs/shots`), opens a flat test world by itself, puts the player in a set scene
holding the scythe, runs the check of the work in progress in `ScreenshotDirector`, saves its pictures to
`runs/shots/screenshots/` and closes the game. It opens a game window for a short while (silent: the narrator screen, the music and the tutorial hints are turned off), and nothing in it happens unless the game is
started with `-Darmsofanotherworld.screenshots=true`, which only this task sets.

Today's check is the inspect key: with the scythe held at full mastery the run holds the key, waits for the overlay,
points at the Attack Speed cell and then at Blood Siphon's slot (with Longer Siphon picked, whose line and the
level 10 line follow the description), checks each tooltip's text and saves
`01_stat_tooltip.png` and `02_ability_tooltip.png`, then lets the key go and checks that the overlay closes and that it
never opens while the GUI is hidden. It then moves the stats panel to the top right corner, with a Speed effect on, and to
the bottom left one, checks that it is drawn there below the effect's icon and that the inspect key still finds its cells,
and saves `03_panel_top_right.png` and `04_panel_bottom_left.png`. It also builds the tooltip of every stat and ability
and fails on a "Format error", a "%%" or a raw language key, and checks that a text naming abilities gets their
names in gold. The checks of finished work stay in the history of
`ScreenshotDirector`.
CI runs it too, in the `client` job on a virtual display, so a crash while the client loads fails the build. Its pictures
are kept as the `screenshots` artifact of the run.
