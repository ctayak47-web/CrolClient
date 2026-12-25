package crolclient.client.mixin;

import crolclient.client.render.sky.ColorGradingPass;
import crolclient.client.render.sky.SkyPass;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the CustomSky pass (weather_sky.fsh) and the ColorGrading pass (color_grading.fsh). */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	@Shadow
	@Final
	private LevelTargetBundle targets;

	@Inject(method = "addSkyPass", at = @At("TAIL"))
	private void crol$addSkyPass(FrameGraphBuilder frameGraph, Camera camera, GpuBufferSlice fogUbo, CallbackInfo ci) {
		try {
			SkyPass.render(frameGraph, targets, camera);
		} catch (Throwable ignored) {
		}
		try {
			ColorGradingPass.render(frameGraph, targets);
		} catch (Throwable ignored) {
		}
	}
}
