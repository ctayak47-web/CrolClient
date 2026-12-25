package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class BackSword extends Module {
	public final ModeSetting model = add(new ModeSetting("Model", "CyberKatana", "CyberKatana", "GreatSword", "Scythe", "DemonBlade", "AshuraBlade"));
	public final ColorSetting color = add(new ColorSetting("Glow Color", 0x3D6E56));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.6, 1.6, 0.05));
	public final NumberSetting angle = add(new NumberSetting("Angle", 40, -60, 60, 2));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public BackSword() {
		super("Back Sword", "3D stylized sword mounted on back", Category.COSMETICS, false);
	}

	public static BackSword instance() {
		return ModuleManager.get(BackSword.class);
	}
}
