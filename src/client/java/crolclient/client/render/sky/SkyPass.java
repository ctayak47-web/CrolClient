package crolclient.client.render.sky;

import crolclient.client.modules.impl.world.CustomSkyModule;
import crolclient.client.theme.Theme;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class SkyPass {
	private static final Identifier POST_ID = Identifier.fromNamespaceAndPath("crolclient", "weather_sky");
	private static final String UBO_NAME = "CrolPost";
	private static final long START_NANOS = System.nanoTime();

	private static MappableRingBuffer uniformBuffer;
	private static int uniformSize = -1;

	private SkyPass() {
	}

	public static boolean render(FrameGraphBuilder frameGraph, LevelTargetBundle targets, Camera camera) {
		CustomSkyModule ambience = CustomSkyModule.instance();
		if (ambience == null) {
			return false;
		}
		float intensity = ambience.updateSkyIntensity();
		if (intensity <= 0.001f) {
			return false;
		}

		Minecraft mc = Minecraft.getInstance();
		PostChain postChain = mc.getShaderManager().getPostChain(POST_ID, LevelTargetBundle.MAIN_TARGETS);
		if (postChain == null) {
			return false;
		}

		int width = mc.getMainRenderTarget().width;
		int height = mc.getMainRenderTarget().height;
		float aspect = width / Math.max((float) height, 1.0f);
		float flipY = FabricLoader.getInstance().isModLoaded("vulkanmod") ? -1.0f : 1.0f;
		float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float fov = mc.gameRenderer.getFov(camera, partialTick, true);
		float tanHalfFov = (float) Math.tan(Math.toRadians(fov) * 0.5);
		double pitch = Math.toRadians(camera.xRot());
		double yaw = Math.PI - Math.toRadians(camera.yRot());
		Vec3 camPos = camera.position();

		SolarState solar = SolarState.evaluate(ambience.getSkyTimeHours());
		SkyPreset.Keyframe preset = themePreset(ambience.getSkyPreset().sample(solar.hours), ambience);
		float timeSeconds = (System.nanoTime() - START_NANOS) * 1.0e-9f;

		float[] frame = new float[]{
			(float) Math.cos(pitch), (float) Math.sin(pitch), (float) Math.cos(yaw), (float) Math.sin(yaw),
			tanHalfFov * aspect, tanHalfFov * flipY,
			wrap(camPos.x * 0.0022) + timeSeconds * preset.cloudSpeed(),
			wrap(camPos.z * 0.0022) + timeSeconds * preset.cloudSpeed() * 0.55f,
			timeSeconds * preset.cloudSpeed() * 0.8f, timeSeconds * 0.02f
		};
		if (!uploadUniforms(postChain, intensity, frame, solar, preset)) {
			return false;
		}

		postChain.addToFrame(frameGraph, width, height, targets);
		return true;
	}

	private static SkyPreset.Keyframe themePreset(SkyPreset.Keyframe k, CustomSkyModule mod) {
		float g = Math.clamp(mod.themeGradient.getFloat(), 0.0f, 1.0f);
		float[] start = rgbOf(Theme.accentStart());
		float[] end = rgbOf(Theme.accentEnd());
		float[] tint = rgbOf(Theme.tintRgb());
		float[] zenith = mixRgb(k.skyZenith(), start, g * 0.55f);
		float[] horizon = mixRgb(k.skyHorizon(), mixRgb(end, tint, 0.4f), g * 0.4f);
		float cover = Math.clamp(k.cloudCover() * (0.35f + 0.65f * mod.cloudCover.getFloat()), 0.0f, 1.0f);
		return new SkyPreset.Keyframe(k.hour(), zenith, horizon, mixRgb(k.skyNadir(), tint, g * 0.4f),
			mixRgb(k.cloudLit(), end, g * 0.35f), k.cloudShadow(), cover, k.cloudDark(), k.cloudScale(), k.cloudSpeed(),
			k.hazeAmount(), k.hazeColor(), k.sunSize(), k.sunGlare());
	}

	private static float[] rgbOf(int rgb) {
		return new float[]{((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f};
	}

	private static float[] mixRgb(float[] a, float[] b, float t) {
		float c = Math.clamp(t, 0.0f, 1.0f);
		return new float[]{a[0] + (b[0] - a[0]) * c, a[1] + (b[1] - a[1]) * c, a[2] + (b[2] - a[2]) * c};
	}

	private static float wrap(double v) {
		return (float) (v - 128.0 * Math.floor(v / 128.0));
	}

	private static float[] unit(float[] v) {
		float len = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
		float inv = len > 1.0e-6f ? 1.0f / len : 1.0f;
		return new float[]{v[0] * inv, v[1] * inv, v[2] * inv};
	}

	private static boolean uploadUniforms(PostChain postChain, float intensity, float[] f, SolarState solar, SkyPreset.Keyframe preset) {
		float[] sunDir = unit(solar.sunDir);
		float[] glowDir = unit(solar.glowDir);
		PostPass targetPass = null;
		GpuBuffer defaultUbo = null;
		for (PostPass pass : postChain.passes) {
			GpuBuffer ubo = pass.customUniforms.get(UBO_NAME);
			if (ubo != null) {
				targetPass = pass;
				defaultUbo = ubo;
				break;
			}
		}
		if (targetPass == null) {
			return false;
		}

		int size = (int) defaultUbo.size();
		if (uniformBuffer == null || uniformSize != size) {
			if (uniformBuffer != null) {
				uniformBuffer.close();
			}
			uniformBuffer = new MappableRingBuffer(() -> "crolclient_weather_sky_ubo", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, size);
			uniformSize = size;
		}

		uniformBuffer.rotate();
		GpuBuffer activeBuffer = uniformBuffer.currentBuffer();
		if (activeBuffer.isClosed()) {
			uniformBuffer.close();
			uniformBuffer = new MappableRingBuffer(() -> "crolclient_weather_sky_ubo", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, size);
			activeBuffer = uniformBuffer.currentBuffer();
		}
		try (GpuBuffer.MappedView mapped = RenderSystem.getDevice().createCommandEncoder().mapBuffer(activeBuffer, false, true)) {
			Std140Builder.intoBuffer(mapped.data())
				.putVec4(intensity, preset.sunGlare() * solar.sunVisibility, preset.cloudCover(), preset.cloudDark())
				.putVec4(preset.cloudScale(), Math.min(1.4f, preset.hazeAmount()), solar.glowFocus, 0.0f)
				.putVec4(f[0], f[1], f[2], f[3])
				.putVec4(f[4], f[5], 0.0f, 0.0f)
				.putVec4(f[6], f[7], f[8], f[9])
				.putVec4(preset.skyZenith()[0], preset.skyZenith()[1], preset.skyZenith()[2], 0.0f)
				.putVec4(preset.skyHorizon()[0], preset.skyHorizon()[1], preset.skyHorizon()[2], 0.0f)
				.putVec4(preset.skyNadir()[0], preset.skyNadir()[1], preset.skyNadir()[2], 0.0f)
				.putVec4(sunDir[0], sunDir[1], sunDir[2], 0.0f)
				.putVec4(solar.sunColor[0], solar.sunColor[1], solar.sunColor[2], 0.0f)
				.putVec4(preset.cloudLit()[0], preset.cloudLit()[1], preset.cloudLit()[2], 0.0f)
				.putVec4(preset.cloudShadow()[0], preset.cloudShadow()[1], preset.cloudShadow()[2], 0.0f)
				.putVec4(preset.hazeColor()[0], preset.hazeColor()[1], preset.hazeColor()[2], 0.0f)
				.putVec4(glowDir[0], glowDir[1], glowDir[2], 0.0f);
		}
		targetPass.customUniforms.put(UBO_NAME, activeBuffer);
		return true;
	}
}
