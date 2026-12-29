# Configuration

## In the game

Press **J** and open **Settings**. Changes apply at once and are saved.

| Preset | Effect distance | Effects at once | Screen shake |
|---|---|---|---|
| Performance | 64 blocks | 24 | 50% |
| Balanced (default) | 160 blocks | 96 | 100% |
| Cinematic | 256 blocks | 256 | 125% |

## The file

`config/hollowmoon-visuals.json` in the profile folder. Edit it while the game is closed. Values outside the range are corrected, and a file that cannot be read is replaced with the defaults.

| Setting | Default | Range | Effect |
|---|---|---|---|
| `effectDistance` | 160 | 32 to 256 | How far away techniques are drawn, in blocks. The pillars of light over rebuilding errands are always drawn up to 260 blocks away |
| `maxEffects` | 96 | 8 to 256 | Most effects drawn at once |
| `screenShake` | 1.0 | 0 to 2 | Shake strength; 0 turns it off |
| `screenEffects` | true | true or false | Speed lines, impact flashes and the open-eye tint |
| `showHud` | true | true or false | Shows the chakra panel |
| `showLessons` | true | true or false | Shows the current lesson under it |

These settings are for each player's own game. There are no server settings yet.

## Commands

| Command | Who | Effect |
|---|---|---|
| `/tsukikage where` | Everyone | Shows where the village is |
| `/tsukikage build` | Operators | Builds the village where you stand. It replaces about 200 blocks in every direction and cannot be undone. The new village becomes the world's village |
| `/tsukikage raid` | Operators | Starts a raid on the village. Needs a village, and a difficulty above Peaceful |
| `/tsukikage ruin` | Operators | Knocks the village down and starts the rebuilding. Needs a village from 0.14 or later. Containers with items in them are left alone |
| `/tsukikage rebuild` | Operators | Completes the current rebuilding chapter |
| `/tsukikage moon` | Operators | Takes you into the fight with Hollowmaw, whatever your rank, even without a village |
| `/tsukikage attack` | Operators | Plays the attack for everyone. Needs a village from 0.14 or later. Nothing is broken, unless this world has not seen it yet |
| `/shinobi ...` | Operators | Techniques, rank, renown, mastery, clan, chakra, beast, owl, squad and lessons. The [README](../README.md#commands) lists them all |
| `/hmfx <name>` | Everyone, only on their own screen | Plays an effect without casting it |
