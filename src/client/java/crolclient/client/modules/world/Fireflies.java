package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Fireflies extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Fireflies", "Fireflies", "Leaves", "Embers"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x9DFF8A));
	public final NumberSetting count = add(new NumberSetting("Count", 48, 16, 110, 4));
	public final NumberSetting radius = add(new NumberSetting("Radius", 14, 6, 26, 1));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.3, 2.5, 0.1));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.1));

	public Fireflies() {
		super("Fireflies", "Volumetric 3D ambient fireflies, falling leaves & embers", Category.WORLD, false);
	}

	public static Fireflies instance() {
		return ModuleManager.get(Fireflies.class);
	}
}
