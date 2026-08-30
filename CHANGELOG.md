# Changelog

All notable changes to Ala Horde will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.1.0] — 2026-08-30

### Added
- Fabric support. Ala Horde now ships as two jars built from one code base — `alahorde-fabric-26.2-1.1.0.jar` and `alahorde-neoforge-26.2-1.1.0.jar` — and behaves identically on both loaders.
- Fabric config file at `config/alahorde.json`, with the same sections and keys as the NeoForge `alahorde-server.toml`.

### Changed
- Minecraft 26.2 (was 26.1.2). NeoForge 26.2.0.67, Fabric Loader 0.19.3, Fabric API 0.153.0+26.2, Java 25.
- Display name is now written as **Ala Horde**, with a space, in the mod list on both loaders. The mod id is unchanged, so worlds and configs carry over.

### Internal
- All gameplay lives in a shared `common/` module compiled against plain Minecraft, with `fabric/` and `neoforge/` as thin adapters.
- The level a mob spawned at is stored through one small interface, implemented per loader: a NeoForge attachment type and a Fabric data attachment. Both persist across reloads, default to 0 for mobs that predate the mod, and sync to clients — the last of which is what lets the label know which mobs are ours.
- NeoForge keeps using its events. Fabric has no counterpart for experience drops or name-plate visibility, so those two hooks are mixins into the vanilla methods the NeoForge events fire around. The label-occlusion one is not cosmetic: without it the level label draws through walls and works as an X-ray.
- `SavedDataType` gained a data-fixer argument in 26.2 and no longer compiles without it; the world data now declares `DataFixTypes.LEVEL`.
- The settings snapshot hands out an immutable exclusion set, so a caller cannot silently change the rules for every other handler.

## [1.0.0] — 2026-04-26

### Added
- Per-species kill counter persisted in per-world `SavedData` — every kill of a hostile mob (zombie, skeleton, creeper, wither, …) is tracked across the whole world.
- Progressive scaling: every 25 kills of a species bumps that species' level. New spawns get +10% HP, +8% attack damage, +5% movement speed, +10% bonus XP per level. Cap at level 20. All multipliers and thresholds are configurable.
- RPG-style `[Lv.N]` label above each spawned mob with color tier (gray → white → yellow → gold → red).
- Bosses included — Wither, Ender Dragon and Warden scale by the same formula (PRD §2.5). Only attribute base values are touched, so boss AI phases stay intact.
- Level-up announcement: chat broadcast (configurable radius, server-wide by default) plus flame and smoke particles at the kill site.
- Master `enabled` toggle in the in-game Mods → Settings UI lets players disable AlaHorde without removing the jar (handy for A/B testing or temporary disable).
- `excludedMobs` config list to opt specific species out of the leveling system.
- `/alahorde info` command — shows tracked species with translated names and progress (op-free).
- `/alahorde reset all|<mob_id>` op-only command (permission level 2).
- Anti X-Ray: client-side `LevelLabelOcclusionHandler` raycasts from the camera to the mob and hides the level label when blocked by a solid block. Glass and leaves still let labels through.
- 10 locales: English, Русский, Українська, Deutsch, Español, Français, Português (BR), 日本語, 简体中文, Polski. All gameplay strings, command output and config-screen labels translated.
- JUnit 5 unit coverage: 39 tests across `LevelMath`, `LevelLabel`, and `HordeConfigCache.Snapshot.defaults()`.
