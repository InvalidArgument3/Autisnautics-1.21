# Ship Cost

Server-only operator command that estimates which loaded Sable ships cost the most physics time.

- `/shipcost` watches every loaded ship for 2 seconds (up to 10 if there are many), then prints the first page.
- `/shipcost page <n>` prints another page of the last sample without sampling again.

Both need permission level 2 and work from the server console. Over RCON the list arrives too late to be
returned, so run `/shipcost` and then `/shipcost page 1`.

## What is measured and what is estimated

The first line is measured: the time all ships together take per tick, across all dimensions. It includes a
fixed part (about 0.8 ms in the test below) that is there even with one single-block ship.

The order and the percentages are estimates. The physics engine steps all ships of a world in one call, so
there is no time per ship to read. The engine's contact list is not used either: Sable empties it every tick
for its own collision effects, and reading it here would take contacts away from Sable. Instead the command
looks at each ship's blocks and counts those that sit against terrain or another ship, or in liquid. Ships
over 2048 blocks are subsampled and scaled up.

"At rest" means the ship's position and rotation did not change at all during the sample. "Jittering" means
they changed but the ship went nowhere. A jittering ship costs as much as a moving one.

The weights in `Ranking` were fitted to the total physics time of small test scenes on the full pack
(one laptop, 40-tick samples, after subtracting the fixed part), in microseconds per ship per tick:

| Scene | Measured | Weights give |
| --- | --- | --- |
| 441 blocks, falling, touching nothing | 35 | 43 |
| 49 blocks, sliding on stone | 225 | 161 |
| 441 blocks, sliding on stone | 450 | 408 |
| 1681 blocks, at rest on stone | under 100 | 0 |
| 49 blocks, at rest in water | 95 | 59 |
| 441 blocks, at rest in water | 565 | 529 |
| 441 blocks, moving in water | 900 | 937 |
| 9 platforms of 441 blocks stacked on each other, settling | 1220 | up to 1246 |

Ropes, joints and block entities on a ship are not part of the estimate.

## Safety

It only reads. It never loads chunks or ships, spends at most about 2 ms per tick on scanning (one very large
ship can go over that once), and drops ships that unload during the sample. Outside a sample there is no tick
listener, and the timer around Sable's ship tick is one boolean check per dimension.

The mod has no blocks, items or network messages, so clients without it can join. The jar belongs in
`.pakku/server-overrides/mods` so that only the server pack gets it.

## Build

Java 21, with the Sable jar the pack ships:

    ./gradlew -PsableJar=/path/to/sable-neoforge-1.21.1-2.0.7.jar build

Copy `build/libs/ship-cost-1.0.0.jar` to `.pakku/server-overrides/mods` at the repository root.
