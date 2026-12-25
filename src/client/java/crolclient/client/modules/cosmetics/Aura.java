package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Aura extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.95, 0.5, 1.8, 0.05));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.4, 0.2, 3.5, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.75, 0.2, 1.0, 0.05));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public Aura() {
		super("Aura", "3D orbiting energy rings around player", Category.COSMETICS, false);
	}

	public static Aura instance() {
		return ModuleManager.get(Aura.class);
	}
}
