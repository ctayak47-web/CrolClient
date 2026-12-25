package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public class Fog extends Module {
	private static Fog INSTANCE;
	public final ColorSetting color = add(new ColorSetting("Fog Color", 0x0E2219));
	public final NumberSetting start = add(new NumberSetting("Start", 4.0, 0.0, 64.0, 1.0));
	public final NumberSetting distance = add(new NumberSetting("End Distance", 72.0, 16.0, 256.0, 4.0));

	public Fog() {
		super("Fog", "Custom atmospheric fog color and distance", Category.WORLD);
		INSTANCE = this;
	}

	public static Fog instance() { return INSTANCE; }
}
