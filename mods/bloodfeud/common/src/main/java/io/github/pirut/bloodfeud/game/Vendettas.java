package io.github.pirut.bloodfeud.game;

import io.github.pirut.bloodfeud.BloodFeud;
import io.github.pirut.bloodfeud.feud.Brute;
import io.github.pirut.bloodfeud.feud.Feud;
import io.github.pirut.bloodfeud.feud.Lang;
import io.github.pirut.bloodfeud.feud.Msg;
import io.github.pirut.bloodfeud.feud.Pack;
import io.github.pirut.bloodfeud.feud.Vendetta;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Vendettas in the world (VENDETTAS.md). The engine decides who swears one, gathers and marches; here the player is
 * warned, war banners go up at the pack's camp while it gathers, and once it marches its warband comes for the player
 * at night, as an outing (so the owner's sieges apply to it only with sieges on, and it breaks nothing otherwise). How
 * it ends goes back to the engine: who fell, and whether the player was killed.
 */
final class Vendettas {
    /** At most this many of a warband's grunts in the world at once; the rest stay behind it and count as back. */
    static final int MAX_OUT = 12;
    /** A warband hunts for at most five minutes before it falls back. */
    static final long MAX_TICKS = 6000;
    /** Seconds between tries to bring a warband out when there was no room for it. */
    private static final long RETRY_TICKS = 200;
    /** Stands in {@link Vendetta#banners} for a camp with nowhere to put one (BlockPos.of it is far out of any world). */
    static final long NO_BANNERS = Long.MIN_VALUE;

    /** A warband in the world. */
    static final class Band {
        final long vendetta;
        final Outings.Outing outing;
        final ResourceKey<Level> dimension;
        final long since;
        /** Each grunt of it in the world, with the pack it belongs to. */
        final Map<UUID, UUID> members = new HashMap<>();
        UUID leader;
        boolean killedPlayer;

        Band(long vendetta, Outings.Outing outing, ResourceKey<Level> dimension, long since) {
            this.vendetta = vendetta;
            this.outing = outing;
            this.dimension = dimension;
            this.since = since;
        }
    }

    private final Live live;
    final Map<Long, Band> bands = new HashMap<>();
    private final Map<UUID, Band> byMember = new HashMap<>();
    private final Map<Long, Long> nextTry = new HashMap<>();

    Vendettas(Live live) {
        this.live = live;
    }

    boolean anyOut() {
        return !bands.isEmpty();
    }

    /** Each second. */
    void tick(MinecraftServer server, long gt) {
        Feud f = live.data().feud;
        for (Vendetta v : new ArrayList<>(f.vendettas.values())) {
            Pack pk = f.pack(v.pack);
            ServerPlayer p = server.getPlayerList().getPlayer(v.player);
            if (v.state == Vendetta.State.DONE) {
                Band b = bands.get(v.id);
                if (b != null) dismiss(b, gt);
                lowerBanners(v);
                continue;
            }
            if (!v.told && p != null) warn(p, v, pk, f);
            if (v.state == Vendetta.State.GATHERING) {
                if (v.banners.length == 0 && pk != null) raiseBanners(v, pk);
                continue;
            }
            Band b = bands.get(v.id);
            if (b == null) {
                if (p != null && pk != null && gt >= nextTry.getOrDefault(v.id, 0L) && canFind(p, pk)) bringOut(v, pk, p, gt);
            } else {
                follow(b, v, p, gt);
            }
        }
        for (Band b : new ArrayList<>(bands.values())) {
            if (!f.vendettas.containsKey(b.vendetta)) dismiss(b, gt); // forgotten (the feud was reset)
        }
    }

    /** The player hears of it: who swore it, for what, and when it comes. */
    private void warn(ServerPlayer p, Vendetta v, Pack pk, Feud f) {
        v.told = true;
        live.data().changed();
        if (pk == null) return;
        Lang lp = Langs.of(p);
        long nights = v.marchNight - Math.floorDiv(live.now(), Feud.DAY);
        Msg.Term cause = new Msg.Term("vendetta.cause." + v.cause);
        String text = v.state == Vendetta.State.MARCHING ? lp.t("game.vendetta.marching", lp.clan(pk), cause)
                : nights <= 1 ? lp.t("game.vendetta.declared.one", lp.clan(pk), cause)
                : lp.t("game.vendetta.declared", lp.clan(pk), cause, nights);
        p.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.RED));
        p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.5f, 0.8f);
    }

    /** Whether the warband can come for the player now: at night, out in the world, in reach of its home. */
    private boolean canFind(ServerPlayer p, Pack pk) {
        if (p.isCreative() || p.isSpectator() || !p.isAlive()) return false;
        Level level = p.level();
        if (!Live.dim(level).equals(pk.dimension)) return false;
        if (!level.dimensionType().hasFixedTime() && level.isDay()) return false;
        return pk.distanceTo(pk.dimension, p.getBlockX(), p.getBlockZ()) <= Feud.AWAKE_RANGE;
    }

    void bringOut(Vendetta v, Pack pk, ServerPlayer p, long gt) {
        Band b = live.spawnWarband((ServerLevel) p.level(), v, pk, p);
        if (b == null) {
            nextTry.put(v.id, gt + RETRY_TICKS);
            return;
        }
        nextTry.remove(v.id);
        bands.put(v.id, b);
        for (UUID m : b.members.keySet()) byMember.put(m, b);
        live.data().feud.vendettaOut(v, true);
        Lang lp = Langs.of(p);
        p.sendSystemMessage(Component.literal(lp.t("game.vendetta.found", lp.clan(pk), b.members.size()))
                .withStyle(ChatFormatting.RED));
        p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.7f, 1f);
    }

    /** The warband hunts its player until it has killed them, lost everyone, lost them, or the night is over. */
    private void follow(Band b, Vendetta v, ServerPlayer p, long gt) {
        for (UUID m : new ArrayList<>(b.members.keySet())) {
            Entity e = live.memberEntity(m);
            if (e == null || e.isRemoved() || !e.isAlive()) { // gone back (its outing ended) or unloaded: it is home
                b.members.remove(m);
                byMember.remove(m);
            } else if (p != null && e instanceof Mob mob && mob.getTarget() == null && mob.distanceToSqr(p) < 64 * 64) {
                mob.setTarget(p);
            }
        }
        boolean leaderOut = b.leader != null && live.data().feud.brute(b.leader) != null
                && live.isActive(live.data().feud.brute(b.leader));
        boolean lost = p == null || !p.isAlive() && !b.killedPlayer || p.level().dimension() != b.dimension;
        boolean day = p != null && !p.level().dimensionType().hasFixedTime() && p.level().isDay();
        if (b.killedPlayer || lost || day || gt - b.since > MAX_TICKS || b.members.isEmpty() && !leaderOut) end(b, v, p, gt);
    }

    private void end(Band b, Vendetta v, ServerPlayer p, long gt) {
        dismiss(b, gt);
        Feud f = live.data().feud;
        f.vendettaOver(v, b.killedPlayer, live.now());
        Pack pk = f.pack(v.pack);
        if (p != null && pk != null && v.outcome != null) {
            Lang lp = Langs.of(p);
            String key = switch (v.outcome) {
                case WON -> "game.vendetta.won";
                case BROKEN -> f.playerTie(pk, v.player).pactUntil > Math.floorDiv(live.now(), Feud.DAY)
                        ? "game.vendetta.truce" : "game.vendetta.broken";
                default -> "game.vendetta.withdrew";
            };
            p.sendSystemMessage(Component.literal(lp.t(key, lp.clan(pk))).withStyle(ChatFormatting.GOLD));
        }
        live.announce(f.drainNews());
        lowerBanners(v);
        live.data().changed();
    }

    /** Its grunts still in the world go home. */
    private void dismiss(Band b, long gt) {
        bands.remove(b.vendetta);
        for (UUID m : b.members.keySet()) byMember.remove(m);
        b.members.clear();
        live.dismiss(b.outing, gt);
        Vendetta v = live.data().feud.vendettas.get(b.vendetta);
        if (v != null) live.data().feud.vendettaOut(v, false);
    }

    /** A mob died. True if it was a warband's grunt (its loss is the vendetta's, already out of its pack's numbers). */
    boolean died(Mob mob) {
        Band b = byMember.remove(mob.getUUID());
        if (b == null) return false;
        UUID pack = b.members.remove(mob.getUUID());
        Vendetta v = live.data().feud.vendettas.get(b.vendetta);
        if (v != null && pack != null) live.data().feud.warbandLeft(v, pack, false);
        return true;
    }

    /** A warband's grunt killed its player and rises as a Brute of its pack: it leaves the warband. */
    void rose(Mob mob) {
        Band b = byMember.remove(mob.getUUID());
        if (b == null) return;
        UUID pack = b.members.remove(mob.getUUID());
        Vendetta v = live.data().feud.vendettas.get(b.vendetta);
        if (v != null && pack != null) live.data().feud.warbandLeft(v, pack, true);
    }

    /** A player was killed by a mob: if it was of the warband sworn on them, the vendetta is had. */
    void killedPlayer(ServerPlayer player, Mob killer, Brute brute) {
        Band b = byMember.get(killer.getUUID());
        if (b == null && brute != null) {
            for (Band x : bands.values()) if (brute.id.equals(x.leader)) b = x;
        }
        if (b == null) return;
        Vendetta v = live.data().feud.vendettas.get(b.vendetta);
        if (v != null && v.player.equals(player.getUUID())) b.killedPlayer = true;
    }

    // ---------------------------------------------------------------- war banners

    /** While it gathers, two red banners stand at the pack's camp (only a built one, and only with camps on). */
    private void raiseBanners(Vendetta v, Pack pk) {
        if (!pk.siteSet || pk.builtTier <= 0 || !BloodFeud.config().buildCamps) return;
        ServerLevel level = live.level(pk.dimension);
        if (level == null) return;
        // just outside the camp first (open ground, in sight of it), then nearer in; opposite sides when it can
        int radius = io.github.pirut.bloodfeud.feud.SettlementTier.byLevel(pk.builtTier).radius;
        int[][] dirs = {{1, 1}, {-1, -1}, {1, -1}, {-1, 1}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        List<Long> placed = new ArrayList<>();
        boolean unloaded = false;
        for (int r : new int[]{radius + 2, radius + 4, radius / 2 + 2})
        for (int[] c : dirs) {
            if (placed.size() >= 2) break;
            int x = pk.siteX + c[0] * r, z = pk.siteZ + c[1] * r;
            if (!level.hasChunk(x >> 4, z >> 4)) {
                unloaded = true;
                continue;
            }
            BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.above())
                    || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) continue;
            boolean near = false; // two banners side by side look like one: keep them apart
            for (long l : placed) near |= BlockPos.of(l).distManhattan(at) < radius;
            if (near) continue;
            level.setBlockAndUpdate(at, Blocks.RED_BANNER.defaultBlockState());
            placed.add(at.asLong());
        }
        if (placed.isEmpty()) {
            if (!unloaded) v.banners = new long[]{NO_BANNERS}; // nowhere to put one: don't look again
            if (!unloaded) live.data().changed();
            return;
        }
        v.banners = placed.stream().mapToLong(Long::longValue).toArray();
        live.data().changed();
    }

    /** Takes a finished vendetta's banners down (those still there), then the engine forgets it. */
    private void lowerBanners(Vendetta v) {
        Pack pk = live.data().feud.pack(v.pack);
        ServerLevel level = pk == null ? null : live.level(pk.dimension);
        List<Long> left = new ArrayList<>();
        for (long l : v.banners) {
            if (l == NO_BANNERS) continue;
            BlockPos at = BlockPos.of(l);
            if (level == null) continue; // the pack is gone: nothing to tell its banners from a player's
            if (!level.hasChunk(at.getX() >> 4, at.getZ() >> 4)) {
                left.add(l);
                continue;
            }
            if (level.getBlockState(at).is(BlockTags.BANNERS)) level.removeBlock(at, false);
        }
        v.banners = left.stream().mapToLong(Long::longValue).toArray();
        if (v.state == Vendetta.State.DONE && v.banners.length == 0) live.data().feud.vendettaCleared(v);
        live.data().changed();
    }

    // ---------------------------------------------------------------- the bridge (tools/bridge)

    /** Each vendetta, and whether its banners stand. */
    List<String> report() {
        Feud f = live.data().feud;
        List<String> out = new ArrayList<>();
        int up = 0, raised = 0;
        List<String> rows = new ArrayList<>();
        for (Vendetta v : f.vendettas.values()) {
            Pack pk = f.pack(v.pack);
            ServerLevel level = pk == null ? null : live.level(pk.dimension);
            int standing = 0;
            for (long l : v.banners) {
                if (l == NO_BANNERS) continue;
                BlockPos at = BlockPos.of(l);
                if (level != null && level.hasChunk(at.getX() >> 4, at.getZ() >> 4) && level.getBlockState(at).is(BlockTags.BANNERS)) standing++;
            }
            up += standing;
            raised += (int) java.util.Arrays.stream(v.banners).filter(l -> l != NO_BANNERS).count();
            rows.add("vendetta id=" + v.id + " pack=" + v.pack.toString().substring(0, 8) + " player=" + f.playerNames.getOrDefault(v.player, "?")
                    + " state=" + v.state + " cause=" + v.cause + " declared=" + v.declaredNight + " march=" + v.marchNight
                    + " waited=" + v.waited + " committed=" + v.grunts() + " fallen=" + v.fallen + " out=" + bands.containsKey(v.id)
                    + " banners=" + standing + "/" + java.util.Arrays.stream(v.banners).filter(l -> l != NO_BANNERS).count() + " outcome=" + (v.outcome == null ? "-" : v.outcome)
                    + " packGrunts=" + (pk == null ? "-" : pk.grunts) + " at=" + bannerList(v));
        }
        out.add("vendettas n=" + f.vendettas.size() + " bands=" + bands.size() + " bannersUp=" + up + "/" + raised
                + " rest=" + f.vendettaRest.size() + " on=" + f.vendettasOn + " ended=" + f.vendettaEnds);
        out.addAll(rows);
        return out;
    }

    private static String bannerList(Vendetta v) {
        String at = java.util.Arrays.stream(v.banners).filter(l -> l != NO_BANNERS).mapToObj(BlockPos::of)
                .map(b -> b.getX() + "," + b.getY() + "," + b.getZ()).collect(java.util.stream.Collectors.joining(";"));
        return at.isEmpty() ? "-" : at;
    }

    /** Every pack a watcher keeps awake is wronged by the nearest one, as much as it can be (to see vendettas sworn). */
    List<String> wrong(List<Feud.PlayerSpot> watchers) {
        Feud f = live.data().feud;
        int n = 0;
        for (Pack pk : f.packs.values()) {
            Feud.PlayerSpot best = null;
            double d = Double.MAX_VALUE;
            for (Feud.PlayerSpot s : watchers) {
                double e = pk.distanceTo(s.dimension(), s.x(), s.z());
                if (e < d) {
                    d = e;
                    best = s;
                }
            }
            if (best == null || d > Feud.AWAKE_RANGE) continue;
            f.playerNames.put(best.id(), "watcher-" + best.id().getLeastSignificantBits());
            f.playerTie(pk, best.id()).grudge = io.github.pirut.bloodfeud.feud.strategy.Tie.MAX_GRUDGE;
            f.profile(pk).aggression = Math.max(f.profile(pk).aggression, 0.7);
            n++;
        }
        live.data().changed();
        return List.of("wronged packs=" + n);
    }

    void clear() {
        bands.clear();
        byMember.clear();
        nextTry.clear();
    }
}
