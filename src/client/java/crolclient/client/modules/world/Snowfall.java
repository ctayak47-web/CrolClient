package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Snowfall extends Module {
	public final NumberSetting density = add(new NumberSetting("Density", 120.0, 40.0, 220.0, 10.0));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.1, 0.4, 2.5, 0.1));
	public final NumberSetting size = add(new NumberSetting("Size", 0.06, 0.03, 0.12, 0.01));
	public final NumberSetting wind = add(new NumberSetting("Wind", 0.45, 0.0, 1.5, 0.05));
	public final ColorSetting color = add(new ColorSetting("Color", 0xEFF7FF));

	public Snowfall() {
		super("Snowfall", "New Year 3D drifting snowflake quads", Category.WORLD, true);
	}

	public static Snowfall instance() {
		return ModuleManager.get(Snowfall.class);
	}
}
