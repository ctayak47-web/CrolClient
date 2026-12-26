package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public final class HitboxVisualizer extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", 0x5CE1A0));
	public final BooleanSetting players = add(new BooleanSetting("Players", true));
	public final BooleanSetting hostile = add(new BooleanSetting("Hostile", true));
	public final BooleanSetting passive = add(new BooleanSetting("Passive", false));
	public final BooleanSetting items = add(new BooleanSetting("Items", false));
	public final BooleanSetting projectiles = add(new BooleanSetting("Projectiles", false));
	public final ColorSetting hostileColor = add(new ColorSetting("Hostile Color", 0xFF6B6B));
	public final ColorSetting passiveColor = add(new ColorSetting("Passive Color", 0x8FD6FF));
	public final ColorSetting itemColor = add(new ColorSetting("Item Color", 0xFFD45A));
	public final ColorSetting projectileColor = add(new ColorSetting("Projectile Color", 0xC79BFF));
	public final ColorSetting hoverColor = add(new ColorSetting("Hover Color", 0xFFFFFF));
	public final BooleanSetting eyeLine = add(new BooleanSetting("Eye Line", true));
	public final NumberSetting edgeWidth = add(new NumberSetting("Edge Width", 0.007, 0.005, 0.035, 0.001));
	public final NumberSetting fillAlpha = add(new NumberSetting("Fill Alpha", 0.03, 0.0, 0.45, 0.02));
	public final NumberSetting range = add(new NumberSetting("Range", 32, 8, 64, 2));

	public HitboxVisualizer() {
		super("Hitboxes", "MobileGlues-safe 3D QUADS entity hitboxes & eye vectors", Category.RENDER, false);
	}

	public static HitboxVisualizer instance() {
		return ModuleManager.get(HitboxVisualizer.class);
	}
}
