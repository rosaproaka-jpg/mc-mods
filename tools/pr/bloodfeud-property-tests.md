title: Blood Feud: property tests check the engine's rules in many generated worlds, not one
head: claude/bloodfeud-property-tests
base: main

The Blood Feud engine already has tests for its rules (one holder per cell, feelings in bounds, saves that load), but each checks its rule in one chosen world. This pull request adds **property tests**: [jqwik](https://jqwik.net/) generates hundreds of worlds, checks the same rules in each, and when one fails it shrinks it to the smallest world that still fails. Tests only; nothing in the game changes. Decision D-56 in `DECISIONS.md`.

## The properties

- **`TerritoryProperties`** (AC-36), 200 worlds: 1 to 16 packs at distinct homes, ground with hills and up to 30% that nobody crosses, 1 to 60 nights in which packs weaken, grow and sleep. After every night: one holder per cell at most, no closed cell held, every pack's ground joined to its home; and the same history gives the same map.
- **`EngineProperties`**, 60 worlds: 1 to 24 packs spread over 100 to 3000 blocks, flat or varied ground, random dice, 1 to 30 nights with the strategic layer on. After every night: grunts between 0 and the cap; stores finite and never negative; fame finite; every tie's feelings (with packs and with players) in bounds; and a Boss of the pack's own that is alive, or dead but still able to come back.
- **`SaveProperties`** (INV-8, Fabric only, like `SaveCompatTest`, as it needs the game's tags), 40 worlds: a world played at random, saved, loaded and saved again gives the same save. When it fails, it names the first path where the two saves differ.

## The dependency

- `net.jqwik:jqwik:1.9.2`, `testImplementation` in Blood Feud's Fabric and NeoForge projects only. It is never in the released jar, and it stays out of `build-logic`, so the change doesn't make every mod rebuild (#202).
- 1.9.2 is the last jqwik on JUnit Platform 1.11, which the repo's `junit-bom` 5.11.4 uses (1.10.x needs 1.14).
- License: EPL-2.0, for tests only.
- The seed is fixed (`seed = "56"`), so every run sees the same worlds and CI can't turn red because of a rare one. To explore further, change the seed. jqwik's record of failed cases goes to `build/jqwik-database`, never into the repository.

## Measured

- `./gradlew :bloodfeud:neoforge:test :bloodfeud:fabric:test`: Fabric 254 tests, NeoForge 152 tests, 0 failures. Time: territory 7 to 8 s, engine 0.3 s, save 0.4 s.
- The first version of the engine property asked for a living Boss, and failed. jqwik shrank the world to 2 packs and 5 nights. This wasn't a bug: a pack waits for a Boss who can still come back (`Feud.succession`), so the rule is now "alive, or dead without a final death".
- To see that the save property catches a real bug, I broke loading on purpose: fame read back at half its value. It failed, and jqwik shrank the world to 2 packs and 2 nights, with the path `/packs[0]/strategy/fame`. Then I put the code back.
- Limit: the save property catches a field that is saved and loaded wrongly. A field that is never saved is missing from both saves alike.

Next, in their own pull requests: caravan and price properties on the trade branch, and vendetta properties (no grunt made or lost; a vendetta only from a player's act) on the vendettas branch.

🤖 Generated with [Claude Code](https://claude.com/claude-code)

https://claude.ai/code/session_01LbtAqUtxkGfbTJUrYVFUnc
