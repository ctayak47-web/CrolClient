package crolclient.client.mixin;

import crolclient.client.modules.impl.render.ZoomModule;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: divides the FOV by the smooth zoom factor. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void crol$fov(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		try {
			ZoomModule zoom = ZoomModule.instance();
			if (zoom != null && zoom.enabled) {
				float z = zoom.currentZoom();
				if (z > 1.001f) {
					cir.setReturnValue(cir.getReturnValueF() / z);
				}
			}
		} catch (Throwable ignored) {
		}
	}
}
