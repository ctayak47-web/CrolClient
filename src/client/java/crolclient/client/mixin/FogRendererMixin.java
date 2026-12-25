package crolclient.client.mixin;

import crolclient.client.modules.impl.world.FogModule;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fog: replaces the fog buffer (color + start/end/softness) when the Fog module is enabled. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Shadow
	protected abstract void updateBuffer(ByteBuffer buffer, int offset, Vector4f color, float envStart, float envEnd, float distStart, float distEnd, float skyEnd, float cloudEnd);

	@Redirect(
		method = "setupFog",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"
		)
	)
	private void crol$updateFogBuffer(FogRenderer instance, ByteBuffer buffer, int offset, Vector4f color, float envStart, float envEnd, float distStart, float distEnd, float skyEnd, float cloudEnd) {
		FogModule mod = FogModule.instance();
		if (mod != null && mod.enabled && mod.isFogEnabled()) {
			int rgb = mod.fogRgb();
			float r = ((rgb >> 16) & 0xFF) / 255.0f;
			float g = ((rgb >> 8) & 0xFF) / 255.0f;
			float b = (rgb & 0xFF) / 255.0f;
			float start = mod.start.getFloat();
			float end = Math.max(start + 4f, mod.end.getFloat());
			float soft = mod.softness();
			float fogStart = start + (end - start) * (1f - soft) * 0.45f;
			this.updateBuffer(buffer, offset, new Vector4f(r, g, b, 1.0f), Float.MAX_VALUE, Float.MAX_VALUE, fogStart, end, end, end);
			return;
		}
		this.updateBuffer(buffer, offset, color, envStart, envEnd, distStart, distEnd, skyEnd, cloudEnd);
	}
}
