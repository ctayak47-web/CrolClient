package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class LandingImpact extends Module {
	public static final class Wave {
		public final double x, y, z;
		public final float power;
		public final long startMs;

		public Wave(double x, double y, double z, float power, long startMs) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.power = power;
			this.startMs = startMs;
		}
	}

	public final ColorSetting color = add(new ColorSetting("Color", 0x62F0B0));
	public final NumberSetting minFall = add(new NumberSetting("Min Fall", 3.5, 1.5, 12.0, 0.5));
	public final NumberSetting maxRadius = add(new NumberSetting("Radius", 3.2, 1.5, 7.0, 0.25));
	public final NumberSetting duration = add(new NumberSetting("Duration", 0.9, 0.4, 2.0, 0.1, "s"));
	public final BooleanSetting shards = add(new BooleanSetting("Shards", true));

	public final List<Wave> waves = new ArrayList<>();
	private boolean wasAirborne;
	private double maxFall;

	public LandingImpact() {
		super("LandingImpact", "3D shockwave & radial shards after high falls", Category.RENDER, false);
	}

	public static LandingImpact instance() {
		return ModuleManager.get(LandingImpact.class);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) return;
		long now = System.currentTimeMillis();
		long maxAge = (long) (duration.get() * 1000.0);
		waves.removeIf(w -> now - w.startMs > maxAge);

		boolean ground = mc.player.onGround();
		if (!ground && !mc.player.isInWater()) {
			wasAirborne = true;
			if (mc.player.fallDistance > maxFall) {
				maxFall = mc.player.fallDistance;
			}
		} else if (wasAirborne) {
			wasAirborne = false;
			if (ground && maxFall >= minFall.get()) {
				float power = (float) Math.min(1.6, 0.75 + (maxFall - minFall.get()) * 0.12);
				waves.add(new Wave(mc.player.getX(), mc.player.getY() + 0.04, mc.player.getZ(), power, now));
				if (waves.size() > 8) waves.remove(0);
			}
			maxFall = 0.0;
		}
	}

	@Override
	protected void onDisable() {
		waves.clear();
		wasAirborne = false;
		maxFall = 0.0;
	}
}
