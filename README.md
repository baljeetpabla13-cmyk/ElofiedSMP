# ElofiedSMP

A Paper 1.21.11 plugin built with Java 25 and Gradle.

## Current features

- Persistent player ELO stored in SQLite.
- Player kill reward: default **+15 ELO** to the killer.
- PvP death penalty: default **-10 ELO** to the victim.
- Configurable penalties for environmental and mob deaths.
- ELO is clamped at zero and cannot become negative.
- `/elo` shows your balance.
- `/elo top` shows the leaderboard.
- `/eloadmin <give|take|set> <player> <amount>` manages a player's ELO (operator permission).

Only the killer receives ELO for a PvP kill. The victim loses ELO. Natural deaths only remove ELO from the victim.

## Build

Requires JDK 25 and Gradle.

```bash
gradle shadowJar
```

The distributable plugin JAR is generated in `build/libs/`.

## Configuration

After the first server start, edit `plugins/ElofiedSMP/config.yml` to adjust the kill reward, PvP penalty, and individual death penalties. Restart the server after editing.

Player balances are stored in `plugins/ElofiedSMP/elo.db`.
