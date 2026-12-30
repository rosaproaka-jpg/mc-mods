package io.github.pirut.bloodfeud.feud.territory;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AC-36 as a property (D-56): in any world, not just the one {@link TerritoryTest} plays, every night each cell has one
 * holder at most, each pack's ground is joined to its home, and the same history gives the same map.
 * <p>
 * A world here is a handful of packs at distinct homes, ground with hills and land nobody crosses, and a run of nights
 * in which packs weaken, grow and sleep. jqwik makes a few hundred of them and, if one breaks a rule, shrinks it to the
 * smallest that still does.
 */
class TerritoryProperties {
    static final String OW = "minecraft:overworld";

    /** One pack: home cell and starting power. */
    record Home(int cx, int cz, double power) {
    }

    /**
     * A world: its packs, the seed its ground is drawn from, how much of it is closed (0 to 30%), and the seed for
     * what happens each night, and how many nights.
     */
    record World(List<Home> homes, long groundSeed, int closedPercent, long nightSeed, int nights) {
        /** Costs cell by cell, from the seed: open ground (1), hills (2 to 40), or closed; never closed at a home. */
        Territory.Ground ground() {
            return (d, x, z) -> {
                for (Home h : homes) if (h.cx() == x && h.cz() == z) return new Territory.CellInfo(1, null);
                Random r = new Random(groundSeed * 31 + x * 1_000_003L + z);
                int roll = r.nextInt(100);
                if (roll < closedPercent) return new Territory.CellInfo(Territory.CellInfo.CLOSED, null);
                return new Territory.CellInfo(roll < 70 ? 1 : 2 + r.nextInt(39), null);
            };
        }
    }

    @Provide
    Arbitrary<World> worlds() {
        Arbitrary<Home> home = Combinators.combine(
                Arbitraries.integers().between(-24, 24),
                Arbitraries.integers().between(-24, 24),
                Arbitraries.doubles().between(1, 14).ofScale(1)).as(Home::new);
        Arbitrary<List<Home>> homes = home.list().ofMinSize(1).ofMaxSize(16)
                .uniqueElements(h -> Territory.key(h.cx(), h.cz()));
        return Combinators.combine(homes, Arbitraries.longs(), Arbitraries.integers().between(0, 30),
                Arbitraries.longs(), Arbitraries.integers().between(1, 60)).as(World::new);
    }

    @Property(tries = 200, seed = "56")
    void oneHolderJoinedAndRepeatable(@ForAll("worlds") World w) {
        Map<Long, UUID> first = play(w), second = play(w);
        assertEquals(first, second, "the same history gave two maps");
    }

    /** Plays the world's nights, checking the rules after each; returns the map at the end. */
    private static Map<Long, UUID> play(World w) {
        Territory t = new Territory();
        Territory.Ground g = w.ground();
        List<Territory.Claimant> all = new ArrayList<>();
        for (int i = 0; i < w.homes().size(); i++) {
            Home h = w.homes().get(i);
            all.add(new Territory.Claimant(new UUID(0, i + 1), OW, h.cx(), h.cz(), h.power(), null, true,
                    new java.util.HashSet<>()));
        }
        Random r = new Random(w.nightSeed());
        for (int n = 0; n < w.nights(); n++) {
            List<Territory.Claimant> tonight = new ArrayList<>();
            for (Territory.Claimant c : all) {
                double p = Math.max(1, c.power() + (r.nextInt(5) - 2));
                tonight.add(new Territory.Claimant(c.id(), OW, c.homeCx(), c.homeCz(), p, null, r.nextInt(5) > 0, c.cells()));
            }
            all = tonight;
            t.night(g, all);
            Map<Long, UUID> held = new HashMap<>();
            for (Territory.Claimant c : all) {
                for (long k : c.cells()) {
                    UUID before = held.put(k, c.id());
                    assertTrue(before == null, "cell " + Territory.cx(k) + "," + Territory.cz(k) + " held by two packs on night " + n);
                    assertTrue(g.cell(OW, Territory.cx(k), Territory.cz(k)).open(), "a closed cell held on night " + n);
                }
                assertTrue(c.cells().isEmpty() || TerritoryTest.joined(c), "a pack's ground cut off from home on night " + n);
            }
        }
        Map<Long, UUID> map = new HashMap<>();
        for (Territory.Claimant c : all) for (long k : c.cells()) map.put(k, c.id());
        return map;
    }
}
