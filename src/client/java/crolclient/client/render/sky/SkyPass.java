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
	private static final float FLIP_Y = FabricLoader.getInstance().isModLoaded("vulkanmod") ? -1.0f : 1.0f;

	private static MappableRingBuffer uniformBuffer;
	private static int uniformSize = -1;

	// Reusable per-frame scratch buffers to avoid allocations during world render.
	private static final float[] FRAME = new float[10];
	private static final float[] RGB_START = new float[3];
	private static final float[] RGB_END = new float[3];
	private static final float[] RGB_TINT = new float[3];
	private static final float[] RGB_TMP = new float[3];
	private static final float[] ZENITH = new float[3];
	private static final float[] HORIZON = new float[3];
	private static final float[] NADIR = new float[3];
	private static final float[] CLOUD_LIT = new float[3];
	private static final float[] SUN_DIR = new float[3];
	private static final float[] GLOW_DIR = new float[3];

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
		float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float fov = mc.gameRenderer.getFov(camera, partialTick, true);
		float tanHalfFov = (float) Math.tan(Math.toRadians(fov) * 0.5);
		double pitch = Math.toRadians(camera.xRot());
		double yaw = Math.PI - Math.toRadians(camera.yRot());
		Vec3 camPos = camera.position();

		SolarState solar = SolarState.evaluate(ambience.getSkyTimeHours());
		SkyPreset.Keyframe k = ambience.getSkyPreset().sample(solar.hours);
		float timeSeconds = (System.nanoTime() - START_NANOS) * 1.0e-9f;

		float g = Math.clamp(ambience.themeGradient.getFloat(), 0.0f, 1.0f);
		rgbOf(Theme.accentStart(), RGB_START);
		rgbOf(Theme.accentEnd(), RGB_END);
		rgbOf(Theme.tintRgb(), RGB_TINT);
		mixRgb(k.skyZenith(), RGB_START, g * 0.55f, ZENITH);
		mixRgb(RGB_END, RGB_TINT, 0.4f, RGB_TMP);
		mixRgb(k.skyHorizon(), RGB_TMP, g * 0.4f, HORIZON);
		mixRgb(k.skyNadir(), RGB_TINT, g * 0.4f, NADIR);
		mixRgb(k.cloudLit(), RGB_END, g * 0.35f, CLOUD_LIT);
		float cover = Math.clamp(k.cloudCover() * (0.35f + 0.65f * ambience.cloudCover.getFloat()), 0.0f, 1.0f);
		float liteFlag = Theme.quality == Theme.Quality.LITE ? 1.0f : 0.0f;

		FRAME[0] = (float) Math.cos(pitch);
		FRAME[1] = (float) Math.sin(pitch);
		FRAME[2] = (float) Math.cos(yaw);
		FRAME[3] = (float) Math.sin(yaw);
		FRAME[4] = tanHalfFov * aspect;
		FRAME[5] = tanHalfFov * FLIP_Y;
		FRAME[6] = wrap(camPos.x * 0.0022) + timeSeconds * k.cloudSpeed();
		FRAME[7] = wrap(camPos.z * 0.0022) + timeSeconds * k.cloudSpeed() * 0.55f;
		FRAME[8] = timeSeconds * k.cloudSpeed() * 0.8f;
		FRAME[9] = timeSeconds * 0.02f;

		if (!uploadUniforms(postChain, intensity, FRAME, solar, k, cover, liteFlag)) {
			return false;
		}

		postChain.addToFrame(frameGraph, width, height, targets);
		return true;
	}

	private static void rgbOf(int rgb, float[] out) {
		out[0] = ((rgb >> 16) & 0xFF) / 255f;
		out[1] = ((rgb >> 8) & 0xFF) / 255f;
		out[2] = (rgb & 0xFF) / 255f;
	}

	private static void mixRgb(float[] a, float[] b, float t, float[] out) {
		float c = Math.clamp(t, 0.0f, 1.0f);
		out[0] = a[0] + (b[0] - a[0]) * c;
		out[1] = a[1] + (b[1] - a[1]) * c;
		out[2] = a[2] + (b[2] - a[2]) * c;
	}

	private static float wrap(double v) {
		return (float) (v - 128.0 * Math.floor(v / 128.0));
	}

	private static void unit(float[] v, float[] out) {
		float len = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
		float inv = len > 1.0e-6f ? 1.0f / len : 1.0f;
		out[0] = v[0] * inv;
		out[1] = v[1] * inv;
		out[2] = v[2] * inv;
	}

	private static boolean uploadUniforms(
		PostChain postChain,
		float intensity,
		float[] f,
		SolarState solar,
		SkyPreset.Keyframe preset,
		float cover,
		float liteFlag
	) {
		unit(solar.sunDir, SUN_DIR);
		unit(solar.glowDir, GLOW_DIR);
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
				.putVec4(intensity, preset.sunGlare() * solar.sunVisibility, cover, preset.cloudDark())
				.putVec4(preset.cloudScale(), Math.min(1.4f, preset.hazeAmount()), solar.glowFocus, liteFlag)
				.putVec4(f[0], f[1], f[2], f[3])
				.putVec4(f[4], f[5], 0.0f, 0.0f)
				.putVec4(f[6], f[7], f[8], f[9])
				.putVec4(ZENITH[0], ZENITH[1], ZENITH[2], 0.0f)
				.putVec4(HORIZON[0], HORIZON[1], HORIZON[2], 0.0f)
				.putVec4(NADIR[0], NADIR[1], NADIR[2], 0.0f)
				.putVec4(SUN_DIR[0], SUN_DIR[1], SUN_DIR[2], 0.0f)
				.putVec4(solar.sunColor[0], solar.sunColor[1], solar.sunColor[2], 0.0f)
				.putVec4(CLOUD_LIT[0], CLOUD_LIT[1], CLOUD_LIT[2], 0.0f)
				.putVec4(preset.cloudShadow()[0], preset.cloudShadow()[1], preset.cloudShadow()[2], 0.0f)
				.putVec4(preset.hazeColor()[0], preset.hazeColor()[1], preset.hazeColor()[2], 0.0f)
				.putVec4(GLOW_DIR[0], GLOW_DIR[1], GLOW_DIR[2], 0.0f);
		}
		targetPass.customUniforms.put(UBO_NAME, activeBuffer);
		return true;
	}
}
