package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Orbitals extends Module {
	public final ModeSetting shape = add(new ModeSetting("Shape", "Crystals", "Crystals", "Runes", "Spheres"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x56E39F));
	public final NumberSetting count = add(new NumberSetting("Count", 4, 2, 6, 1));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.95, 0.55, 1.65, 0.05));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.3, 0.3, 3.5, 0.1));
	public final NumberSetting size = add(new NumberSetting("Size", 0.11, 0.06, 0.22, 0.01));
	public final BooleanSetting trails = add(new BooleanSetting("Trails", true));
	public final BooleanSetting firstPerson = add(new BooleanSetting("First Person", false));

	public Orbitals() {
		super("Orbitals", "Orbiting 3D crystals, runes & spheres with trails", Category.COSMETICS, false);
	}

	public static Orbitals instance() {
		return ModuleManager.get(Orbitals.class);
	}
}
