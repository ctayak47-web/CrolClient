package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.NumberSetting;

public class Fullbright extends Module {
	private static Fullbright INSTANCE;
	public final NumberSetting gamma = add(new NumberSetting("Gamma", 1.0, 0.0, 1.0, 0.05));

	public Fullbright() {
		super("Fullbright", "Smooth gamma brightness boost", Category.RENDER);
		INSTANCE = this;
	}

	public static Fullbright instance() { return INSTANCE; }
}
