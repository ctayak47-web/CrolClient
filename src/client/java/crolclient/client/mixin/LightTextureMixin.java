package crolclient.client.mixin;

import crolclient.client.modules.render.Fullbright;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
	@Redirect(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1), require = 0)
	private float crolclient$fullbright(Double value) {
		float gamma = value != null ? value.floatValue() : 0.0f;
		Fullbright fb = Fullbright.instance();
		if (fb != null && fb.enabled) {
			return Math.max(gamma, 1.0f + fb.gamma.getFloat() * 12.0f);
		}
		return gamma;
	}
}
