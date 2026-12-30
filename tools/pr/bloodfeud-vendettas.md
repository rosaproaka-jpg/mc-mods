title: Blood Feud: vendettas, a pack's war on a player who wronged it
head: claude/bloodfeud-vendettas
base: main

Part 1 of the plan agreed in #112: **vendettas**, with the plain mob AI. The war room (in Java, as you asked) comes in its own pull request later. This one is built straight on `main` and does not need the crafts or trade pull requests (#119, #120); if they go in first, the only overlap is lines added at the same places in `DECISIONS.md` and `CHANGELOG.md`.

Until now a pack hurt a player only by chance: a patrol finding you on its ground at night. Now a pack the player wronged can *decide* to come after them, say so, and send its own grunts.

## What it does

- **Only for something the player did.** A pack weighs a vendetta each night from what it already feels and is: its grudge against the player (at least 0.6, which only the player's own acts raise), its aggression and ambition, less its caution times how much it fears the player (how many of its own it saw them kill). No grudge, no vendetta.
- **Warning.** It gathers for one to three nights (the bold sooner, the wary later). The player is told at once, or when they log in, with the cause (its dead, its wrecked camp or works, a theft) and a war horn; two red war banners go up just outside its camp; the chronicle and `/bloodfeud packs` show it.
- **The warband is the pack's own.** When it marches, 60% of its grunts (at least two) leave its numbers, and its allies (sworn packs, or packs of the same King, within 1500 blocks) send some of theirs by their trust. They stay out of the packs' numbers until it is over, so the packs are weaker at home meanwhile, and every grunt the player kills is lost for good.
- **In the world.** At night, near the pack's home, with the player out of creative and spectator, the warband comes out 22 to 30 blocks from them, from the direction of the pack's home, on patrol spots, with a free Brute at its head: up to 12 grunts at once, the allies' in their own colours. It is an **outing**, exactly like a patrol, so your sieges apply to it only with `sieges=true` and mob griefing on. With sieges off it never touches a block.
- **How it ends.** Kills the player: the pack gains fame. Broken (30% or less came back): the pack is repelled, and a wary or frightened pack keeps a truce with the player for 10 nights. Otherwise it withdrew (at day, if the player leaves, after five minutes). A warband that never finds its player goes home after three nights on the march. Then five nights' rest before another on the same player, and the banners come down.
- **`vendettas=true`** in `bloodfeud.properties` (on by default). `false`: no pack swears one, and any under way is called off with its grunts home. Numbers are `tuning.vendetta*`.
- Saved (optional key, old saves load as before). A warband in the world is not saved: after a restart it comes out again the next night with what it has left.

## Measured

- **Real server** (new bridge scenario `vendetta`, 6 built camps kept awake by watchers): no vendetta in 2 nights unwronged; once wronged, all 6 swore one with 1 to 2 nights' warning and raised 12 banners at 6 of 6 camps; the same after a real stop and start; with no player to find, all 6 gave up after 3 nights on the march and all 12 banners came down. The mod's part of the tick: **0.95 ms p95**.
- **Game test** `aWarbandHuntsAndComesHome`: 6 grunts come out as an outing of the pack, no farther from the player than a warband can (about 53 blocks on the diagonal: its spot 30 out, found within 6, each grunt within 8 of it); 2 killed count as the vendetta's loss and are not taken from the pack again; when the player leaves, 4 go home and not a block round the player changed (sieges off).
- **Tests:** Fabric 259 and NeoForge 158 unit tests pass (new `VendettaTest`, 8 tests: no vendetta without an act, a night's warning, the warband counted once, same seed same vendettas, off changes nothing, truce, giving up, fear). The 12 Fabric game tests pass; `worksitesAreBuiltAndMended`, `workersWorkTheLand` and `packZombiesDontDrown` sometimes fail on `main` too, without these changes: that is fixed in its own pull request (`claude/bloodfeud-flaky-tests`).

Design and criteria in `mods/bloodfeud/VENDETTAS.md` (section "As built (V1)"; AC-61 to AC-67); decisions D-53 (your answer on #112) and D-54.

🤖 Generated with [Claude Code](https://claude.com/claude-code)

https://claude.ai/code/session_01LbtAqUtxkGfbTJUrYVFUnc
