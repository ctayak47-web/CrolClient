package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Aurora extends Module {
	public final ColorSetting colorA = add(new ColorSetting("Color A", 0x35F2A4));
	public final ColorSetting colorB = add(new ColorSetting("Color B", 0x5E6BFF));
	public final NumberSetting height = add(new NumberSetting("Height", 46, 22, 90, 2));
	public final NumberSetting speed = add(new NumberSetting("Speed", 0.9, 0.2, 2.5, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.58, 0.15, 0.95, 0.05));
	public final BooleanSetting nightOnly = add(new BooleanSetting("Night Only", false));

	public Aurora() {
		super("Aurora", "Waving 3D Northern Lights curtains across the sky", Category.WORLD, false);
	}

	public static Aurora instance() {
		return ModuleManager.get(Aurora.class);
	}
}
