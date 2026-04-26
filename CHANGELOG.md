# Changelog

All notable changes to AlaHorde will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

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
