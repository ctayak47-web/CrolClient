package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class SpeedLines extends Module {
	public final ModeSetting trigger = add(new ModeSetting("Trigger", "Sprint+Elytra", "Sprint+Elytra", "Elytra Only", "Always"));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFF));
	public final NumberSetting density = add(new NumberSetting("Lines", 28, 12, 48, 2));
	public final NumberSetting length = add(new NumberSetting("Length", 0.34, 0.16, 0.55, 0.02));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.58, 0.15, 0.95, 0.05));

	public SpeedLines() {
		super("SpeedLines", "Anime radial speed streaks on sprint and elytra", Category.RENDER, false);
	}

	public static SpeedLines instance() {
		return ModuleManager.get(SpeedLines.class);
	}
}
