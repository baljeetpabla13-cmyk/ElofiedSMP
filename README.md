# ElofiedSMP

A Paper plugin for an ELO-based survival multiplayer server. Built for Paper 1.21.11 with Java 21 and Gradle.

## Features

### ELO system
- Player kills: killer receives **+15 ELO** for the first three consecutive kills of the same player.
- Further consecutive kills of that same player award **0 ELO** until the killer gets a kill on someone else.
- PvP deaths: victim loses **10 ELO**.
- Environmental and mob deaths only penalise the victim.
- ELO can never drop below zero.
- Player balances and purchased upgrade levels persist in SQLite.
- Anti-farm streaks are held in memory and reset when the server restarts.
- `/elo` shows your balance.
- `/elo top` displays the configured leaderboard.

### Death penalties

Default penalties (all configurable in `config.yml`):

| Death | ELO lost |
| --- | ---: |
| PvP | 10 |
| Zombie / skeleton / ordinary mob hit | 12 |
| Creeper | 13 |
| Fall damage | 15 |
| Fire | 15 |
| Drowning | 15 |
| Lava | 18 |
| Void | 15 |
| `/kill` | 10 |
| Other environmental deaths | 15 |

### Upgrade shop

Use `/eloshop` (aliases: `/elos`, `/upgrades`) to open the GUI.

| Upgrade | Effect | Limit |
| --- | --- | --- |
| Extra Hearts | +2 max health (+1 heart) per level; all bonus hearts reset on death | Unlimited levels |
| Potion Duration | +20% duration per level for supported beneficial effects | 5 levels; effects capped at 8 minutes |
| Extra Storage | +9 private vault slots per level | 6 rows / 54 slots |

Prices increase by the configured multiplier (default 1.5) for each new level. The shop displays the exact next-level price before purchase.

Use `/elovault` (alias: `/vault`) to open your personal storage after buying at least one Storage level. Vault contents are saved to a separate YAML file per player in `plugins/ElofiedSMP/vaults/`.

### Admin commands

Requires the `elofied.admin` permission (operators by default).

- `/eloadmin give <player> <amount>`
- `/eloadmin take <player> <amount>`
- `/eloadmin set <player> <amount>`
- `/eloadmin upgrade <player> <hearts|potions|storage> <level>` (hearts unlimited; potions max 5; storage max 6)
- `/eloadmin reload`

## Configuration

After the first server start, edit `plugins/ElofiedSMP/config.yml`. The file controls kill rewards, PvP penalties, individual death penalties, leaderboard size, shop prices, price scaling, and potion-duration scaling.

Restart the server or run `/eloadmin reload` after changing the config.

## Data

- `plugins/ElofiedSMP/elo.db`: player ELO and upgrade levels.
- `plugins/ElofiedSMP/vaults/<uuid>.yml`: each player's extra storage.

Back up the entire `plugins/ElofiedSMP/` folder before changing servers or updating the plugin.

## Build

Requires JDK 21. The GitHub Actions workflow builds the plugin automatically on pushes and pull requests.

To build locally:

```bash
gradle build
```

The installable shaded JAR is `build/libs/ElofiedSMP-1.0.0.jar`. Put it in the server's `plugins` folder and restart Paper.
