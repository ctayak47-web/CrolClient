package crolclient.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import crolclient.client.modules.impl.render.FullbrightModule;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Bypasses MC 1.21.11 OptionInstance gamma [0..1] clamping for Fullbright,
 * matching the pattern in angelvisuals' LightTextureMixin (adapted to Mojang mappings).
 */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
	@ModifyExpressionValue(
		method = "updateLightTexture",
		at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1),
		require = 0
	)
	private float crolclient$fullbrightGamma(float gamma) {
		FullbrightModule mod = FullbrightModule.instance();
		return mod != null ? mod.adjustGamma(gamma) : gamma;
	}
}
