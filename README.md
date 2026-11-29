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

Today it checks the client fixes of the audit, and fails the run when one goes wrong:
- a login clears everything the client was told about the world before it (as a server switch behind a proxy needs);
- right after a login, with no class weapon held, the mastery menu shows the player's real level;
- with the scythe held, G opens the inventory and Tab does not;
- with "Sneak: Toggle" on, a tap of the sneak key casts Crimson Pact.

It takes a picture of the mastery menu and one of the HUD in first person.
The checks of finished work stay in the history of `ScreenshotDirector`.
CI runs it too, in the `client` job on a virtual display, so a crash while the client loads fails the build. Its pictures
are kept as the `screenshots` artifact of the run.
