package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Halo extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Classic", "Classic", "Angel", "Crown Ring", "Tech"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x5CE1A0));
	public final ColorSetting accent = add(new ColorSetting("Accent", 0xFFFFFF));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.34, 0.22, 0.55, 0.01));
	public final NumberSetting height = add(new NumberSetting("Height", 0.28, 0.05, 0.65, 0.01));
	public final NumberSetting speed = add(new NumberSetting("Spin Speed", 1.2, 0.0, 4.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.90, 0.25, 1.0, 0.05));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public Halo() {
		super("Halo", "3D halo: classic, angel, crown ring & tech", Category.COSMETICS, false);
	}

	public static Halo instance() {
		return ModuleManager.get(Halo.class);
	}
}
