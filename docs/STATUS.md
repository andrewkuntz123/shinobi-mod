# Status

Version 0.12.0, checked 2026-12-28 on one PC (Windows 11, RTX 4080, 32 threads).

## What was tested

All tests play the real game. 53 test runs with 442 checks pass, and so do the five games that check the finished JAR. In the first full run three failed. Two were checks that had to change (the new lesson bonus, and a check that looked too late), and one game stopped responding while loading. All three then passed. After the last change, which keeps the attack scene at full frame rate, `AttackTest`, `LearnTest` and the finished JAR were run again.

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
| The attack scene | `AttackTest` | Starts by itself in a new village, really breaks it, wakes you at the gate unhurt, breaks nothing when replayed, can be skipped, and survives quitting in the middle |
| Ruins and rebuilding | `RuinTest` | Roads stay open, a player's chest is left alone, and after all eight chapters the village has the same blocks as before the attack, apart from grass growing |
| Rebuilding missions | `StoryTest` | Digging, techniques, fighting, freeing people, handing over, a reload, Peaceful, and the raid, through chapters 1 to 7. The raiders were removed by the test, not fought. Chapter 8 was only completed by command |
| Lessons, commands, scroll pages | `LearnTest` | The `/shinobi` commands, who may use them, and pictures of every page. Across all tests, each of the 28 lessons was learned at least once |
| Tools, loot, menu, settings | `ToolsTest` | Recipes, thrown tools, blade finisher, drops, and real mouse clicks |
| Clans and missions | `ProgressTest`, `WildsTest` | Joining, all four bloodlines, element bonus, and slaying and scouting missions |
| Night encounters | `WildsTest` | Rogues, Stag and Bell at the right rank and weather, and none by day |
| Village and residents | `VillageTest`, `PeopleTest`, `SurvivalWorldTest` | Building, dialogue, services, and eight natural worlds: placement, the attack, waking up safely, the ruined gate road, and rebuilding everything |
| Saving | `SaveTest` | Clan, renown, mastery, mission, village, residents, owl, squad and hunt after a reload |
| Older worlds | `UpgradeTest` | A world saved by the real 0.11.0 opens, keeps its progress and its finished village, and ticks off lessons the player already knows |
| Effects | `EffectGalleryTest` | Pictures of the techniques, checked by eye |
| Finished JAR | `tools/test_release.sh` | `CombatTest`, and two players in one hosted world: fighting, seeing each other's owl and wall running, watching the attack, and rebuilding together |

## Performance

`tools/measure_performance.sh`, 1920x1080, no frame limit, looking across the village at 20 residents:

| Scene | Average | Slowest 1% of frames |
|---|---|---|
| No effects | 2,644 fps | 0.8 ms |
| One technique at a time | 2,248 fps | 1.1 ms |
| 10 large techniques at once | 1,181 fps | 1.9 ms |
| 40 large techniques at once | 469 fps | 4.3 ms |
| The attack scene, with the village falling | 1,414 fps | 2.4 ms |

The owl was not measured. The world took about 1.5 to 1.8 ms of each 50 ms server tick. This is a fast PC, so read these as the relative cost of effects, not as what other computers will reach.

## Crash while loading

On the test PC the game sometimes crashes while loading, before any world opens (Windows error 0xC0000005). `tools/test_startup.sh` has now started it 48 times: 22 of 24 loaded with Hollow Moon, and 22 of 24 without it. It happens just as often without the mod, so it does not come from Hollow Moon. The cause is not known. Starting the game again works.

## Not tested

See [Known limitations](../README.md#known-limitations).
