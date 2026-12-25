package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class ChinaHat extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Santa", "China", "Halo", "Crown", "Horns", "Santa"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.56, 0.30, 0.90, 0.02));
	public final NumberSetting height = add(new NumberSetting("Height", 0.28, 0.12, 0.55, 0.02));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.78, 0.20, 1.00, 0.05));
	public final NumberSetting rotateSpeed = add(new NumberSetting("Spin", 1.2, 0.0, 4.0, 0.1));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public ChinaHat() {
		super("Hats", "3D Santa Hat, ChinaHat, Halo, Crown, Horns", Category.COSMETICS, false);
	}

	public static ChinaHat instance() {
		return ModuleManager.get(ChinaHat.class);
	}
}
