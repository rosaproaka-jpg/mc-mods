title: Blood Feud: game tests that failed now and then build what the game builds, in its order
head: claude/bloodfeud-flaky-tests
base: main

Some Blood Feud game tests failed at random, with nothing wrong in the game. A test that fails at random hides the real failures and teaches everyone to ignore red. This pull request changes only the tests (and `DECISIONS.md`, D-55), on `main` as it is now.

## What was wrong, and what changed

Each cause was read off the test's own message or the works report, not guessed.

- **`worksitesAreBuiltAndMended`**: the test gave the pack its farm and pen as soon as the pack was made, while its camp was still going up. When the farm was finished first, the camp's path (packed mud for the ROTTEN family) was laid over it, and the test saw packed mud where grass should be. In play, worksites always come after the camp, and a worksite's spot refuses ground that's already built on. The test now waits for the camp, then gives the worksites three chunks out **from where the camp stands**.
- **`workersWorkTheLand`**, three causes:
  - A lumber camp needs 3 trees within 12 blocks (`Works.wood`), and the test grew them in the camp's own chunk, where they sometimes took the only room for it (`noRoom`). The trees now grow in the chunks round it, 11 blocks out from the middle: in reach, never in its room.
  - The test counted chunks from where the pack began, not from where its camp stands, so the lumber camp's chunk sometimes fell in the space a settlement keeps clear round it. The worksites are now counted from the camp, and the lumber camp is four chunks out.
  - Now and then a grunt or an animal trod farmland back to dirt (vanilla behaviour) and the crop on it fell. The test took that for a crop that wasn't planted again. A missing crop now fails only if the farmland under it wasn't trodden: the farm mends it later, as `WorkBlueprint.Step.matches` already accepts.
- **`packZombiesDontDrown`**: the grunt could be a baby zombie, which hops out of the pool before its eyes are ever under water. The test's zombies are now adults.
- Failures with long reports now give the test a short message and put the detail in the log. The game saves a test's failure message with its structure and loses one longer than 1024 characters (it showed up as an error while saving a chunk, with the reason gone).

## Measured

- On this branch (`main` plus these changes): **8 runs in a row, all 11 Fabric game tests passed in every run.**
- Before: `worksitesAreBuiltAndMended` failed about 1 run in 3 on `main`. With only the works fixes, 2 runs in 6 still failed (the trodden crop, the baby zombie).
- On our branch with crafts, trade and vendettas merged together: 2 runs in 8 passed whole before; 8 in 8 after. The caravan and warband tests' own flakiness is fixed in their pull requests (#120 and the vendettas one).

🤖 Generated with [Claude Code](https://claude.com/claude-code)

https://claude.ai/code/session_01LbtAqUtxkGfbTJUrYVFUnc
