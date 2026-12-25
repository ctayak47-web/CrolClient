package crolclient.client.modules.render;

import crolclient.client.anim.AnimUtil;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BindSetting;
import crolclient.client.module.setting.NumberSetting;
import org.lwjgl.glfw.GLFW;

public class Zoom extends Module {
	private static Zoom INSTANCE;
	private static boolean holding;
	private static float factor;

	public final BindSetting zoomKey = add(new BindSetting("Key", GLFW.GLFW_KEY_C));
	public final NumberSetting strength = add(new NumberSetting("Strength", 3.0, 1.5, 8.0, 0.25, "x"));
	public final NumberSetting speed = add(new NumberSetting("Smooth Speed", 12.0, 4.0, 25.0, 1.0));

	public Zoom() {
		super("Zoom", "Smooth FOV zoom (keybind + touch toggle)", Category.RENDER);
		INSTANCE = this;
	}

	public static Zoom instance() { return INSTANCE; }

	public static void handleKey(int key, int action) {
		if (INSTANCE == null || !INSTANCE.enabled) return;
		if (key == INSTANCE.zoomKey.key()) {
			if (action == GLFW.GLFW_PRESS) holding = true;
			else if (action == GLFW.GLFW_RELEASE) holding = false;
		}
	}

	public static float modifyFov(float baseFov) {
		if (INSTANCE == null || !INSTANCE.enabled) {
			factor = AnimUtil.approach(factor, 0f, 14f);
		} else {
			factor = AnimUtil.approach(factor, holding ? 1f : 0f, INSTANCE.speed.getFloat());
		}
		if (factor <= 0.001f) return baseFov;
		float targetFov = baseFov / Math.max(1.2f, INSTANCE == null ? 3f : INSTANCE.strength.getFloat());
		return baseFov + (targetFov - baseFov) * factor;
	}
}
