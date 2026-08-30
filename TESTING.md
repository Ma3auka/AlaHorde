# Testing — Ala Horde

This document tracks what is covered by automated tests in this mod and **why** each test exists. It is the answer to *"what bug class does this catch?"* — not a vanity counter of test cases.

For studio-level testing strategy and rationale, see `_docs/14_TESTING_STRATEGY.md` in the workspace.

---

## Quick reference

| Tier | Tool | Run with |
|---|---|---|
| 1 — Unit | JUnit 5 | `./gradlew :common:test` (also part of `./gradlew build`) |
| 2 — GameTest | Loader game tests, bodies shared | not implemented yet — see below |

---

## What multiloader changed

Since 1.1.0 the mod ships on two loaders from one code base, which moved where the risk is. The
gameplay decisions live in `common/`; what each loader adds is the *route* into them.

| Hook | NeoForge | Fabric |
|---|---|---|
| Mob spawns | `EntityJoinLevelEvent` | `ServerEntityEvents.ENTITY_LOAD` |
| Mob dies | `LivingDeathEvent` | `ServerLivingEntityEvents.AFTER_DEATH` |
| Experience dropped | `LivingExperienceDropEvent` | **mixin** on `LivingEntity.getExperienceReward` |
| Label visibility | `RenderNameTagEvent.CanRender` | **mixin** on `MobRenderer.shouldShowName` |
| Level stored on a mob | attachment type | Fabric data attachment |

That makes two distinct failure classes:

1. **The shared rule is wrong** — both jars are wrong the same way. Tier 1 catches this.
2. **A loader's route is wrong** — one jar behaves differently and nothing crashes. Unit tests
   cannot see this: a mixin that misses its target only reports at game load, and one that hits the
   wrong target reports nothing at all.

The label mixin deserves particular care because its failure is not cosmetic. If it stops working,
the level label draws through terrain and the mod hands the player a working X-ray — a gameplay
change nobody would read as "a broken injection".

---

## Tier 1 — Unit tests

**Location:** `common/src/test/java/com/ma3auka/alahorde/unit/`
**Status:** ✅ 39 cases passing (`./gradlew :common:test`)

| Class | Cases | What it pins down |
|---|---|---|
| `LevelMathTest` | 25 | The kill-count-to-level curve and the level-up boundary |
| `LevelLabelTest` | 12 | The colour tier each level maps to |
| `HordeSnapshotDefaultsTest` | 2 | The defaults both loaders run on before any config file is read, and that the exclusion set cannot be mutated by a caller |

### `LevelMathTest` — progression maths (`util.LevelMath`)

**Real bug this catches:** the level-up check compares two kill counts against a threshold, which
is exactly the shape that produces off-by-one errors — a species that levels one kill early, one
kill late, or twice at the cap. None of that crashes; it just makes the mod feel wrong in a way
that takes a hundred kills to notice.

### `LevelLabelTest` — colour tiers (`util.LevelLabel`)

**Real bug this catches:** a boundary error here shows the wrong colour at a tier edge, which is
the only visible signal a player has for how dangerous a mob is.

### `HordeSnapshotDefaultsTest` — the pre-config state (`core.HordeSettings`)

**Real bug this catches:** the mod runs on these defaults before any config file is read, on both
loaders. A wrong default is wrong on both at once, and only until the first world load — which
makes it nearly impossible to reproduce deliberately. The second case pins that the exclusion set
is immutable: it is handed to every handler, so a caller mutating it would silently change the
rules for everyone until the next reload.

---

## Tier 2 — GameTests

**Status:** 🟡 not implemented. `AlaAggro/` has this working on both loaders (11 scenarios, shared
bodies, `common/src/gametest/`) — that is the template to copy.

### Planned scenarios (priority order)

The first two exist because of what multiloader introduced, and must run on **both** loaders —
disagreement between them is the finding:

1. **`experienceScalesWithSpawnLevel`** — a mob stamped at a high level drops proportionally more experience. On Fabric this is a mixin rewriting a return value; if it stops matching, only that jar under-rewards, silently.
2. **`labelHiddenBehindWall`** — a levelled mob behind stone shows no label, and the same mob in the open does. This is the X-ray guard; it fails silently and in the player's favour, so nobody reports it.
3. **`spawnedMobIsStampedOnce`** — a mob keeps the level it spawned at across a chunk reload rather than being re-stamped or reset.
4. **`killAdvancesOnlyOnPlayerKills`** — a mob killed by fall damage or another mob does not advance the counter.
5. **`excludedMobIsUntouched`** — a species listed in `excludedMobs` gets no stamp, no scaling and no label.
6. **`bossesScaleWithoutBreakingPhases`** — a Wither takes the attribute scaling and still runs its phases.

---

## Coverage map (what is and isn't tested)

| Production class | Tier 1 | Tier 2 | Notes |
|---|---|---|---|
| `util.LevelMath` | ✅ | — | Pure maths, fully covered |
| `util.LevelLabel` | ✅ | — | Pure mapping, fully covered |
| `core.ConfigOption` / `core.HordeSettings` | ✅ | — | Defaults and immutability covered; the two backends are not |
| `core.HordeConfig` | ⚪ | 🟡 planned | Needs a fake backend to be worth testing |
| `core.LevelStamp` | ❌ | 🟡 planned | An interface; both implementations need a running game |
| `horde.HordeRules` | ❌ | 🟡 planned | Needs a live level, mobs and attributes |
| `util.LabelOcclusion` | ❌ | 🟡 planned | Raycast against real terrain |
| `data.HordeWorldData` | ❌ | 🟡 planned | Codec-backed save data; round-trip is the thing worth checking |
| `command.AlaHordeCommand` | ❌ | 🟡 planned | Brigadier tree — testable only in-game |
| `fabric.mixin.*` | ❌ | 🟡 **highest value** | Silent when broken; see above |
| `*.ConfigBackend` (both) | ❌ | ❌ | File I/O and loader machinery |

---

## Adding a new test

1. Find / extract the pure logic. If a method takes MC types, look for maths or branching that could move into a primitive-arg helper in `core/` or `util/`.
2. Add the test under `common/src/test/java/com/ma3auka/alahorde/unit/<Name>Test.java`.
3. Open the test class with a `Why this matters:` javadoc block — what bug class does it catch?
4. Run `./gradlew :common:test` and confirm green.
5. Add a row to the table above with the exact bug class.

Testable logic must live in a file with **no Minecraft imports** — a package-private method inside
an MC-importing class fails with `NoClassDefFoundError` while the test class loads. That is why
`core/` and `util/` hold the decisions and `horde/` holds the parts that touch the game.

---

*Last updated: 2026-08-30 — multiloader split; Tier 1 unchanged at 39 cases, Tier 2 still open with the two Fabric-route scenarios as the first thing to write.*
