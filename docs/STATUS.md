# Status

Version 0.14.0, checked 2026-12-29 on one PC (Windows 11, RTX 4080, 32 threads).

## What was tested

All tests play the real game. 65 test runs with 547 checks pass, and so do the seven games that check the finished JAR.

In the full run, 63 of the 65 passed at the first try. The other two were a text slightly too wide for its page, and a test that counted villagers before all of the village was loaded. Both were corrected and run again. Nothing else in the mod changed after the full run.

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
| The attack scene | `AttackTest` | Starts by itself in a new village, really breaks it, wakes you at the gate unhurt, breaks nothing when replayed, can be skipped, and survives quitting in the middle or while the village is still being raised. Also with a render distance of 6. Pictures of the whole scene, checked by eye |
| Ruins and rebuilding | `RuinTest` | Roads stay open, a player's chest is left alone, and after all twelve chapters the village has the same blocks as before the attack, apart from the eight road braziers, which stay, and grass growing |
| Rebuilding missions | `StoryTest` | All twelve chapters: braziers, splinters, pages, watch fires, digging, techniques, freeing people, handing over, a reload, Peaceful, and the raid. The raiders were removed by the test, not fought |
| Lessons, commands, scroll pages | `LearnTest` | The `/shinobi` commands, who may use them, and pictures of every page. Across all tests, each of the first 28 lessons was learned at least once, and the 29th by winning in `MoonTest` |
| Tools, loot, menu, settings | `ToolsTest` | Recipes, thrown tools, blade finisher, drops, and real mouse clicks |
| Clans and missions | `ProgressTest`, `WildsTest` | Joining, all four bloodlines, element bonus, and slaying and scouting missions |
| Night encounters | `WildsTest` | Rogues, Stag and Bell at the right rank and weather, and none by day |
| Village and residents | `VillageTest`, `PeopleTest`, `SurvivalWorldTest` | Building, dialogue, services, and eight natural worlds: placement, the attack, waking up safely, the ruined gate road, and rebuilding everything |
| Saving | `SaveTest` | Clan, renown, mastery, mission, village, residents, owl, squad and hunt after a reload |
| Older worlds | `UpgradeTest` | Worlds from 0.11.0, 0.12.0 and 0.13.0 open, keep their progress and their smaller village, tick off lessons the player already knows, and let a Shade into the shard. A 0.13.0 village left in ruins or half rebuilt is finished |
| Effects | `EffectGalleryTest` | Pictures of the techniques, checked by eye |
| Finished JAR | `tools/test_release.sh` | `CombatTest`, and two players in one hosted world: fighting, seeing each other's owl and wall running, watching the attack, rebuilding together, and fighting Hollowmaw, where one falls and the other wins |

## How hard Hollowmaw is

Nobody has played the fight yet. `MoonTest:bout` lets a simple fighter with a Shade's techniques stand in front of it and attack without ever dodging, kept alive by the test. It won in 104 seconds and took 252 damage, about 12 times a player's health. So it cannot be won by standing still, but how hard it is for someone who dodges is not known.

## Performance

`tools/measure_performance.sh`, 1920x1080, no frame limit, looking up the main avenue from inside the gate with 20 of the 72 residents near, and inside the moon (`tools/measure_performance.sh moon`):

| Scene | Average | Slowest 1% of frames |
|---|---|---|
| No effects | 2,523 fps | 0.8 ms |
| One technique at a time | 2,214 fps | 1.2 ms |
| 10 large techniques at once | 1,310 fps | 2.0 ms |
| 40 large techniques at once | 560 fps | 3.4 ms |
| The attack scene, with the village falling | 846 fps | 8.6 ms |
| Hollowmaw, first phase | 1,669 fps | 2.2 ms |
| Hollowmaw, black sun and falling shards | 1,629 fps | 1.3 ms |
| Hollowmaw, its breath | 1,305 fps | 1.4 ms |

The owl was not measured. The world took about 0.9 to 1.8 ms of each 50 ms server tick, and 3.7 ms during the attack. While the village is raised behind the black screen, the server falls 2 to 5 seconds behind, which nobody sees. In a new world the village stood 13 to 22 seconds after a place for it was chosen, with several games running at once. The first village measurement ended without results and its log was lost; the numbers above are from the second. This is a fast PC, so read these as the relative cost of effects, not as what other computers will reach.

## Crash while loading

On the test PC the game sometimes crashes while loading, before any world opens (Windows errors 0xC0000005 and 0xC0000409). `tools/test_startup.sh` has now started it 104 times: 49 of 52 loaded with Hollow Moon, and 48 of 52 without it. It happens just as often without the mod, so it does not come from Hollow Moon. The cause is not known. Starting the game again works.

During the tests for 0.14.0, the game also froze twice at the same point of loading instead of crashing. That did not happen again in the full run or in the 40 newest starts, so it is not known whether it has the same cause.

## Not tested

See [Known limitations](../README.md#known-limitations).
