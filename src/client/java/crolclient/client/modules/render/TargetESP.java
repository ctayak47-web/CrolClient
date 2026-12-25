package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import net.minecraft.world.entity.Entity;

public class TargetESP extends Module {
	private static TargetESP INSTANCE;
	private static Entity lastTarget;
	private static long lastHitMs;

	public final ModeSetting style = add(new ModeSetting("Style", "Halo", "Halo", "Ring", "Pulse"));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.85, 0.4, 2.0, 0.05));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.2, 0.3, 3.0, 0.1));
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));

	public TargetESP() {
		super("TargetESP", "Visual halo ring around last hit entity", Category.RENDER);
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
