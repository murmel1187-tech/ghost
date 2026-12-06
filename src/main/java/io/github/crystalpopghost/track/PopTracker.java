package io.github.crystalpopghost.track;

import io.github.crystalpopghost.config.ModConfig;
import io.github.crystalpopghost.render.GhostRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Correlates "End Crystal disappeared" events with "totem popped" events.
 *
 * Packet order on the client is not guaranteed (the status packet 35 is usually sent
 * during damage processing, the crystal removal a moment later), so both directions are handled:
 *   - blast first, pop later  -> look back through recent blasts
 *   - pop first, blast later  -> keep the pop "pending" for a few ticks
 */
public final class PopTracker {
    /** Crystal explosion power is 6 -> entities up to 12 blocks away are hurt. */
    private static final double MAX_DIST = 13.0;
    private static final double MAX_DIST_SQ = MAX_DIST * MAX_DIST;

    private record Blast(double x, double y, double z, long tick) {}

    private static final class Pending {
        final GhostRenderer.Ghost ghost;
        final double x, y, z;
        final long tick;
        Pending(GhostRenderer.Ghost ghost, double x, double y, double z, long tick) {
            this.ghost = ghost; this.x = x; this.y = y; this.z = z; this.tick = tick;
        }
    }

    private static final List<Blast> BLASTS = new ArrayList<>();
    private static final List<Pending> PENDING = new ArrayList<>();
    private static long now = 0;

    private PopTracker() {}

    public static void tick(MinecraftClient mc) {
        if (mc.world == null) {
            BLASTS.clear();
            PENDING.clear();
            GhostRenderer.clear();
            return;
        }
        now++;
        int window = ModConfig.get().matchWindowTicks;
        BLASTS.removeIf(b -> now - b.tick() > Math.max(window, 20));
        PENDING.removeIf(p -> now - p.tick > window);
    }

    /** Called when entity status 35 (USE_TOTEM_OF_UNDYING) arrives for a player. */
    public static void onTotemPop(AbstractClientPlayerEntity player) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (player == mc.player && !cfg.showSelf) return;

        double cx = player.getX();
        double cy = player.getY() + player.getHeight() * 0.5;
        double cz = player.getZ();

        // Snapshot NOW: pose, limbs, yaw/pitch, equipment, skin are frozen into a render state.
        GhostRenderer.Ghost ghost = GhostRenderer.capture(player);
        if (ghost == null) return;

        for (Blast b : BLASTS) {
            if (now - b.tick() <= cfg.matchWindowTicks && distSq(b.x(), b.y(), b.z(), cx, cy, cz) <= MAX_DIST_SQ) {
                GhostRenderer.add(ghost);
                return;
            }
        }
        PENDING.add(new Pending(ghost, cx, cy, cz, now));
    }

    /** Called when an End Crystal entity is removed by a destroy packet. */
    public static void onCrystalRemoved(double x, double y, double z) {
        BLASTS.add(new Blast(x, y, z, now));
        int window = ModConfig.get().matchWindowTicks;
        PENDING.removeIf(p -> {
            if (now - p.tick <= window && distSq(x, y, z, p.x, p.y, p.z) <= MAX_DIST_SQ) {
                GhostRenderer.add(p.ghost);
                return true;
            }
            return false;
        });
    }

    private static double distSq(double ax, double ay, double az, double bx, double by, double bz) {
        double dx = ax - bx, dy = ay - by, dz = az - bz;
        return dx * dx + dy * dy + dz * dz;
    }
}
