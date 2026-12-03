# Vendettas and the war room (proposal)

A proposal for the next two parts of Blood Feud, sent to the owner as pirut/mc-mods#112. **The owner's answer**
(DECISIONS.md, D-53): vendettas yes, with these criteria; the war room in Java, not Kawa (its doctrine may stay plain,
readable data); a vendetta's warband breaks blocks only with `sieges=true` and mob griefing on; vendettas first, with
the plain mob AI; each part in its own small pull request. Nothing here exists yet. It builds on what is in `main`: the strategic layer, territory, worksites, patrols and
sieges.

## The idea in one paragraph

Today a pack hurts a player by chance: a patrol finds you if you wander onto its ground at night. A **vendetta** is a
pack *deciding* to come after you, for what you did to it: it says so, gathers a warband from its own grunts and
Brutes, calls its allies, and marches on you. A **war room** then leads that warband in the fight: a leader that sees
what its band has seen, gives each mob a role, changes plan when the fight turns, and learns from one vendetta to the
next how *you* fight. Both are original to Blood Feud: they come from the pack's memory, character and politics, not
from a calendar of waves.

## Part 1: Vendettas

- **A decision, not a calendar.** A new action of the strategic layer, `VENDETTA(player)`, weighed like a raid: the
  pack's grudge against the player, its character (aggression, ambition, caution), its strength against the threat it
  sees in the player, and the player's fame. No vendetta without something the player did to the pack (killed its
  Brutes, wrecked its camp or worksites, robbed it): nothing comes from nothing (INV-1). This also makes the player a
  faction in the pack's decisions, which the strategic layer only half does today (D-12).
- **Warning and time to answer.** The pack declares it and gathers for one to three nights: war banners at its camp, a
  message ("the Mossy Ravine Pack is gathering against you"), the reason in its chronicle and the Ledger. In that time
  the player can strike first (the camp is less guarded), kill the leader before it sets out, or make peace.
- **Escalation by politics, not by the clock.** Its allies (packs sworn to it, a King's vassals) join in by how much
  they trust it. Angering a King is much worse than angering a lone pack. A pact with the player ends that pack's
  vendettas.
- **Real stakes.** The warband is the pack's own grunts and Brutes: every mob the player kills is a loss to the pack.
  Lost, the pack fears the player and may offer peace or tribute, or its surviving Brutes come back stronger (by its
  character). Won, it gains fame, and the Brute that kills the player takes their gear (as today).
- **Builds on sieges.** A warband that can't reach the player breaks in with the existing siege mechanic, under the
  same rules: only with `sieges=true` and mob griefing on, never containers, harder blocks for bigger settlements.
  With sieges off, a vendetta never touches a block.
- **Off switch.** `vendettas=false` plays as today.

Proposed acceptance criteria: no vendetta without a player's act; at least one night of warning; the warband comes out
of the pack's numbers and its gains and losses balance; every vendetta is explained in the chronicle; same seed, same
decisions; no block broken with sieges off; `vendettas=false` changes nothing.

## Part 2: The war room

Three levels of decision:

| Level | Who | How often | What |
| --- | --- | --- | --- |
| Strategic (exists) | The pack | Once a night | Declare a vendetta, call allies, when to march |
| Tactical: the war room (new) | The warband's leader, under a general when allies join | Every 1 to 2 seconds in a fight | Plan, roles, when to change plan or fall back |
| Execution (new, `game/`) | Each mob | Every tick | Carry out its order: take a position, hold the line, flank, fall back |

- **It sees what its band saw.** The player's last known position, health, weapon, whether they are in a tower or in
  the open, the light, its own losses. Scouts find the player; without line of sight the leader guesses.
- **Roles.** Front line with shields, archers on high ground, flankers, scouts, a reserve the leader commits.
- **Plans, and changing them.** Assault, siege and wait, night ambush, harass from range, fall back to regroup, chosen
  by the same weighed factors as the strategic layer, and weighed again when something changes (a Brute dies, the
  player drinks a potion, runs indoors, the sun comes up).
- **Morale and a chain of command.** Losses and the leader's fall lower morale; the next strongest Brute takes over
  but the band wavers; very low morale and it flees.
- **It says what it does.** Orders as lines ("Grol sends the archers up the hill", "Fall back, he has fire!") and in
  the log with their reasons, like the strategic decisions.
- **It learns, between vendettas.** What worked and what failed against *this* player is kept in the pack's memory of
  them: a player who uses the bow a lot meets more shields and night attacks; one who hides in a tower meets a siege
  that waits; one who always kills the leader first meets a leader who stays back. Slowly, one thing at a time, each
  change explained.

### What is already measured (the C0 test)

On our branch we built a feasibility test for the war room before any feature: a general and band leaders following
a test doctrine (`TACTICS.md`), a Java reference and a symbolic version in Kawa (Scheme on the JVM, MIT licence, so
fine with GPL/LGPL), checked to give exactly the same orders. Results (DECISIONS.md, D-29 to D-37):

- **C0.1:** the Kawa runtime and its compiled doctrine load from the final jar on real Fabric and NeoForge servers.
- **C0.2:** 50 leaders and 1000 mobs cost 0.41 to 0.58 ms of CPU a round (gate: 100 ms); 3 to 17 times the Java.
- **C0.3:** with 300 to 600 commanded mobs in a real server, the mod's part of the tick stays at a p95 of 3.6 to 3.9
  ms (gate: 5 ms); deciding runs off the server thread.

The code of that test (`feud/tactics`, `kawa.gradle`, the `.scm` doctrine) is not in `main`; it is in our branch's
history at commit `83ff378` of rosaproaka-jpg/mc-mods.

## Questions for the owner

1. **Vendettas at all?** Do they fit where you want Blood Feud to go, next to patrols and sieges?
2. **The war room's language.** Keep the doctrine in Java, or in a Lisp (Kawa) as we tested? Java is simpler to
   maintain; Kawa makes the doctrine data that is easy to change and to explain. Both passed the same tests.
3. **Sieges in vendettas.** Should a vendetta's warband break in only with `sieges=true` (our proposal), or never?
4. **Order of work.** Our plan: vendettas first with the plain mob AI in the fight; then the war room; then learning
   between vendettas; and only then watching raids between packs live (asked for by the player who uses our fork).

## Proposed order of work

1. **V1 Vendettas:** the decision, the warning and gathering, allies, the warband from the pack's own mobs, the
   outcome; tests in the engine and the lab, a game test and a bridge scenario.
2. **V2 The war room:** leader and general, roles, plans, morale, lines; the pure engine in `feud/tactics/` with tests,
   the execution in `game/`.
3. **V3 Learning between vendettas:** the tactical memory per player.
4. **V4 A test bot**, a scripted player that runs, hides and shoots, to measure and tune the fights.
