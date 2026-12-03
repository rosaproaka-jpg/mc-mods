title: Blood Feud: trade by caravan, at a price set by need
head: claude/bloodfeud-trade
base: main

**Builds on the crafts pull request; please merge that one first.** Until it is merged, this one's diff also shows the crafts commit; the trade itself is the last commit, `feat(bloodfeud): trade by caravan at a price set by need`.

Packs already traded (D-8): once a night, a lot of one resource for a lot of another, instant and out of sight. With eight resources spread over the land, trade is now real: goods travel, prices come from need, and you can get in the way. This also closes the oldest open item of the strategic layer: intercepting caravans (A15).

## What it does

- **Prices:** the strategic layer still decides who trades what with whom; the engine settles the rate between the least the seller would take and the most the buyer would pay (their geometric mean, leaning to the greedier side). No money: barter at a rate.
- **Caravans:** the buyer's payment walks the cheapest route over the land (A* over territory's crossing cost: it goes round rivers and mountains) to the seller's camp, the goods walk back. While on the road, the load is out of both packs' stores. A pack has one caravan out at a time.
- **In sight it is real:** one or two mules with the load in their chests, led by two to four of the buyer's grunts. Out of sight it walks on in the engine, at a steady pace.
- **Getting in the way:** taking from a mule's chest while its escort lives is robbery (the buyer remembers you); killing the escort breaks the caravan and leaves the mules, tamed and ownerless, with their load.
- Caravans are saved. The Ledger's map shows them on the road, and a pack's mind says what it is buying, at what rate, and how far along it is.
- With territory off, trades are instant as before.

## Measured

- **Real server** (bridge scenario `trade`, 5 camps, half rich in wood and half in ore, 4 nights): caravans seen on the road with mules and escort, one home with its goods, the rest on their way and the same after a real restart; prices of 1.55, 0.84 and 0.44; the mod's part of the tick at **0.88 ms p95**.
- **Lab** (`WorksCalibrationTest`): 41 packs, 8.1 grunts, level 1.40, 88 trades.
- **Tests:** Fabric 260 and NeoForge 158 unit tests pass (new `CaravanTest`: prices, conservation, robbery, routes; save round trip); all 13 Fabric game tests pass, among them the new `caravansWalkAndCanBeRobbed`.

Design and criteria in `mods/bloodfeud/TRADE.md` (AC-56 to AC-60); decisions D-51 and D-52. Routes that become roads and tolls are the next part (R2), in their own pull request.

🤖 Generated with [Claude Code](https://claude.com/claude-code)

https://claude.ai/code/session_01LbtAqUtxkGfbTJUrYVFUnc
