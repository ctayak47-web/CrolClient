package crolclient.client.mixin;

import crolclient.client.modules.render.AspectRatio;
import crolclient.client.modules.render.CameraTweaks;
import crolclient.client.modules.render.TotemEffect;
import crolclient.client.modules.render.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
	private void crolclient$zoomAndFov(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		float base = cir.getReturnValue();
		CameraTweaks ct = CameraTweaks.instance();
		if (useFovSetting && ct != null && ct.enabled && ct.customFov.isEnabled()) {
			base = ct.overrideFov(Math.round(base));
		}
		float next = Zoom.modifyFov(base);
		if (Float.compare(cir.getReturnValue(), next) != 0) {
			cir.setReturnValue(next);
		}
	}

	@Inject(method = "getProjectionMatrix", at = @At("RETURN"), cancellable = true, require = 0)
	private void crolclient$aspectRatio(float fov, CallbackInfoReturnable<Matrix4f> cir) {
		AspectRatio ar = AspectRatio.instance();
		if (ar == null || !ar.enabled) return;
		Matrix4f mat = cir.getReturnValue();
		if (mat == null) return;
		float targetRatio = Math.max(0.5f, ar.ratio.getFloat());
		if (mat.m11() > 0.001f) {
			Matrix4f copy = new Matrix4f(mat);
			copy.m00(copy.m11() / targetRatio);
			cir.setReturnValue(copy);
		}
	}

	@ModifyArg(method = "bobHurt", at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;"), index = 0, require = 0)
	private float crolclient$hurtTilt(float degrees) {
		CameraTweaks ct = CameraTweaks.instance();
		return ct != null && ct.enabled ? (float) ct.hurtTiltFactor(degrees) : degrees;
	}

	@Redirect(method = "bobView", at = @At(value = "INVOKE", target = "Ljava/lang/Math;abs(F)F"), require = 0)
	private float crolclient$bobView(float v) {
		CameraTweaks ct = CameraTweaks.instance();
		float abs = Math.abs(v);
		return ct != null && ct.enabled ? ct.bobbingFactor(abs) : abs;
	}

	@Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true, require = 0)
	private void crolclient$totemEffect(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
		TotemEffect te = TotemEffect.instance();
		if (te != null && te.enabled && te.opacity.getFloat() <= 0.18f) {
			ci.cancel();
		}
	}
}
