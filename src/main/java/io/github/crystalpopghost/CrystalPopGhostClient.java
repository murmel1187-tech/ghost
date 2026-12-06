package io.github.crystalpopghost;

import io.github.crystalpopghost.config.ModConfig;
import io.github.crystalpopghost.render.GhostRenderer;
import io.github.crystalpopghost.track.PopTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

public class CrystalPopGhostClient implements ClientModInitializer {
    public static final String MOD_ID = "crystalpopghost";

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(PopTracker::tick);
        // If nothing is drawn in-game, try WorldRenderEvents.BEFORE_ENTITIES here instead.
        WorldRenderEvents.AFTER_ENTITIES.register(GhostRenderer::render);
    }
}
