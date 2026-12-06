package io.github.crystalpopghost.render;

import io.github.crystalpopghost.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Holds frozen render states of popped players and draws them as translucent ghosts.
 * The vanilla player renderer does the actual drawing; LivingEntityRendererMixin swaps the
 * render layer / tint color while {@link #isRendering()} is true.
 */
public final class GhostRenderer {
    public static final Identifier WHITE = Identifier.of("crystalpopghost", "textures/ghost_white.png");

    public static final class Ghost {
        final EntityRenderer<?, ?> renderer;
        final EntityRenderState state;
        final double x, y, z;
        long startNs;

        Ghost(EntityRenderer<?, ?> renderer, EntityRenderState state, double x, double y, double z) {
            this.renderer = renderer; this.state = state; this.x = x; this.y = y; this.z = z;
        }
    }

    private static final List<Ghost> GHOSTS = new ArrayList<>();
    private static boolean rendering = false;
    private static int currentColor = -1;

    private GhostRenderer() {}

    public static boolean isRendering() { return rendering; }
    public static int currentColor() { return currentColor; }
    public static void clear() { GHOSTS.clear(); }

    public static void add(Ghost ghost) {
        ghost.startNs = System.nanoTime();
        GHOSTS.add(ghost);
    }

    /** Freeze the player's current pose into an own (non-reused) render state. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Ghost capture(AbstractClientPlayerEntity player) {
        MinecraftClient mc = MinecraftClient.getInstance();
        EntityRenderer renderer = mc.getEntityRenderDispatcher().getRenderer(player);
        if (renderer == null) return null;

        EntityRenderState state = renderer.createRenderState();
        renderer.updateRenderState(player, state, 1.0f);

        state.light = 0xF000F0;                       // full bright hologram
        state.displayName = null;                     // no name tag
        state.nameLabelPos = null;
        state.onFire = false;
        state.invisible = false;
        state.outlineColor = EntityRenderState.NO_OUTLINE;
        if (state instanceof LivingEntityRenderState living) {
            living.hurt = false;                      // no red hurt flash
            living.deathTime = 0f;
            living.invisibleToPlayer = false;
        }
        ModConfig cfg = ModConfig.get();
        if (!cfg.showArmor) {
            if (state instanceof BipedEntityRenderState biped) {
                biped.equippedHeadStack = ItemStack.EMPTY;
                biped.equippedChestStack = ItemStack.EMPTY;
                biped.equippedLegsStack = ItemStack.EMPTY;
                biped.equippedFeetStack = ItemStack.EMPTY;
            }
            if (state instanceof LivingEntityRenderState living) {
                living.headItemRenderState.clear();
            }
        }
        if (!cfg.showHeldItems && state instanceof ArmedEntityRenderState armed) {
            armed.leftHandItemState.clear();
            armed.rightHandItemState.clear();
        }
        return new Ghost(renderer, state, player.getX(), player.getY(), player.getZ());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void render(WorldRenderContext ctx) {
        if (GHOSTS.isEmpty()) return;
        ModConfig cfg = ModConfig.get();
        if (!cfg.enabled) { GHOSTS.clear(); return; }

        MatrixStack matrices = ctx.matrices();
        OrderedRenderCommandQueue queue = ctx.commandQueue();
        CameraRenderState camState = ctx.worldState().cameraRenderState;
        Vec3d cam = camState.pos;

        long now = System.nanoTime();
        double durationNs = cfg.fadeSeconds * 1_000_000_000.0;

        Iterator<Ghost> it = GHOSTS.iterator();
        while (it.hasNext()) {
            Ghost g = it.next();
            float t = (float) ((now - g.startNs) / durationNs);
            if (t >= 1f) { it.remove(); continue; }

            float inv = 1f - t;
            float fade = inv * inv * (3f - 2f * inv);          // smoothstep fade-out
            int a = Math.round(cfg.alpha * fade);
            if (a <= 0) continue;
            currentColor = (a << 24) | (cfg.red << 16) | (cfg.green << 8) | cfg.blue;

            float ease = 1f - inv * inv;                        // fast start, slow end
            double rise = cfg.disperse ? cfg.driftHeight * ease : 0.0;
            float scale = cfg.disperse ? 1f + cfg.expand * ease : 1f;

            matrices.push();
            matrices.translate(g.x - cam.x, g.y - cam.y + rise, g.z - cam.z);
            if (scale != 1f) matrices.scale(scale, scale, scale);
            Vec3d off = g.state.positionOffset;
            if (off != null) matrices.translate(off.x, off.y, off.z);

            rendering = true;
            try {
                ((EntityRenderer) g.renderer).render(g.state, matrices, queue, camState);
            } finally {
                rendering = false;
                matrices.pop();
            }
        }
    }
}
