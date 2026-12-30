package io.github.pirut.bloodfeud.feud;

import io.github.pirut.bloodfeud.feud.strategy.Tie;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The engine's bounds as a property (D-56): whatever the world (how many packs, how spread, what ground, what dice),
 * after every night the numbers stay sane. {@code ResourceConservationTest}, {@code RelationBoundsTest} and
 * {@code OriginInvariantTest} check the same rules in one world each; here jqwik makes many and shrinks a failing one.
 */
class EngineProperties {
    @Property(tries = 60, seed = "56")
    void everyNightStaysInBounds(@ForAll @IntRange(min = 1, max = 24) int packs,
                                 @ForAll long setupSeed,
                                 @ForAll long feudSeed,
                                 @ForAll @IntRange(min = 100, max = 3000) int radius,
                                 @ForAll boolean variedGround,
                                 @ForAll @IntRange(min = 1, max = 30) int nights) {
        StrategyLab lab = StrategyLab.of(packs, setupSeed, feudSeed, true, radius, variedGround);
        Feud f = lab.feud();
        for (int n = 1; n <= nights; n++) {
            lab.night();
            for (Pack p : f.packs.values()) {
                String who = p.title() + " on night " + n;
                assertTrue(p.grunts >= 0 && p.grunts <= f.maxGrunts(), who + ": " + p.grunts + " grunts (cap " + f.maxGrunts() + ")");
                for (int r = 0; r < p.stores.length; r++) {
                    assertTrue(Double.isFinite(p.stores[r]) && p.stores[r] >= 0, who + ": store " + r + " = " + p.stores[r]);
                }
                assertTrue(Double.isFinite(p.fame), who + ": fame " + p.fame);
                Brute boss = f.brutes.get(p.boss);
                // its Boss is one of its own, alive, or dead but able to come back (the pack waits for it: Feud.succession)
                assertTrue(boss != null && p.id.equals(boss.pack) && (boss.alive || !boss.finalDeath),
                        who + ": no Boss of its own" + (boss == null ? "" : " (alive " + boss.alive + ", final death " + boss.finalDeath + ")"));
                ties(who, p.ties);
                ties(who + " (players)", p.playerTies);
            }
        }
    }

    private static void ties(String who, Map<UUID, Tie> ties) {
        for (Map.Entry<UUID, Tie> e : ties.entrySet()) {
            Tie t = e.getValue();
            assertTrue(t.grudge >= 0 && t.grudge <= Tie.MAX_GRUDGE, who + ": grudge " + t.grudge + " toward " + e.getKey());
            assertTrue(t.trust >= 0 && t.trust <= 1, who + ": trust " + t.trust + " toward " + e.getKey());
            assertTrue(t.fear >= 0 && t.fear <= 1, who + ": fear " + t.fear + " toward " + e.getKey());
        }
    }
}
