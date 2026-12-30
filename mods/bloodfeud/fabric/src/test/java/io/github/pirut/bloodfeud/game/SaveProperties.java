package io.github.pirut.bloodfeud.game;

import io.github.pirut.bloodfeud.feud.Brute;
import io.github.pirut.bloodfeud.feud.Family;
import io.github.pirut.bloodfeud.feud.Feud;
import io.github.pirut.bloodfeud.feud.Pack;
import io.github.pirut.bloodfeud.feud.strategy.NoiseTerrain;
import io.github.pirut.bloodfeud.feud.strategy.UtilityStrategist;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * INV-8 as a property (D-56): whatever world the engine has made, loading what was saved and saving it again gives
 * the same save. {@link SaveCompatTest} checks chosen fields of hand-made worlds; this one plays random worlds for a
 * while (packs, ties, settlements, plans, territory: whatever the engine grows) and compares the whole save.
 */
class SaveProperties {
    static final String OW = "minecraft:overworld";
    static final Feud.Places PLACES = (r, d, x, z) -> "Place" + (x & 7);

    @Property(tries = 40, seed = "56")
    void loadingWhatWasSavedSavesTheSame(@ForAll @IntRange(min = 1, max = 16) int packs,
                                         @ForAll long seed,
                                         @ForAll @IntRange(min = 100, max = 2500) int radius,
                                         @ForAll boolean variedGround,
                                         @ForAll @IntRange(min = 0, max = 40) int nights) {
        FeudData d = FeudData.load(new CompoundTag(), null);
        Feud f = d.feud;
        f.strategist = new UtilityStrategist();
        f.maxPacks = Integer.MAX_VALUE;
        f.maxBrutes = Integer.MAX_VALUE;
        if (variedGround) f.terrain = new NoiseTerrain(seed, 400);
        Random r = new Random(seed);
        Family[] fam = Family.values();
        long now = 0;
        for (int i = 0; i < packs; i++) {
            double ang = r.nextDouble() * Math.PI * 2, dist = Math.sqrt(r.nextDouble()) * radius;
            int x = (int) (Math.cos(ang) * dist), z = (int) (Math.sin(ang) * dist);
            Family fa = fam[r.nextInt(fam.length)];
            Brute boss = f.rise(fa.defaultType, fa, OW, x, z, null, null, null, null, now);
            Pack p = f.form(boss, PLACES, now, 2 + r.nextInt(6));
            for (int k = r.nextInt(3); k > 0; k--) f.rise(fa.defaultType, fa, OW, x, z, null, null, null, p.id, now);
        }
        f.random().setSeed(seed);
        List<Feud.PlayerSpot> spots = new ArrayList<>(List.of(new Feud.PlayerSpot(new UUID(7, 0), OW, 0, 0)));
        for (int n = 0; n < nights; n++) {
            now += Feud.DAY;
            f.night(now, spots, PLACES);
            f.drainNews();
        }

        CompoundTag first = d.save(new CompoundTag(), null);
        FeudData back = FeudData.load(first.copy(), null);
        assertEquals(f.packs.size(), back.feud.packs.size(), "packs lost on load");
        assertEquals(f.brutes.size(), back.feud.brutes.size(), "brutes lost on load");
        CompoundTag second = back.save(new CompoundTag(), null);
        assertTrue(first.equals(second), () -> "the second save differs from the first: " + firstDifference(first, second, ""));
    }

    /** Where two saves first differ, as a path into the tag (a failing save is too big to print whole). */
    static String firstDifference(net.minecraft.nbt.Tag a, net.minecraft.nbt.Tag b, String path) {
        if (a == null || b == null) return path + ": " + a + " vs " + b;
        if (a instanceof CompoundTag ca && b instanceof CompoundTag cb) {
            java.util.Set<String> keys = new java.util.TreeSet<>(ca.getAllKeys());
            keys.addAll(cb.getAllKeys());
            for (String k : keys) {
                if (!java.util.Objects.equals(ca.get(k), cb.get(k))) return firstDifference(ca.get(k), cb.get(k), path + "/" + k);
            }
            return path + ": equal";
        }
        if (a instanceof net.minecraft.nbt.ListTag la && b instanceof net.minecraft.nbt.ListTag lb) {
            if (la.size() != lb.size()) return path + ": " + la.size() + " vs " + lb.size() + " entries";
            for (int i = 0; i < la.size(); i++) {
                if (!la.get(i).equals(lb.get(i))) return firstDifference(la.get(i), lb.get(i), path + "[" + i + "]");
            }
            return path + ": equal";
        }
        String sa = a.toString(), sb = b.toString();
        return path + ": " + (sa.length() > 200 ? sa.substring(0, 200) + "…" : sa) + " vs " + (sb.length() > 200 ? sb.substring(0, 200) + "…" : sb);
    }
}
