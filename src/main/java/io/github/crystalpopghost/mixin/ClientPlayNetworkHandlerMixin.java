package io.github.crystalpopghost.mixin;

import io.github.crystalpopghost.track.PopTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.network.packet.s2c.play.EntitiesDestroyS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {

    /** Entity status 35 = EntityStatuses.USE_TOTEM_OF_UNDYING */
    @Inject(method = "onEntityStatus", at = @At("HEAD"))
    private void crystalpopghost$onStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
        if (packet.getStatus() != (byte) 35) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        Entity entity = packet.getEntity(mc.world);
        if (entity instanceof AbstractClientPlayerEntity player) {
            PopTracker.onTotemPop(player);
        }
    }

    /** An End Crystal that vanishes while a player is nearby = it exploded. */
    @Inject(method = "onEntitiesDestroy", at = @At("HEAD"))
    private void crystalpopghost$onDestroy(EntitiesDestroyS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        for (int id : packet.getEntityIds()) {
            Entity e = mc.world.getEntityById(id);
            if (e instanceof EndCrystalEntity) {
                PopTracker.onCrystalRemoved(e.getX(), e.getY(), e.getZ());
            }
        }
    }
}
