package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.NumberSetting;

public class AspectRatio extends Module {
	private static AspectRatio INSTANCE;
	public final NumberSetting ratio = add(new NumberSetting("Ratio", 1.78, 1.0, 2.2, 0.02));

	public AspectRatio() {
		super("AspectRatio", "Adjust rendered screen aspect ratio", Category.RENDER);
		INSTANCE = this;
	}

	public static AspectRatio instance() { return INSTANCE; }
}
