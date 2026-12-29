# Status

Version 0.13.0, checked 2026-12-29 on one PC (Windows 11, RTX 4080, 32 threads).

## What was tested

All tests play the real game. 58 test runs with 495 checks pass, and so do the seven games that check the finished JAR. After that full run one line changed, so that the beast cannot be summoned outside the moon. The five `MoonTest` runs that check the fight, `UpgradeTest` and the finished JAR were run again after it.

In the first try of the finished JAR, one of the seven games crashed while loading (see below). It passed when run again.

| Area | Test | What it covers |
|---|---|---|
| Techniques, chakra, dash, rank locks | `CombatTest`, `TechniqueTest` | Damage, costs, cooldowns, refusals and sound cues |
| Guard, Afterimage, combos | `DuelTest` | Blocking, perfect guard, guard break and launch |
| Hand signs, Phase Eyes, clashes, beasts | `LegacyTest` | Timing, breaking off, every eye phase, winning and losing a clash, contracts, and beasts fighting and healing |
| Movement and Log Swap | `StrideTest` | Real key presses: walking on water and sinking, climbing, running along and kicking off walls, leaping, swapping, and what each costs |
| The sealed owl | `OwlTest` | Sealing, mantle, letting loose, her three attacks, grip, losing control and recovery |
| Rivals, hunts, raids | `RivalTest` | All five schools, the Five Fingers in order, and a raid won and a raid lost in the real village |
| Squad and exam | `SquadTest` | Teammates fighting, healing, falling and returning, lessons, the whole exam, and failing it |
| Large techniques | `GrandGalleryTest` | Rank lock and damage of all five, and pictures of every new effect, checked by eye |
| Bosses | `BossTest`, `PeopleTest` | Attacks land, rewards, and the rank lock on Regent Null |
| Hollowmaw, the fight | `MoonTest` | Who may enter and when, low gravity, the edge, the unbreakable floor, every attack landing on someone who stands still and missing someone who does the right thing, cutting a tail, the pillar, the black sun, falling and keeping everything, winning, and Hollow Breath |
| Hollowmaw, how it looks | `MoonTest` pictures | Its entrance, every attack, all three phases and the ending, checked by eye |
| The attack scene | `AttackTest` | Starts by itself in a new village, really breaks it, wakes you at the gate unhurt, breaks nothing when replayed, can be skipped, and survives quitting in the middle |
| Ruins and rebuilding | `RuinTest` | Roads stay open, a player's chest is left alone, and after all eight chapters the village has the same blocks as before the attack, apart from grass growing |
| Rebuilding missions | `StoryTest` | Digging, techniques, fighting, freeing people, handing over, a reload, Peaceful, and the raid, through chapters 1 to 7. The raiders were removed by the test, not fought. Chapter 8 was only completed by command |
| Lessons, commands, scroll pages | `LearnTest` | The `/shinobi` commands, who may use them, and pictures of every page. Across all tests, each of the first 28 lessons was learned at least once, and the 29th by winning in `MoonTest` |
| Tools, loot, menu, settings | `ToolsTest` | Recipes, thrown tools, blade finisher, drops, and real mouse clicks |
| Clans and missions | `ProgressTest`, `WildsTest` | Joining, all four bloodlines, element bonus, and slaying and scouting missions |
| Night encounters | `WildsTest` | Rogues, Stag and Bell at the right rank and weather, and none by day |
| Village and residents | `VillageTest`, `PeopleTest`, `SurvivalWorldTest` | Building, dialogue, services, and eight natural worlds: placement, the attack, waking up safely, the ruined gate road, and rebuilding everything |
| Saving | `SaveTest` | Clan, renown, mastery, mission, village, residents, owl, squad and hunt after a reload |
| Older worlds | `UpgradeTest` | A world saved by the real 0.11.0, and one saved minutes before 0.12.0 was released, open, keep their progress and their finished village, tick off lessons the player already knows, and let a Shade into the shard |
| Effects | `EffectGalleryTest` | Pictures of the techniques, checked by eye |
| Finished JAR | `tools/test_release.sh` | `CombatTest`, and two players in one hosted world: fighting, seeing each other's owl and wall running, watching the attack, rebuilding together, and fighting Hollowmaw, where one falls and the other wins |

## How hard Hollowmaw is

Nobody has played the fight yet. `MoonTest:bout` lets a simple fighter with a Shade's techniques stand in front of it and attack without ever dodging, kept alive by the test. It won in 104 seconds and took 252 damage, about 12 times a player's health. So it cannot be won by standing still, but how hard it is for someone who dodges is not known.

## Performance

`tools/measure_performance.sh`, 1920x1080, no frame limit, looking across the village at 20 residents, and inside the moon (`tools/measure_performance.sh moon`):

| Scene | Average | Slowest 1% of frames |
|---|---|---|
| No effects | 2,760 fps | 0.7 ms |
| One technique at a time | 2,402 fps | 0.9 ms |
| 10 large techniques at once | 1,403 fps | 1.5 ms |
| 40 large techniques at once | 563 fps | 3.2 ms |
| The attack scene, with the village falling | 1,523 fps | 2.1 ms |
| Hollowmaw, first phase | 1,532 fps | 2.1 ms |
| Hollowmaw, black sun and falling shards | 1,436 fps | 1.4 ms |
| Hollowmaw, its breath | 1,189 fps | 1.5 ms |

The owl was not measured. The world took about 0.9 to 1.7 ms of each 50 ms server tick. This is a fast PC, so read these as the relative cost of effects, not as what other computers will reach.

## Crash while loading

On the test PC the game sometimes crashes while loading, before any world opens (Windows error 0xC0000005). `tools/test_startup.sh` has now started it 64 times: 30 of 32 loaded with Hollow Moon, and 29 of 32 without it. It happens just as often without the mod, so it does not come from Hollow Moon. The cause is not known. Starting the game again works.

## Not tested

See [Known limitations](../README.md#known-limitations).
