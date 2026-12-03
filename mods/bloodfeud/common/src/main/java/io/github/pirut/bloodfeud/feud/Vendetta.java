package io.github.pirut.bloodfeud.feud;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A pack's vendetta against a player (VENDETTAS.md, V1): declared for something the player did to it, gathered for one
 * to three nights at its camp, then marched: a warband of its grunts (and its allies') that the game sends at the
 * player. What comes back, and how it ended, goes back into the packs.
 */
public final class Vendetta {
    public enum State { GATHERING, MARCHING, DONE }

    /** How it ended. */
    public enum Outcome { WON, BROKEN, WITHDREW, GAVE_UP }

    public final long id;
    public final UUID pack, player;
    /** What the player did that it can't let go ("kin", "work", "camp", "theft"). */
    public final String cause;
    public final long declaredNight;
    /** The night it sets out. */
    public final long marchNight;
    public State state = State.GATHERING;
    /** Grunts each pack put in the warband (the pack's own and its allies'), by pack: out of their numbers while away. */
    public final Map<UUID, Integer> committed = new LinkedHashMap<>();
    /** Grunts of the warband that fell (gone for good from their packs). */
    public int fallen;
    /** How it ended, once {@link State#DONE}. */
    public Outcome outcome;
    /** Nights it has been on the march without finding the player. */
    public int waited;
    /** The warband is in the world right now (not saved: it never outlives a stop). */
    public transient boolean out;
    /** The player has been told it was declared. */
    public boolean told;
    /** Where the game put its war banners (packed block positions), to take them down. */
    public long[] banners = new long[0];

    public Vendetta(long id, UUID pack, UUID player, String cause, long declaredNight, long marchNight) {
        this.id = id;
        this.pack = pack;
        this.player = player;
        this.cause = cause;
        this.declaredNight = declaredNight;
        this.marchNight = marchNight;
    }

    /** The grunts it set out with: those still in it and those that fell. */
    public int sent() {
        return grunts() + fallen;
    }

    public int grunts() {
        int n = 0;
        for (int v : committed.values()) n += v;
        return n;
    }
}
