package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class SwingAnimations extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Swipe", "Smooth", "Classic", "Slide", "Punch", "Chop", "Stab", "Swipe", "Spin", "Wave"));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.3, 2.5, 0.05));
	public final NumberSetting power = add(new NumberSetting("Power", 1.0, 0.2, 2.0, 0.05));

	public SwingAnimations() {
		super("Swing Animations", "Custom first-person attack swing curves", Category.RENDER, false);
	}

	public static SwingAnimations instance() {
		return ModuleManager.get(SwingAnimations.class);
	}
}
