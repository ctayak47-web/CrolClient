package crolclient.client.modules.hud;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;

public class CleanChat extends Module {
	private static CleanChat INSTANCE;
	public final BooleanSetting timestamps = add(new BooleanSetting("Timestamps [HH:MM]", true));
	public final BooleanSetting copyOnClick = add(new BooleanSetting("Copy on Click", true));
	public final NumberSetting opacity = add(new NumberSetting("Glass Opacity", 0.42, 0.10, 0.80, 0.05));
	public final NumberSetting radius = add(new NumberSetting("Corner Radius", 10.0, 4.0, 20.0, 1.0, "px"));

	public CleanChat() {
		super("CleanChat", "Rounded glass chat backdrop, timestamps and copy", Category.HUD);
		INSTANCE = this;
	}

	@Override protected boolean defaultEnabled() { return true; }
	public static CleanChat instance() { return INSTANCE; }
}
