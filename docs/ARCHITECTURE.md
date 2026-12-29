# Architecture

## Platform decision
Checked 2026-12-28 for Minecraft 26.4.1, the newest stable release.

| Loader | State for 26.4.1 |
|---|---|
| Fabric | Loader 0.20.1 stable, Fabric API 0.170.1+26.4.1 release, Loom 1.20.2 |
| NeoForge | 26.4.1.x builds are beta; newest non-beta found is 26.3.0.119 |
| Forge | no 26.4.1 build seen in the 26.x listing sampled |

Fabric was chosen for stability on the exact version. GeckoLib 5.6 exists for 26.4.1
but is not used: rendering and animation are in-house, keeping one dependency.

## Required dependency
| Library | Minecraft | Version | File | Source |
|---|---|---|---|---|
| Fabric API | 26.4.1 | 0.170.1+26.4.1 | fabric-api-0.170.1+26.4.1.jar | Modrinth or CurseForge |

## Rules
- The server owns chakra, cooldowns, damage and progression. Clients send intent only.
- The server broadcasts effect events; clients build all visuals locally.
- A technique is one registered definition plus a server behaviour and a client effect.
- Movement is the exception: like all walking in Minecraft, wall running and leaping are moved by the
  player's own client. The server checks for a wall or branch, takes the chakra, and decides on fall damage.
- The attack scene is one timetable (`story/Script`) that both sides follow. The server sends the current tick once a
  second, the client works out everything in between. Watchers are spectators, and their old place and game mode are saved with them.
- `world/Plan` is the village as pure geometry: heights, streets, canals, homes, errands. Building, ruin, missions and residents all ask it, so they always agree.
- Villages from before 0.14 are smaller. `world/Town` holds the measurements of both, and `world/OldTsukikage` only exists to finish one that was left in ruins.
- Large work goes through `world/BuildQueue`, a few milliseconds per tick, with the chunks held loaded until it is done.
- An effect's name can carry a size (`maw_land@2`), so one effect serves the fight inside the moon and the giant of the attack.
- Rebuilding compares a sketch of the finished village with the world and places only what differs.
- The inside of the moon is its own dimension (`data/hollowmoon/dimension`). `moon/InnerMoon` owns the one fight a server can have:
  who is in, who fell, the pillars, and the way home, which is saved with each player so nobody can be stranded.
- `entity/WakingMaw` moves only by script. Each move is a list of timed beats that all stop when the move is broken off.
  Reach, speed and timing are constants in that class, and the client draws its marks from the same constants.
- Effects are distance-culled and capped by a quality setting.

## Packages
Main: `chakra`, `jutsu`, `combat`, `clan`, `progression`, `mission`, `entity`,
`world`, `item`, `network`, `movement`, `seal` (the owl), `squad` (teammates and exam), `story` (the attack), `moon` (the arena and the fight's rules), `tutorial` (lessons), `command`, `mixin`.
Client: `fx` (effects and their sounds), `state` (signs, eyes and clashes seen so far), `render`,
`story` (camera), `ui`, `input`, `config`.
