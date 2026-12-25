package crolclient.client.mixin;

import crolclient.client.modules.world.Fog;
import java.nio.ByteBuffer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Shadow
	protected abstract void updateBuffer(ByteBuffer buffer, int offset, Vector4f color, float envStart, float envEnd, float distStart, float distEnd, float skyEnd, float cloudEnd);

	@Inject(method = "computeFogColor", at = @At("RETURN"), cancellable = true, require = 0)
	private void crolclient$computeFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, CallbackInfoReturnable<Vector4f> cir) {
		Fog mod = Fog.instance();
		if (mod != null && mod.enabled) {
			int rgb = mod.color.getRgb();
			cir.setReturnValue(new Vector4f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1.0f));
		}
	}

	@Redirect(
		method = "setupFog",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"
		),
		require = 0
	)
	private void crolclient$updateFogBuffer(FogRenderer instance, ByteBuffer buffer, int offset, Vector4f color, float envStart, float envEnd, float distStart, float distEnd, float skyEnd, float cloudEnd) {
		Fog mod = Fog.instance();
		if (mod != null && mod.enabled) {
			int rgb = mod.color.getRgb();
			float dist = mod.distance.getFloat();
			float start = Math.min(mod.start.getFloat(), Math.max(0f, dist - 2f));
			this.updateBuffer(buffer, offset, new Vector4f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1.0f), Float.MAX_VALUE, Float.MAX_VALUE, start, dist, dist, dist);
			return;
		}
		this.updateBuffer(buffer, offset, color, envStart, envEnd, distStart, distEnd, skyEnd, cloudEnd);
	}
}
