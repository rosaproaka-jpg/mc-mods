package io.github.pirut.bloodfeud.feud.strategy;

import io.github.pirut.bloodfeud.feud.Family;
import io.github.pirut.bloodfeud.feud.Feud;
import io.github.pirut.bloodfeud.feud.Pack;
import io.github.pirut.bloodfeud.feud.Vendetta;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vendettas (VENDETTAS.md, AC-61 to AC-66): sworn only for what a player did, warned, counted, deterministic. */
class VendettaTest {
    /** A lone pack by the player, wronged as much as it can be and bold, so it swears one at once. */
    static Feud wronged(long seed, Pack[] out) {
        Feud f = StrategyTesting.strategic(seed);
        Pack p = StrategyTesting.pack(f, Family.ROTTEN, 100, 100, 1, 10);
        Profile pr = f.profile(p);
        pr.aggression = 0.8;
        pr.caution = 0.2;
        f.playerTie(p, StrategyTesting.PLAYER).grudge = Tie.MAX_GRUDGE;
        out[0] = p;
        return f;
    }

    static void night(Feud f, int n) {
        f.night(n * Feud.DAY, StrategyTesting.at(100, 100), StrategyTesting.PLACES);
    }

    static Vendetta only(Feud f) {
        return f.vendettas.isEmpty() ? null : f.vendettas.values().iterator().next();
    }

    @Test
    void noVendettaWithoutAPlayerAct() { // AC-61
        Feud f = StrategyTesting.strategic(3);
        StrategyTesting.pack(f, Family.ROTTEN, 100, 100, 1, 10);
        for (int n = 1; n <= 20; n++) night(f, n);
        assertTrue(f.vendettas.isEmpty(), "a pack nobody wronged swore " + f.vendettas.size());
    }

    @Test
    void itIsWarnedAtLeastANightAhead() { // AC-62
        Pack[] p = new Pack[1];
        Feud f = wronged(5, p);
        night(f, 1);
        Vendetta v = only(f);
        assertNotNull(v, "a wronged, bold pack by the player swears a vendetta");
        assertEquals(Vendetta.State.GATHERING, v.state);
        assertTrue(v.marchNight >= v.declaredNight + 1, "march " + v.marchNight + " declared " + v.declaredNight);
        assertEquals("deeds", v.cause);
        assertEquals(0, v.grunts(), "nothing leaves the pack while it gathers");
        for (int n = 2; n <= 5 && v.state == Vendetta.State.GATHERING; n++) night(f, n);
        assertEquals(Vendetta.State.MARCHING, v.state);
        assertTrue(v.grunts() >= 2, "it marches with at least two grunts: " + v.grunts());
    }

    @Test
    void theWarbandIsCountedOnceAndComesHome() { // AC-63
        Pack[] a = new Pack[1], b = new Pack[1];
        Feud f = wronged(7, a);
        Feud control = wronged(7, b);
        control.vendettasOn = false;
        int n = 1;
        night(f, n);
        night(control, n);
        Vendetta v = only(f);
        assertNotNull(v);
        while (v.state == Vendetta.State.GATHERING) {
            n++;
            night(f, n);
            night(control, n);
        }
        int own = v.committed.get(a[0].id);
        assertEquals(b[0].grunts - own, a[0].grunts, "its grunts left the pack for the warband, once");
        int before = a[0].grunts;
        f.warbandLeft(v, a[0].id, false);
        f.warbandLeft(v, a[0].id, false);
        assertEquals(2, v.fallen);
        assertEquals(own, v.sent());
        f.vendettaOver(v, false, n * Feud.DAY + 100);
        assertEquals(Math.min(f.maxGrunts(), before + own - 2), a[0].grunts, "the living came home, the fallen did not");
        assertTrue(v.committed.isEmpty());
        assertEquals(Vendetta.State.DONE, v.state);
        assertNull(f.vendettaOf(a[0]), "a finished vendetta is no longer the pack's");
    }

