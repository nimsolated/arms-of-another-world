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

Today's check is the critical hit's damage number: the server makes a combo hit on one snow golem at 0% Critical Chance
and one on another at 100%, the run waits until the client has a plain number and a critical one, and saves
`01_critical_pop.png` right after the crit (the critical number popping in bold and white-gold over its star burst and
sparks) and `02_critical_number.png` once it has settled to 1.5 times the plain one's size. A number that never arrives, or a critical
one that is not marked, fails the run. The checks of finished work stay in the history of `ScreenshotDirector`.
CI runs it too, in the `client` job on a virtual display, so a crash while the client loads fails the build. Its pictures
are kept as the `screenshots` artifact of the run.
