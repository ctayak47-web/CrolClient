package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Aura extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Orbs", "Orbs", "RealAura", "Spirals", "Rings"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x19E06B));
	public final ColorSetting color2 = add(new ColorSetting("Color 2", 0x00D4FF));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.85, 0.45, 1.80, 0.05));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.4, 0.2, 3.5, 0.1));
	public final NumberSetting count = add(new NumberSetting("Count", 12, 4, 24, 1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.85, 0.2, 1.0, 0.05));
	public final BooleanSetting pulse = add(new BooleanSetting("Pulse", true));
	public final BooleanSetting groundGlow = add(new BooleanSetting("Ground Glow", true));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public Aura() {
		super("Aura", "Volumetric energy aura, orbiting glowing orbs & spirals", Category.COSMETICS, false);
	}

	public static Aura instance() {
		return ModuleManager.get(Aura.class);
	}
}
