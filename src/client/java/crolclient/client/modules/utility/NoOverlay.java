package crolclient.client.modules.utility;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;

public final class NoOverlay extends Module {
	public final BooleanSetting fire = add(new BooleanSetting("Fire", true));
	public final BooleanSetting water = add(new BooleanSetting("Water", true));
	public final BooleanSetting pumpkin = add(new BooleanSetting("Pumpkin", true));

	public NoOverlay() {
		super("No Overlay", "Hide blocking fire, water, and pumpkin", Category.UTILITY, false);
	}

	public static NoOverlay instance() {
		return ModuleManager.get(NoOverlay.class);
	}
}
