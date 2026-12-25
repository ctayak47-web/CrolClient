package crolclient.client.mixin;

import crolclient.client.modules.impl.world.FogModule;
import java.nio.ByteBuffer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fog: overrides fog color (computeFogColor, matching Asura's FogRendererMixin) and distance
 * buffer (setupFog -> updateBuffer), clamping to effective render distance so fog is visible
 * even at 2 chunks (32 blocks).
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Shadow
	protected abstract void updateBuffer(ByteBuffer buffer, int offset, Vector4f color, float envStart, float envEnd, float distStart, float distEnd, float skyEnd, float cloudEnd);

	@Inject(method = "computeFogColor", at = @At("RETURN"), cancellable = true, require = 0)
	private void crol$computeFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, CallbackInfoReturnable<Vector4f> cir) {
		try {
			FogModule mod = FogModule.instance();
			if (mod != null && mod.enabled && mod.isFogEnabled()) {
				int rgb = mod.fogRgb();
				float r = ((rgb >> 16) & 0xFF) / 255.0f;
				float g = ((rgb >> 8) & 0xFF) / 255.0f;
				float b = (rgb & 0xFF) / 255.0f;
				cir.setReturnValue(new Vector4f(r, g, b, 1.0f));
			}
		} catch (Throwable ignored) {
		}
	}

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

			float rawStart = mod.start.getFloat();
			float rawEnd = Math.max(rawStart + 4f, mod.end.getFloat());
			float density = Math.max(0.1f, Math.min(1.0f, mod.density.getFloat()));
			float soft = mod.softness();

			float effectiveEnd = rawEnd;
			if (mod.scaleToRenderDistance.get()) {
				Minecraft mc = Minecraft.getInstance();
				float rdBlocks = mc != null && mc.options != null
					? Math.max(16f, mc.options.getEffectiveRenderDistance() * 16.0f)
					: 64f;
				// Higher density pulls fog end closer inside the visible render distance.
				float scaledEnd = rdBlocks * (1.25f - 0.85f * density);
				effectiveEnd = Math.max(8f, Math.min(rawEnd, scaledEnd));
			} else {
				effectiveEnd = Math.max(8f, rawEnd * (1.2f - 0.7f * density));
			}

			float fogStart = Math.min(rawStart, effectiveEnd * 0.45f);
			fogStart = fogStart + (effectiveEnd - fogStart) * (1f - soft) * 0.25f;
			fogStart = Math.max(0.5f, Math.min(fogStart, effectiveEnd - 2f));

			this.updateBuffer(buffer, offset, new Vector4f(r, g, b, 1.0f), fogStart, effectiveEnd, fogStart, effectiveEnd, effectiveEnd, effectiveEnd);
			return;
		}
		this.updateBuffer(buffer, offset, color, envStart, envEnd, distStart, distEnd, skyEnd, cloudEnd);
	}
}
