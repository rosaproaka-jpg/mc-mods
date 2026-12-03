title: Blood Feud: crafts (granary, tannery and loom, forge, watchtowers), leather and wool
head: claude/bloodfeud-crafts
base: main

The third part on top of territory and worksites (#48): what a pack makes once it has the land and the stores for it. Packs raise **craft halls** near their settlement, with real blocks, and their grunts come out in the pack's kit.

## What it does

- **Leather and wool**, two new resources (appended, so saves keep their order): pens of cows give leather, pens of sheep wool; pigs and chickens give more food instead.
- **Four halls**, built as worksites of new kinds, so they reuse everything worksites already do (built by a crew in sight or quickly while unseen, saved, robbed, wrecked, mended, going with their chunk):
  - **Granary** (from a camp): the pack's store caps rise by half.
  - **Tannery and loom** (from an outpost): hides and wool become armour for grunts.
  - **Forge** (from an outpost): ore and wood become weapons, and plate over the tannery's armour; the pack's Brutes are a tier better armed.
  - **Watchtowers** (2 at an outpost, 4 from a stronghold): the pack is stronger defending at home.
- **Seen in the fight:** a pack's grunts spawn in its kit, by the share the halls have kitted: dyed leather in its colour, chainmail and iron, iron swords and axes. Kit is not loot.
- **Keepers in sight:** a smith at the anvil (sparks, the anvil's ring), a tanner at the racks, a granary hand, a lookout on each tower.
- **Clear of the settlement:** no worksite or hall stands within 32 blocks of a settlement's middle (a town reaches 29), so a settlement growing never builds over one; halls go three chunks out. A test caught a camp burying a farm next to it.
- The Ledger's map marks the halls; a pack's mind says what kit it has and what it builds next.

With territory off (and so no worksites), nothing changes: no leather or wool, no halls, strength as before (`LegacyEquivalenceTest` passes).

## Measured

- **Lab** (4 worlds × 48 packs × 100 nights, `WorksCalibrationTest`): 42 packs, 7.8 grunts, settlement level 1.40, against 35, 5.8 and 1.58 without worksites; 1.8 halls standing and 2 grunts armed a pack.
- **Real server** (bridge scenario `sites --tier outpost`, 10 outposts, 5 nights): 29 halls standing (10 granaries, 6 tanneries, 5 forges, 8 towers), all the same after a real restart; packs with 10 to 14 of 12 to 15 grunts in armour; the mod's part of the tick at **1.24 ms p95**.
- **Tests:** Fabric 255 and NeoForge 154 unit tests pass (new `CraftsTest`, save round trip in `SaveCompatTest`); all 12 Fabric game tests pass, among them the new `hallsStandAndGruntsWearTheirKit`.

Design and acceptance criteria in `mods/bloodfeud/CRAFTS.md` (AC-49 to AC-55); decisions D-49 and D-50 in `DECISIONS.md`. The changelog entry is under **Unreleased**.

🤖 Generated with [Claude Code](https://claude.com/claude-code)

https://claude.ai/code/session_01LbtAqUtxkGfbTJUrYVFUnc
