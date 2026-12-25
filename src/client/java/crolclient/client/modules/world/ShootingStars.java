package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public final class ShootingStars extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", 0xE6F7FF));
	public final NumberSetting frequency = add(new NumberSetting("Rate", 1.0, 0.3, 3.0, 0.1));
	public final NumberSetting tailLength = add(new NumberSetting("Tail", 18, 8, 34, 2));
	public final BooleanSetting nightOnly = add(new BooleanSetting("Night Only", true));

	public ShootingStars() {
		super("ShootingStars", "Rare glowing 3D shooting stars streaking across night sky", Category.WORLD, false);
	}

	public static ShootingStars instance() {
		return ModuleManager.get(ShootingStars.class);
	}
}
