# Hollow Moon: Shinobi Legacy

A shinobi adventure mod for Minecraft: chakra combat with custom shader effects, animated hand signs, clans with bloodline powers, summoned beasts, three bosses, and a hidden village under a broken moon. It is inspired by ninja anime, but the world, characters, techniques and art are original.

![Tsukikage, the village under the moon shard](docs/images/village.png)

| Lantern Colossus | Moonfall |
|---|---|
| ![Lantern Colossus](docs/images/lantern-colossus.png) | ![Moonfall](docs/images/moonfall.png) |
| **Basalt Crown** | **Cinder Bloom** |
| ![Basalt Crown](docs/images/basalt-crown.png) | ![Cinder Bloom](docs/images/cinder-bloom.png) |
| **Hand signs** | **Phase Eyes** |
| ![Hand signs](docs/images/hand-signs.png) | ![Phase Eyes](docs/images/phase-eyes.png) |
| **The Gate Pangolin** | **A clash** |
| ![The Gate Pangolin](docs/images/gate-pangolin.png) | ![A clash](docs/images/clash.png) |
| **The Glass Stag** | **Regent Null** |
| ![The Glass Stag](docs/images/glass-stag.png) | ![Regent Null](docs/images/regent-null.png) |

> **Version 0.10.0.** Everything described here is in the game. It is not called 1.0 yet because some things have not been tried, such as a dedicated server. See [Known limitations](#known-limitations).

## Install

You need Minecraft: Java Edition **26.4.1**, **Fabric Loader** 0.20.1 or newer, and **Fabric API** 0.170.1+26.4.1 or newer. No other mods are needed.

**CurseForge app**

1. Create a custom profile with Minecraft 26.4.1 and Fabric.
2. In the profile, add **Fabric API** from the mod list.
3. Open the profile's folder and put `hollowmoon-fabric-26.4.1-0.10.0.jar` in `mods`.
4. Press Play.

**Fabric without CurseForge**

1. Install Fabric for 26.4.1 with the [Fabric installer](https://fabricmc.net/use/installer/).
2. Put the Fabric API JAR and the Hollow Moon JAR in `.minecraft/mods`.
3. Start the Fabric profile. (The Minecraft launcher supplies Java 25 itself.)

For multiplayer, the server and every player need both JARs.

## First steps

1. Create a **new** world with structures turned on. The village, Tsukikage, builds itself near spawn.
2. The chat tells you where it is, or run `/tsukikage where`. Enter through the south gate.
3. Press **J** to choose a clan. The choice is permanent, and you get 24 Moon Slivers and 4 Ink Bombs.
4. Take a mission from the scroll or from a resident.
5. Press **R** to cast. Defeating monsters and finishing missions earns renown, which raises your rank and unlocks techniques.

Existing worlds are never changed automatically. An operator can run `/tsukikage build` to place the village where they stand. It replaces everything within about 70 blocks, plus a road to the south, so back up the world first.

## Controls

| Key | Action |
|---|---|
| R | Cast the selected technique. In a clash, press it quickly to push |
| G | Next technique (sneak + G for the previous one) |
| X | Guard (hold) |
| Left Alt | Dash (hold back to dash backward) |
| V | Use your clan's bloodline power (Kagamori: open or close the eyes; sneak + V for Standstill) |
| J | Open the Shinobi Scroll: clan, techniques, missions and settings |
| Sneak | Recover chakra faster while standing on the ground |

Keys can be changed in Minecraft's Controls screen.

## Combat

- **Hand signs:** every technique starts with two to five signs. Your aim is read when the last one is made. Practice makes them up to 60% faster. Raising your guard breaks them off and returns half the chakra.
- **Clashes:** when your Crescent Gale, Thornbolt or Coilwave meets a rogue's lance or another player's technique head-on, the two lock together. Press R quickly to push. The loser takes the whole blast.
- **Combos:** four quick hits make a chain, and the fourth launches the target. Bare hands get stronger with rank.
- **Guard:** blocks attacks from the front and spends chakra. With no chakra left, your guard breaks.
- **Afterimage:** raise your guard just before a hit lands. You take no damage, regain chakra and appear behind the attacker.

### Techniques

| Technique | Element | Rank needed | Chakra | What it does |
|---|---|---|---|---|
| Crescent Gale | Gale | Initiate | 18 | Flying blade of wind |
| Thornbolt | Volt | Initiate | 26 | Lightning strike |
| Coilwave | Tide | Lantern | 32 | Wave that drags enemies |
| Cinder Bloom | Ember | Lantern | 42 | Exploding flower of fire |
| Basalt Crown | Stone | Blade | 60 | Ring of stone that shields you, then bursts |
| Ink Doubles | Hollow | Blade | 55 | Ink copies repeat your techniques at 40% power |
| Moonfall | Hollow | Blade | 85 | Pulls down a piece of the moon |
| Beast Call | Hollow | Blade | 90 | Summons the beast you have a contract with for 45 seconds |
| Lantern Colossus | Hollow | Shade | 150 | Summons a giant that slams the ground |

Techniques get stronger with your rank and with practice.

### Tools

| Item | How to get it | Use |
|---|---|---|
| Moon Sliver | Iron ingot + amethyst shard (makes 8) | Throwing blade; damage grows with rank |
| Ink Bomb | Paper + ink sac + gunpowder (makes 3) | Blinds and slows enemies, hides you if you are close. Bosses see through it |
| Moonsteel Ingot | Dropped by bosses | Crafting |
| Crescent Blade | 2 moonsteel ingots + stick | Sword; the fourth hit of a combo also releases a Crescent Gale |

### Beasts

Sign a contract scroll by using it, at Blade rank or above. You can hold one contract at a time, and signing another replaces it.

| Beast | Scroll recipe | What it does |
|---|---|---|
| The Gate Pangolin | Paper + moonsteel ingot + ink sac + iron block | Tough. Fights up close and rolls through crowds |
| The Lantern Moth | Paper + moonsteel ingot + ink sac + glowstone | Flies. Drops burning dust and heals you |

## Clans and ranks

Each clan has a bloodline power. The first four also deal 20% more damage with one element.

| Clan | Element | Bloodline power |
|---|---|---|
| Asagiri | Tide | Reveals nearby enemies and speeds you up |
| Kurogane | Stone | Hardens your skin against damage |
| Hoshikawa | Volt | Launches you toward where you aim |
| Yorukaze | Hollow | Turns you invisible and stronger, best in the dark |
| Kagamori | None | Phase Eyes, which stay open while your chakra lasts and grow as you fight |

**Phase Eyes** grow when you cast, defeat monsters or guard perfectly with them open. Each phase keeps the powers before it.

| Phase | Growth | Power |
|---|---|---|
| Crescent | 0 | See where moving enemies will be, and get more time for a perfect guard |
| Half | 15 | One hit every 6 seconds passes through you |
| Full | 50 | Standstill: enemies in front of you are held for 2.5 seconds |
| Eclipse | 120 | Hand signs take half the time and techniques hit 25% harder |

Ranks: Initiate (0 renown), Lantern (120), Blade (450), Shade (1,200), Eclipse (3,000).

## The world

- **Tsukikage:** a village about 140 blocks wide around a crater lake, with 18 residents. Some offer missions, healing or food.
- **Ashen Hand rogues** can ambush you at night from Lantern rank.
- **The Glass Stag** can appear at night from Blade rank, outside the village.
- **The Drowned Bell** takes the Stag's place on rainy nights.
- **Regent Null**, the final boss, is called by reading the struck name with Old Nettle once you reach Shade.

## Settings

Press **J** and open **Settings** for screen shake, effect distance, effects at once, flashes and speed lines, the chakra panel, and three presets. Technique volume follows Minecraft's Players slider. [docs/CONFIGURATION.md](docs/CONFIGURATION.md) has the details and commands.

> **Flashing images:** heavy hits flash the screen black and white for a moment. Turn off **Flashes and speed lines** in Settings if that could affect you. Techniques themselves are still bright.

## Known limitations

**Not tested yet**

- A dedicated server. Two players in one hosted world were tested; on a dedicated server, only loading the mod was.
- The CurseForge app itself. The released JAR was tested in a normal Fabric setup with only Fabric API.
- How the sounds come across. They all load and play, but nobody has judged them by ear.
- How the new clashes, eyes and beasts feel and balance for real players.
- Boss difficulty for real players, and long survival playthroughs.
- Computers slower than the test PC, other shader or rendering mods, macOS and Linux.

**Known issues**

- Where the village cuts into a tall hill, it leaves a sheer, artificial-looking cliff.
- Regent Null can block your view when he stands right next to you.
- Many large techniques in the same spot wash out to white. Lower **Effects at once** if it bothers you.

## More

| Document | Contents |
|---|---|
| [CHANGELOG.md](CHANGELOG.md) | What changed in each version |
| [docs/CONFIGURATION.md](docs/CONFIGURATION.md) | Settings and commands |
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | Building, testing and adding content |
| [docs/STATUS.md](docs/STATUS.md) | What was tested, how, and the results |
| [docs/DESIGN.md](docs/DESIGN.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | World, art direction and technical decisions |

## License

All rights reserved. This is a fan-made mod, not affiliated with Mojang or Microsoft.
