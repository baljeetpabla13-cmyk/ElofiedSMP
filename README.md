# ElofiedSMP

A Paper plugin for an ELO-based survival multiplayer server. Built for Paper 1.21.11 with Java 25 and Gradle.

## Features

### ELO system
- Player kills: killer receives **+15 ELO**.
- PvP deaths: victim loses **10 ELO**.
- Environmental and mob deaths only penalise the victim.
- ELO can never drop below zero.
- Player balances and purchased upgrade levels persist in SQLite.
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

Only a player killer earns ELO. A mob or environmental death never awards ELO to anyone.

### Upgrade shop

Use `/eloshop` (aliases: `/elos`, `/upgrades`) to open the GUI.

Each upgrade has five levels:

| Upgrade | Effect per level | Starting price |
| --- | --- | ---: |
| Extra Hearts | +2 max health (+1 heart) | 250 ELO |
| Potion Duration | +20% duration for supported beneficial effects | 200 ELO |
| Extra Storage | +9 private vault slots | 150 ELO |

Prices increase by the configured multiplier (default 1.5) for each level. The shop displays the exact next-level price before purchase.

Use `/elovault` (alias: `/vault`) to open your personal storage after buying at least one Storage level. Vault contents are saved to a separate YAML file per player in `plugins/ElofiedSMP/vaults/`. The vault is a custom GUI because Minecraft's normal player inventory has a fixed number of slots.

Extra hearts are applied when purchasing, joining, and respawning. Potion upgrades extend supported positive effects when they are applied; they do not increase potion strength.

### Admin commands

Requires the `elofied.admin` permission (operators by default).

- `/eloadmin give <player> <amount>`
- `/eloadmin take <player> <amount>`
- `/eloadmin set <player> <amount>`
- `/eloadmin upgrade <player> <hearts|potions|storage> <0-5>`
- `/eloadmin reload`

## Configuration

After the first server start, edit `plugins/ElofiedSMP/config.yml`. The file controls kill rewards, PvP penalties, individual death penalties, leaderboard size, shop prices, price scaling, and potion-duration scaling.

Restart the server or run `/eloadmin reload` after changing the config.

## Data

- `plugins/ElofiedSMP/elo.db`: player ELO and upgrade levels.
- `plugins/ElofiedSMP/vaults/<uuid>.yml`: each player's extra storage.

Back up the entire `plugins/ElofiedSMP/` folder before changing servers or updating the plugin.

## Build

Requires JDK 25. The GitHub Actions workflow builds the plugin automatically on pushes and pull requests.

To build locally:

```bash
gradle build
```

The installable shaded JAR is `build/libs/ElofiedSMP-1.0.0.jar`. Put it in the server's `plugins` folder and restart Paper.
