package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public final class Predictions extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));
	public final NumberSetting width = add(new NumberSetting("Width", 0.04, 0.02, 0.12, 0.01));
	public final ColorSetting hitColor = add(new ColorSetting("Hit Color", 0xFF5C5C));

	public Predictions() {
		super("Predictions", "3D trajectory with block & entity hit marker", Category.RENDER, false);
	}

	public static Predictions instance() {
		return ModuleManager.get(Predictions.class);
	}
}
