# Ala Horde

A Minecraft mod where hostile mobs grow stronger as you kill them — a world-wide per-species kill counter raises health, damage, speed and experience for every new spawn.

- **Minecraft:** 26.2
- **Loaders:** NeoForge 26.2.0.67 and Fabric (Loader 0.19.3, Fabric API 0.153.0+26.2)
- **Java:** 25
- **Side:** both client and server (vanilla clients can join a server running Ala Horde)
- **License:** MIT
- **Languages:** English, Русский, Українська, Deutsch, Español, Français, Português (BR), 日本語, 简体中文, Polski

## How it works

Every hostile mob (`MobCategory.MONSTER` — zombie, skeleton, creeper, witch, enderman, blaze, ghast, wither, ender dragon, warden, …) has its own world-wide kill counter. Every 25 player kills of a species bumps that species to the next level — every NEW spawn of that species after that point comes in stronger.

| Stat | Per-level scaling | Attribute |
|---|---|---|
| Max health | +10% over base | `MAX_HEALTH` |
| Attack damage | +8% over base | `ATTACK_DAMAGE` |
| Movement speed | +5% over base | `MOVEMENT_SPEED` |
| XP drop | +10% over base | scaled where the game computes the reward |

Cap at level 20 by default. All thresholds and multipliers are configurable — see Configuration below.

Each spawned mob gets a styled `[Lv.N]` label above its head, color-tiered by level (gray Lv.1 → white 2-5 → yellow 6-10 → gold 11-15 → red 16-20). The label is **occluded by solid blocks** — no X-Ray cheating; the level only shows when the mob is in line of sight.

When a species levels up, all players within the configured radius get a chat broadcast and flame/smoke particles burst at the kill site.

Bosses (Wither, Ender Dragon, Warden) are included by default — only attribute base values are touched, so boss AI phases stay intact.

## Commands

| Command | Permission | What it does |
|---|---|---|
| `/alahorde info` | everyone | Shows the tracked species with current level, kill count and threshold to the next level |
| `/alahorde reset all` | op (level 2) | Resets every species' kill counter to zero |
| `/alahorde reset <mob_id>` | op (level 2) | Resets a single species (e.g. `/alahorde reset minecraft:zombie`) |

## Configuration

| Loader | File |
|---|---|
| NeoForge | `<world>/serverconfig/alahorde-server.toml` |
| Fabric | `config/alahorde.json` |

Both files carry the same sections and keys and are generated on first launch. On NeoForge the same options are also editable in-game under **Mods → Ala Horde → Settings**; Fabric has no loader-provided config screen, so use the file there.

| Option | Default | Description |
|---|---|---|
| `general.enabled` | `true` | Master switch — when off, the mod is fully inert (no scaling, no labels, no kill counting) |
| `general.killsPerLevel` | `25` | Kills required per level-up |
| `general.maxLevel` | `20` | Level cap; kills are still counted past it |
| `general.excludedMobs` | `[]` | Entity ids opted out of the system (e.g. `["minecraft:bat"]`) |
| `scaling.hpMultiplierPerLevel` | `0.10` | HP gain per level (0.10 = +10%) |
| `scaling.dmgMultiplierPerLevel` | `0.08` | Attack damage gain per level |
| `scaling.speedMultiplierPerLevel` | `0.05` | Movement speed gain per level |
| `scaling.xpMultiplierPerLevel` | `0.10` | XP drop gain per level |
| `visuals.showLevelLabel` | `true` | Show `[Lv.N]` above mobs |
| `visuals.showLevelUpMessage` | `true` | Broadcast a chat message on level-up |
| `visuals.levelUpMessageRadius` | `-1` | Notify radius (blocks); `-1` = entire server |

## Installation

1. Install [NeoForge 26.2.0.67](https://neoforged.net) or [Fabric Loader 0.19.3](https://fabricmc.net) for Minecraft 26.2. On Fabric, also install [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the jar matching your loader from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/alahorde) or [Modrinth](https://modrinth.com/mod/alahorde):
   - `alahorde-neoforge-26.2-<version>.jar`
   - `alahorde-fabric-26.2-<version>.jar`
3. Drop it into `.minecraft/mods/` (client) or `<server>/mods/` (server).
4. Launch.

The two jars are not interchangeable — the wrong one simply will not load.

## Compatibility

- **Multiplayer:** progress is stored in the world's `SavedData`, shared across all players on the server.
- **Other mods:** mob tags / categories from other mods are respected. Use `excludedMobs` to opt out specific species.
- **Modpacks:** zero hard dependencies. Drop in and go.

## Building from source

Requires JDK 25.

```bash
git clone https://github.com/Ma3auka/AlaHorde.git
cd AlaHorde
./gradlew build
```

Output:

```
fabric/build/libs/alahorde-fabric-26.2-<version>.jar
neoforge/build/libs/alahorde-neoforge-26.2-<version>.jar
```

To run either loader in a development client: `./gradlew :fabric:runClient` or `./gradlew :neoforge:runClient`.

### Project layout

| Module | Contents |
|---|---|
| `common/` | All gameplay. Compiled against plain Minecraft, so no loader API can reach it by accident. |
| `fabric/` | Entry point, config and level storage, and two mixins standing in for events Fabric has no API for. |
| `neoforge/` | Entry point, config and level storage, the config screen and the label-occlusion handler. |

## Issues / contributing

Bug reports and feature requests: [GitHub Issues](../../issues). Pull requests welcome — please target `main` and describe the change.

## License

[MIT](LICENSE) © Artem Pavelko (Ma3auka).