    @Test
    void sameSeedSameVendettas() { // AC-64
        assertEquals(trace(11), trace(11));
    }

    static List<String> trace(long seed) {
        Pack[] p = new Pack[1];
        Feud f = wronged(seed, p);
        Pack ally = StrategyTesting.pack(f, Family.ROTTEN, 300, 100, 0, 8);
        List<String> out = new ArrayList<>();
        for (int n = 1; n <= 8; n++) {
            night(f, n);
            for (Vendetta v : f.vendettas.values()) out.add(n + ":" + v.id + v.state + v.marchNight + v.committed + v.cause);
            out.add(n + ":" + p[0].grunts + "/" + ally.grunts);
        }
        return out;
    }

    @Test
    void offChangesNothing() { // AC-65 (INV-3): off, no pack swears one, and one under way is called off
        Pack[] p = new Pack[1];
        Feud f = wronged(5, p);
        f.vendettasOn = false;
        for (int n = 1; n <= 6; n++) night(f, n);
        assertTrue(f.vendettas.isEmpty());

        Pack[] q = new Pack[1];
        Feud g = wronged(5, q);
        int n = 1;
        night(g, n);
        Vendetta v = only(g);
        while (v.state == Vendetta.State.GATHERING) night(g, ++n);
        int out = v.grunts();
        int home = q[0].grunts;
        g.vendettasOn = false;
        night(g, ++n);
        assertEquals(Vendetta.State.DONE, v.state);
        assertTrue(q[0].grunts >= Math.min(g.maxGrunts(), home + out) - 1, "its grunts came home: " + q[0].grunts);
    }

    @Test
    void aBrokenWaryPackSuesForATruceAndRests() { // AC-66
        Pack[] p = new Pack[1];
        Feud f = wronged(9, p);
        int n = 1;
        night(f, n);
        Vendetta v = only(f);
        while (v.state == Vendetta.State.GATHERING) night(f, ++n);
        f.profile(p[0]).caution = 0.9;
        while (v.grunts() > 0) f.warbandLeft(v, p[0].id, false);
        f.vendettaOver(v, false, n * Feud.DAY + 100);
        assertEquals(Vendetta.Outcome.BROKEN, v.outcome);
        Tie t = f.playerTie(p[0], StrategyTesting.PLAYER);
        assertTrue(t.pactUntil > n, "a wary pack that was broken keeps a truce");
        f.vendettaCleared(v);
        f.profile(p[0]).caution = 0.2;
        t.grudge = Tie.MAX_GRUDGE;
        for (int k = 1; k <= 4; k++) night(f, n + k);
        assertTrue(f.vendettas.isEmpty(), "no new vendetta while the truce and its rest last");
    }

    @Test
    void aWarbandThatNeverFindsItsPlayerGivesUp() {
        Pack[] p = new Pack[1];
        Feud f = wronged(13, p);
        int n = 1;
        night(f, n);
        Vendetta v = only(f);
        while (v.state == Vendetta.State.GATHERING) night(f, ++n);
        for (int k = 0; k <= f.tuning.vendettaWait + 1 && v.state != Vendetta.State.DONE; k++) night(f, ++n);
        assertEquals(Vendetta.State.DONE, v.state);
        assertEquals(Vendetta.Outcome.GAVE_UP, v.outcome);
        assertEquals(0, v.grunts());
    }

    @Test
    void aPlayerItFearsIsLeftAlone() {
        Pack[] p = new Pack[1];
        Feud f = wronged(5, p);
        Profile pr = f.profile(p[0]);
        pr.aggression = 0.1;
        pr.caution = 0.9;
        pr.ambition = 0;
        f.playerTie(p[0], StrategyTesting.PLAYER).grudge = 1;
        f.playerTie(p[0], StrategyTesting.PLAYER).fear = 1;
        for (int n = 1; n <= 4; n++) night(f, n);
        assertTrue(f.vendettas.isEmpty(), "a wary pack that fears the player swears nothing");
    }
}
