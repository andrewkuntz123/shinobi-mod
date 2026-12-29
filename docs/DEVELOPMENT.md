# Development

You need Java 25. The Gradle wrapper downloads everything else.

| Task | Windows | macOS or Linux |
|---|---|---|
| Play from source | `.\gradlew.bat runClient` | `./gradlew runClient` |
| Build the JAR into `build/libs/` | `.\gradlew.bat build` | `./gradlew build` |

## Code

| Path | Contents |
|---|---|
| `src/main` | Game rules, world and networking (server and client) |
| `src/client` | Effects, shaders, models, HUD and menus |
| `src/gametest` | Automated tests that play the real game |
| `tools` | Test runners and the scripts that paint the textures (Python, no packages) |

The server decides everything. A client only says what the player wants to do, and draws the effects the server announces.

**To add a technique:** register it in `JutsuRegistry` with its cost, cooldown, rank, hand signs and behaviour. If it flies along the aim, add it to `AIMED` in `JutsuCaster` so it can clash. Then add its effect in `client/fx/effect`, a line in `FxFactory`, a sound in `FxSound`, and its name in `en_us.json`.

**To change the fight with Hollowmaw:** `entity/WakingMaw` holds the phases and moves, `moon/InnerMoon` the rules, `moon/Arena` the place, and `client/fx/effect/MawFight` the marks and effects. `MoonTest:look_start`, `look_moves` and `look_end` take pictures of all of it, and `MoonTest:bout` times a simple fighter.

**To change the attack scene:** `story/Script` is the timetable that both sides follow. It also holds the camera shots. `story/Attack` breaks the village on the server, `client/story/Theater` keeps the viewer's clock, and `client/fx/effect/Maw` the effects.

**To change a rebuilding chapter:** tasks and rewards are in `world/Chapter`, its marked places are in `Plan.spots` and `world/Errands`, what it builds is in `Tsukikage.restore`, and who returns is in `Rebuild.comeHome`. `RuinTest` checks that the village ends up exactly as it was.

## Tests

Run these from Git Bash or another Bash shell. They open real game windows, so expect several at once.

| Command | What it checks |
|---|---|
| `tools/test.sh CombatTest BossTest ...` | The named tests, each in its own game. `HM_JOBS` sets how many run at once |
| `tools/test_release.sh` | The finished JAR outside the development setup: two players fighting, two players watching the attack and rebuilding, two players against Hollowmaw, and the combat test. Add `fight`, `scene`, `moon` or `solo` to run one part |
| `tools/measure_performance.sh` | Frame and server times in the village, or with `moon` in the fight with Hollowmaw. Run `SaveTest` first |
| `tools/test_startup.sh` | Starts the game repeatedly with and without the mod and counts crashes |

A name after a colon runs one part of a test, so the parts can run side by side:

| Test | Parts |
|---|---|
| `LegacyTest` | `signs`, `eyes`, `clash`, `beasts`, `gallery` |
| `StrideTest` | `water`, `walls`, `leap`, `swap` |
| `OwlTest` | `seal`, `wild` |
| `RivalTest` | `schools`, `hunt`, `raid` |
| `SquadTest` | `squad`, `exam` |
| `RuinTest` | `ruin`, `first`, `last` |
| `AttackTest` | `scene`, `memory`, `leave`, `early`, `near` |
| `StoryTest` | `road`, `market`, `wall`, `raid` |
| `GrandGalleryTest` | `small`, or the id of one of the five large techniques |

`UpgradeTest` opens a world from an older version. Set `HM_OLD_WORLD` to the world folder left by that version's `SaveTest`; without it, the test does nothing. `UpgradeTest:0.12.0` opens `world-0.12.0` inside that folder instead, and names with `half` or `ruined` are checked as worlds with an unfinished village. The raid, squad, world, ruin, attack and story tests need `HM_LIMIT=400`.

 `SurvivalWorldTest:1001` runs that test with world seed 1001. Logs go to `build/lanes/`, screenshots to `build/run/<lane>/screenshots/`.
