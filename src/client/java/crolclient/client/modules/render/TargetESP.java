package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import net.minecraft.world.entity.Entity;

public class TargetESP extends Module {
	private static TargetESP INSTANCE;
	private static Entity lastTarget;
	private static long lastHitMs;

	public final ModeSetting style = add(new ModeSetting("Style", "Constellation", "Constellation", "Cards", "Halo", "Ring", "Pulse"));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.95, 0.4, 2.2, 0.05));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.2, 0.3, 3.5, 0.1));
	public final NumberSetting stars = add(new NumberSetting("Stars", 8.0, 3.0, 16.0, 1.0));
	public final NumberSetting starSize = add(new NumberSetting("Star Size", 0.11, 0.04, 0.28, 0.01));
	public final NumberSetting glow = add(new NumberSetting("Glow", 0.85, 0.0, 1.5, 0.05));
	public final BooleanSetting lines = add(new BooleanSetting("Lines", true));
	public final NumberSetting cardsCount = add(new NumberSetting("Cards", 4.0, 2.0, 8.0, 1.0));
	public final ColorSetting color = add(new ColorSetting("Color", 0x19E06B));
	public final ColorSetting secondaryColor = add(new ColorSetting("Color 2", 0x0E7042));

	public TargetESP() {
		super("TargetESP", "Constellation, Cards, Halo, Ring, Pulse around target", Category.RENDER);
		INSTANCE = this;
	}

	public static TargetESP instance() { return INSTANCE; }
	public static long lastAttackMs() { return lastHitMs; }
	public static void setTarget(Entity e) {
		lastTarget = e;
		lastHitMs = System.currentTimeMillis();
	}
	public static Entity activeTarget() {
		if (lastTarget == null || !lastTarget.isAlive() || System.currentTimeMillis() - lastHitMs > 3000L) {
			return null;
		}
		return lastTarget;
	}
}
