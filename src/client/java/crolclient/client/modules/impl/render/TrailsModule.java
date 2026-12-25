package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.theme.Theme;

/** Trails: Line / Ribbon / Particles built from projected quad strips (no 3D lines). */
public final class TrailsModule extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Ribbon", "Line", "Ribbon", "Particles"));
	public final BooleanSetting themeColor = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56), () -> !themeColor.get());
	private double lastX;
	private double lastY;
	private double lastZ;
	private boolean hasLast;

	public TrailsModule() {
		super("Trails", "Fading ribbon behind the player", Category.COSMETICS);
	}

	public int colorRgb() {
		return themeColor.get() ? Theme.accentEnd() : color.getRgb();
	}

	@Override
	protected void onDisable() {
		WorldFx.clearTrail();
		hasLast = false;
	}

	@Override
	protected void onTick() {
		if (mc.player == null) {
			return;
		}
		double x = mc.player.getX();
		double y = mc.player.getY();
		double z = mc.player.getZ();
		if (!hasLast || Math.abs(x - lastX) + Math.abs(y - lastY) + Math.abs(z - lastZ) > 0.06) {
			lastX = x;
			lastY = y;
			lastZ = z;
			hasLast = true;
			WorldFx.addTrail(x, y, z);
		}
	}
}
