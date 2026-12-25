package crolclient.client.mixin;

import crolclient.client.modules.impl.render.AspectRatioModule;
import crolclient.client.modules.impl.render.ZoomModule;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom (FOV divisor) and AspectRatio (projection matrix stretch). */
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

	@Inject(method = "getProjectionMatrix", at = @At("RETURN"), require = 0)
	private void crol$aspectProjection(float fov, CallbackInfoReturnable<Matrix4f> cir) {
		try {
			AspectRatioModule mod = AspectRatioModule.instance();
			if (mod == null || !mod.enabled) {
				return;
			}
			Minecraft mc = Minecraft.getInstance();
			if (mc == null || mc.getWindow() == null) {
				return;
			}
			int w = mc.getWindow().getWidth();
			int h = mc.getWindow().getHeight();
			if (w <= 0 || h <= 0) {
				return;
			}
			float nativeAspect = (float) w / (float) h;
			float targetAspect = Math.max(0.5f, Math.min(3.0f, mod.targetRatio()));
			if (Math.abs(nativeAspect - targetAspect) < 0.005f) {
				return;
			}
			Matrix4f mat = cir.getReturnValue();
			if (mat != null) {
				// Scale X term directly so the projection matrix stretches/compresses to targetAspect.
				mat.m00(mat.m00() * (nativeAspect / targetAspect));
			}
		} catch (Throwable ignored) {
		}
	}
}
