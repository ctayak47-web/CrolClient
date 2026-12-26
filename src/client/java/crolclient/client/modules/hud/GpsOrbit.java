package crolclient.client.modules.hud;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;

/** Настройки орбитальной GPS-стрелки; отрисовка в WaypointManager. */
public final class GpsOrbit extends Module {
	public final NumberSetting radius = add(new NumberSetting("Radius", 50.0, 46.0, 56.0, 1.0));
	public final NumberSetting size = add(new NumberSetting("Size", 26.0, 18.0, 36.0, 1.0));
	public final BooleanSetting hidePill = add(new BooleanSetting("Hide Pill", false));

	public GpsOrbit() {
		super("GPS Orbit", "Arrow around the crosshair pointing to the active waypoint", Category.HUD, false);
	}
}
