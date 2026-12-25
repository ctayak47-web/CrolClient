package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Wings extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 1.8, 0.05));
	public final NumberSetting flapSpeed = add(new NumberSetting("Flap Speed", 1.5, 0.2, 4.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.78, 0.2, 1.0, 0.05));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public Wings() {
		super("Wings", "Animated 3D glowing wings on back", Category.COSMETICS, false);
	}

	public static Wings instance() {
		return ModuleManager.get(Wings.class);
	}
}
