package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.NumberSetting;

public class ViewModel extends Module {
	private static ViewModel INSTANCE;
	public final NumberSetting x = add(new NumberSetting("X", 0.0, -0.8, 0.8, 0.02));
	public final NumberSetting y = add(new NumberSetting("Y", 0.0, -0.8, 0.8, 0.02));
	public final NumberSetting z = add(new NumberSetting("Z", 0.0, -0.8, 0.8, 0.02));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 1.5, 0.05));
	public final NumberSetting rotX = add(new NumberSetting("Rot X", 0.0, -90.0, 90.0, 2.0, "°"));
	public final NumberSetting rotY = add(new NumberSetting("Rot Y", 0.0, -90.0, 90.0, 2.0, "°"));
	public final NumberSetting rotZ = add(new NumberSetting("Rot Z", 0.0, -90.0, 90.0, 2.0, "°"));

	public ViewModel() {
		super("ViewModel", "Adjust position, scale and rotation of held items", Category.RENDER);
		INSTANCE = this;
	}

	public static ViewModel instance() { return INSTANCE; }
}
