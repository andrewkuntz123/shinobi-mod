# Hollow Moon: Shinobi Legacy

A shinobi adventure mod for Minecraft: chakra combat with custom shader effects, clans with bloodline powers, and a hidden village under a broken moon. It is inspired by ninja anime, but the world, characters, techniques and art are original.

> **In development (0.1.0).** You can play it from source today. There is no release yet, and several features are unfinished or untested. See [What's missing](#whats-missing).

![Tsukikage, the village under the moon shard](docs/images/village.png)

| Lantern Colossus | Moonfall |
|---|---|
| ![Lantern Colossus](docs/images/lantern-colossus.png) | ![Moonfall](docs/images/moonfall.png) |
| **Cinder Bloom** | **The Glass Stag** |
| ![Cinder Bloom](docs/images/cinder-bloom.png) | ![The Glass Stag](docs/images/glass-stag.png) |

## Requirements

| | Version |
|---|---|
| Minecraft: Java Edition | 26.4.1 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.170.1+26.4.1 or newer |
| Java | 25 |

Fabric API is the only other mod needed.

## Try it

You need Java 25. From the project folder on Windows:

```powershell
.\gradlew.bat runClient
```

On macOS or Linux, use `./gradlew runClient`. The first run downloads Minecraft and takes longer.

To build a JAR instead:

```powershell
.\gradlew.bat build
```

This creates `build/libs/hollowmoon-fabric-26.4.1-0.1.0.jar`. It should go in the `mods` folder of a Fabric 26.4.1 profile next to Fabric API, but the JAR has not been tested in a CurseForge profile yet.

### First steps

1. Create a **new** world with structures turned on. The village, Tsukikage, builds itself near spawn.
2. Run `/tsukikage where` to get its coordinates, then enter through the south gate.
3. Press **J** to choose a clan (the choice is permanent) and take a mission.
4. Press **R** to cast. Defeating monsters and finishing missions earns renown, which raises your rank.

Existing worlds are never changed automatically. An operator can run `/tsukikage build` to place the village at their position. It replaces everything within about 70 blocks, plus a road to the south, so back up the world first.

## Controls

| Key | Action |
|---|---|
| R | Cast the selected technique |
| G | Next technique (sneak + G for the previous one) |
| Left Alt | Dash (hold back to dash backward) |
| V | Use your clan's bloodline power |
| J | Open the Shinobi Scroll: clan, missions and techniques |
| Sneak | Recover chakra faster while standing on the ground |

Keys can be changed in Minecraft's Controls screen.

## What's in the game

### Techniques

| Technique | Element | Rank needed | Chakra |
|---|---|---|---|
| Crescent Gale | Gale | Initiate | 18 |
| Thornbolt | Volt | Initiate | 26 |
| Cinder Bloom | Ember | Lantern | 42 |
| Moonfall | Hollow | Blade | 85 |
| Lantern Colossus | Hollow | Shade | 150 |

Techniques get stronger with your rank and with practice.

### Ranks

Initiate (0 renown), Lantern (120), Blade (450), Shade (1,200), Eclipse (3,000).

### Clans

Each clan deals 20% more damage with one element and has a bloodline power.

| Clan | Element | Bloodline power |
|---|---|---|
| Asagiri | Tide (no Tide technique yet) | Reveals nearby enemies and speeds you up |
| Kurogane | Stone (no Stone technique yet) | Hardens your skin against damage |
| Hoshikawa | Volt | Launches you toward where you aim |
| Yorukaze | Hollow | Turns you invisible and stronger, best in the dark |

### World

- **Tsukikage:** a village about 140 blocks wide around a crater lake, with 18 residents. Some offer missions, healing or food.
- **Ashen Hand rogues:** outlaw shinobi who can ambush you at night from Lantern rank.
- **The Glass Stag:** a boss that can appear at night from Blade rank, outside the village.

## Graphics settings

Edit `config/hollowmoon-visuals.json` while the game is closed.

| Setting | Default | Range | Effect |
|---|---|---|---|
| `effectDistance` | 160 | 32 to 256 | How far away techniques are drawn, in blocks |
| `maxEffects` | 96 | 8 to 256 | Most effects drawn at once |
| `screenShake` | 1.0 | 0 to 2 | Shake strength; 0 turns it off |

## What's missing

**Not built yet**
- Two more bosses and three more techniques
- Guarding, melee combos, and shinobi weapons and tools
- Sound for the techniques
- An in-game settings screen

**Built but not tested**
- Multiplayer with two or more players
- Saving and reloading a world
- Performance on different computers
- Random night encounters
- Cinder Bloom's damage, scouting missions, and three of the four bloodline powers in play
- Graphics settings other than the defaults

**Known issue:** where the village cuts into a tall hill, it leaves a sheer, artificial-looking cliff.

[docs/STATUS.md](docs/STATUS.md) tracks each system in detail.

## Development

| Path | Contents |
|---|---|
| `src/main` | Game rules, world and networking (server and client) |
| `src/client` | Effects, shaders, models, HUD and menus |
| `src/gametest` | Automated tests that play the real game |
| `docs/DESIGN.md` | World, techniques and art direction |
| `docs/ARCHITECTURE.md` | Technical decisions and code layout |

Run the in-game tests from Git Bash or another Bash shell. Up to three game windows open at once:

```bash
tools/test.sh CombatTest ProgressTest PeopleTest VillageTest SurvivalWorldTest:1001 EffectGalleryTest
```

Logs go to `build/lanes/` and screenshots to `build/run/lane-<test>/screenshots/`.

To preview an effect without casting it, use `/hmfx <name>` in-game, for example `/hmfx moonfall`.

## License

All rights reserved. This is a fan-made mod, not affiliated with Mojang or Microsoft.
