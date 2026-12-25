package crolclient.client.modules.impl.world;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.sky.SkyPreset;

/** CustomSky: weather_sky.fsh post effect with a theme-tinted gradient, stars glow and soft glare. */
public final class CustomSkyModule extends Module {
	public final NumberSetting themeGradient = add(new NumberSetting("Theme Gradient", 0.4, 0.0, 1.0, 0.05));
	public final NumberSetting cloudCover = add(new NumberSetting("Cloud Cover", 0.9, 0.0, 1.0, 0.05));
	public final NumberSetting intensity = add(new NumberSetting("Intensity", 0.85, 0.0, 1.0, 0.05));
	private float skyIntensity;
	private long lastSkyNanos;

	public CustomSkyModule() {
		super("CustomSky", "Theme-tinted shader sky with clouds, stars and soft glow", Category.WORLD);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static CustomSkyModule instance() {
		return ModuleManager.get(CustomSkyModule.class);
	}

	public boolean isSkyEnabled() {
		return enabled;
	}

	public SkyPreset getSkyPreset() {
		return SkyPreset.STORM;
	}

	public float getSkyTimeHours() {
		if (mc.level != null) {
			long ticks = mc.level.getDayTime() % 24000L;
			return (ticks / 1000.0f + 6.0f) % 24.0f;
		}
		return 12.0f;
	}

	public float updateSkyIntensity() {
		long now = System.nanoTime();
		float dt = lastSkyNanos == 0L ? 0.016f : Math.clamp((now - lastSkyNanos) * 1.0e-9f, 0.0f, 0.1f);
		lastSkyNanos = now;
		float target = isSkyEnabled() ? intensity.getFloat() : 0.0f;
		if (skyIntensity < target) {
			skyIntensity = Math.min(target, skyIntensity + dt * 2.5f);
		} else if (skyIntensity > target) {
			skyIntensity = Math.max(target, skyIntensity - dt * 2.5f);
		}
		return skyIntensity;
	}
}
