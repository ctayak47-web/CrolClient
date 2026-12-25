package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.sky.SkyPreset;

public class CustomSky extends Module {
	private static CustomSky INSTANCE;
	public final ModeSetting style = add(new ModeSetting("Style", "Overcast", "Overcast", "Clear", "Sunset"));
	public final NumberSetting intensity = add(new NumberSetting("Intensity", 0.85, 0.0, 1.0, 0.05));
	public final NumberSetting timeHours = add(new NumberSetting("Sky Time", 19.5, 0.0, 24.0, 0.5, "h"));

	public CustomSky() {
		super("CustomSky", "Theme-aware gradient sky dome (weather_sky.fsh)", Category.WORLD);
		INSTANCE = this;
	}

	public static CustomSky instance() { return INSTANCE; }

	public float skyHours() {
		return timeHours.getFloat();
	}

	public SkyPreset skyPreset() {
		return switch (style.get()) {
			case "Clear" -> SkyPreset.STORM;
			case "Sunset" -> SkyPreset.STORM;
			default -> SkyPreset.STORM;
		};
	}
}
