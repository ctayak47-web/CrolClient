package crolclient.client.mixin;

import crolclient.client.modules.render.HitColor;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "getModelTint", at = @At("RETURN"), cancellable = true, require = 0)
	private void crolclient$hitColorTint(LivingEntityRenderState renderState, CallbackInfoReturnable<Integer> cir) {
		HitColor hc = HitColor.instance();
		if (hc == null || !hc.enabled || renderState == null || !renderState.hasRedOverlay) return;
		cir.setReturnValue(hc.getEntityTintArgb());
	}

	@Inject(method = "getOverlayCoords", at = @At("RETURN"), cancellable = true, require = 0)
	private static void crolclient$disableVanillaRed(LivingEntityRenderState renderState, float whiteOverlayProgress, CallbackInfoReturnable<Integer> cir) {
		HitColor hc = HitColor.instance();
		if (hc == null || !hc.enabled || renderState == null || !renderState.hasRedOverlay) return;
		// Strip vanilla red overlay bit so HitColor's custom model tint renders pure and crisp
		cir.setReturnValue(OverlayTexture.pack(OverlayTexture.u(whiteOverlayProgress), OverlayTexture.v(false)));
	}
}
