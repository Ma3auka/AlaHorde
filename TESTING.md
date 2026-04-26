# Testing — AlaHorde

This document tracks what is covered by automated tests in this mod and **why** each test exists. It is the answer to *"what bug class does this catch?"* — not a vanity counter of test cases.

For studio-level testing strategy and rationale, see `_docs/14_TESTING_STRATEGY.md` in the workspace.

---

## Quick reference

| Tier | Tool | Run with |
|---|---|---|
| 1 — Unit | JUnit 5 | `./gradlew test` |
| 2 — GameTest | NeoForge `@GameTest` | `./gradlew runGameTestServer` (Phase 2) |

**Footgun warning:** `runGameTestServer` crashes with "no tests provided" if no `@GameTest` methods exist. Until Phase 2 is started, do not run it.

---

## Tier 1 — Unit tests

**Location:** `src/test/java/com/ma3auka/alahorde/unit/`
**Status:** 🟢 39 tests passing (snapshot 2026-04-26)

### Test cases

| # | Test class | Cases | Bug class caught |
|---|---|---|---|
| 1 | `LevelMathTest` | 25 | Off-by-one on level threshold (24→Lv.1 vs 25→Lv.2), wrong cap behavior at maxLevel, divide-by-zero on pathological config (kpl=0), level-up event misfiring inside same tier or refiring at MAX |
| 2 | `LevelLabelTest` | 12 | Color-tier boundary regressions (Lv.5 white vs Lv.6 yellow), invisible black on stale/zero attachment, plain-text format drift |
| 3 | `HordeSnapshotDefaultsTest` | 2 | Silent drift between AlaHordeConfig defaults and Snapshot.defaults() — would change behavior between "before first server start" and "after" in a way that's invisible on a dev machine |

---

## Tier 2 — NeoForge GameTests

**Location:** `src/main/java/com/ma3auka/alahorde/gametest/` (to be created)
**Status:** 🟡 Phase 2 — not implemented yet

---

## Coverage map

| Production class / method | Tier 1 | Tier 2 | Why not / Notes |
|---|---|---|---|
| `LevelMath.levelForKills` / `isLevelUp` / `killsToNextLevel` | ✅ 25 | — | Pure math, fully covered |
| `LevelLabel.colorForLevel` / `format` | ✅ 12 | — | Pure logic, fully covered |
| `HordeConfigCache.Snapshot.defaults()` | ✅ 2 | — | Pinned against PRD §4 |
| `SpawnHandler.applyLevel` | — | ⏳ | Needs MC entity — Phase 2 GameTest |
| `KillTracker.onDeath` | — | ⏳ | Needs DamageSource + LivingEntity — Phase 2 GameTest |
| `XpHandler.onXpDrop` | — | ⏳ | Needs LivingExperienceDropEvent — Phase 2 GameTest |
| `HordeWorldData` codec round-trip | — | ⏳ | Could be unit-tested with raw NbtOps but defer until first persistence bug |
| `AlaHordeCommand` (info / reset) | — | ⏳ | CommandSourceStack mocking is a slog — defer to manual + GameTest |

---

## Adding a new test

1. **Critical rule:** if your helper lives in a class that imports MC types, JUnit will fail with `NoClassDefFoundError: net/minecraft/...` because JVM resolves all imports at class-load. Move the pure logic to its own file in `util/` with **zero MC imports** before testing.
2. Add the test under `src/test/java/com/ma3auka/alahorde/unit/<Name>Test.java`.
3. Open the test class with a `Why this matters:` javadoc block — what bug class does it catch? Without this block, the test is not accepted.
4. Use `@ParameterizedTest` + `@CsvSource` for math — one test covers many cases.
5. Run `./gradlew test` and confirm green.
6. Add a row to the table above with the exact bug class.

If the bug class can only be expressed as in-game behaviour, defer to Tier 2 (Phase 2 backlog).

---

*Last updated: 2026-04-26 — initial Tier 1 coverage for pure logic (LevelMath, LevelLabel, HordeConfigCache snapshot defaults).*
