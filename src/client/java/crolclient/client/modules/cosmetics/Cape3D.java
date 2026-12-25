package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Cape3D extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Gradient", "Gradient", "Midnight", "Crimson", "Frost"));
	public final ColorSetting topColor = add(new ColorSetting("Top Color", 0x1B3B2D));
	public final ColorSetting bottomColor = add(new ColorSetting("Bottom Color", 0x4FE39C));
	public final NumberSetting length = add(new NumberSetting("Length", 1.05, 0.65, 1.45, 0.05));
	public final NumberSetting waveSpeed = add(new NumberSetting("Wave Speed", 1.4, 0.2, 4.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.92, 0.3, 1.0, 0.05));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public Cape3D() {
		super("Cape 3D", "Articulated 10-segment 3D cloth cape with physics", Category.COSMETICS, false);
	}

	public static Cape3D instance() {
		return ModuleManager.get(Cape3D.class);
	}
}
