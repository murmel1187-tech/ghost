package io.github.crystalpopghost.mixin;

import io.github.crystalpopghost.config.ModConfig;
import io.github.crystalpopghost.render.GhostRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only active while GhostRenderer is drawing a ghost; normal rendering is untouched. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Shadow
    public abstract Identifier getTexture(LivingEntityRenderState state);

    @Inject(method = "getRenderLayer", at = @At("HEAD"), cancellable = true)
    private void crystalpopghost$layer(LivingEntityRenderState state, boolean showBody, boolean translucent,
                                       boolean showOutline, CallbackInfoReturnable<RenderLayer> cir) {
        if (!GhostRenderer.isRendering()) return;
        Identifier tex = ModConfig.get().renderMode == ModConfig.RenderMode.SOLID_HOLOGRAM
                ? GhostRenderer.WHITE
                : this.getTexture(state);
        cir.setReturnValue(RenderLayers.entityTranslucent(tex));
    }

    /** Final model tint (ARGB). Alpha here is what makes the model translucent. */
    @Inject(method = "getMixColor", at = @At("HEAD"), cancellable = true)
    private void crystalpopghost$mix(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        if (!GhostRenderer.isRendering()) return;
        cir.setReturnValue(GhostRenderer.currentColor());
    }

    /** Armor / cape / held items use opaque vanilla layers -> hide them unless the user wants them. */
    @Inject(method = "shouldRenderFeatures", at = @At("HEAD"), cancellable = true)
    private void crystalpopghost$features(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        ModConfig cfg = ModConfig.get();
        if (GhostRenderer.isRendering() && !cfg.showArmor && !cfg.showHeldItems) {
            cir.setReturnValue(false);
        }
    }
}
