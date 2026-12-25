package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class Footprints extends Module {
	public static final class Step {
		public final double x, y, z;
		public final float yaw;
		public final long timeMs;
		public final boolean rightFoot;

		public Step(double x, double y, double z, float yaw, long timeMs, boolean rightFoot) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.yaw = yaw;
			this.timeMs = timeMs;
			this.rightFoot = rightFoot;
		}
	}

	public final ModeSetting style = add(new ModeSetting("Style", "Rings", "Rings", "Pads", "Snowprint"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x5CE1A0));
	public final NumberSetting stride = add(new NumberSetting("Stride", 0.65, 0.3, 1.4, 0.05));
	public final NumberSetting size = add(new NumberSetting("Size", 0.28, 0.14, 0.6, 0.02));
	public final NumberSetting lifetime = add(new NumberSetting("Lifetime", 2.2, 0.6, 6.0, 0.2, "s"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.72, 0.2, 1.0, 0.05));

	public final List<Step> steps = new ArrayList<>();
	private double lastX, lastZ;
	private boolean hasLast;
	private boolean nextRight;

	public Footprints() {
		super("Footprints", "Step-synced 3D rings & glowing footprints on ground", Category.RENDER, false);
	}

	public static Footprints instance() {
		return ModuleManager.get(Footprints.class);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) return;
		long now = System.currentTimeMillis();
		long maxAge = (long) (lifetime.get() * 1000.0);
		steps.removeIf(s -> now - s.timeMs > maxAge);

		if (!mc.player.onGround()) {
			hasLast = false;
			return;
		}
		double px = mc.player.getX();
		double py = mc.player.getY();
		double pz = mc.player.getZ();
		if (!hasLast) {
			lastX = px;
			lastZ = pz;
			hasLast = true;
			return;
		}
		double dx = px - lastX;
		double dz = pz - lastZ;
		double dist = Math.sqrt(dx * dx + dz * dz);
		if (dist >= stride.get()) {
			float yawRad = (float) Math.atan2(dx, dz);
			double perp = nextRight ? -0.15 : 0.15;
			double ox = Math.cos(yawRad) * perp;
			double oz = -Math.sin(yawRad) * perp;
			steps.add(new Step(px + ox, py + 0.015, pz + oz, yawRad, now, nextRight));
			if (steps.size() > 64) {
				steps.remove(0);
			}
			nextRight = !nextRight;
			lastX = px;
			lastZ = pz;
		}
	}

	@Override
	protected void onDisable() {
		steps.clear();
		hasLast = false;
	}
}
