package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;

public final class CameraTweaks extends Module {
	public final NumberSetting hurtTilt = add(new NumberSetting("Hurt Tilt", 0, 0, 100, 5));
	public final NumberSetting bobbing = add(new NumberSetting("View Bobbing", 100, 0, 100, 5));
	public final BooleanSetting customFov = add(new BooleanSetting("Custom FOV", false));
	public final NumberSetting fov = add(new NumberSetting("FOV", 90, 30, 110, 1));
	public final NumberSetting dynamicFov = add(new NumberSetting("Dynamic FOV", 100, 0, 100, 5));

	public CameraTweaks() {
		super("Camera Tweaks", "Hurt tilt, bobbing, and FOV controls", Category.RENDER, false);
	}

	public static CameraTweaks instance() {
		return ModuleManager.get(CameraTweaks.class);
	}

	public double hurtTiltFactor(double vanilla) {
		return enabled ? vanilla * hurtTilt.get() / 100.0 : vanilla;
	}

	public float bobbingFactor(float vanilla) {
		return enabled ? vanilla * bobbing.getFloat() / 100.0f : vanilla;
	}

	public int overrideFov(int vanilla) {
		return enabled && customFov.isEnabled() ? (int) fov.get() : vanilla;
	}

	public float dynamicFovFactor(float vanilla) {
		return enabled ? 1.0f + (vanilla - 1.0f) * dynamicFov.getFloat() / 100.0f : vanilla;
	}
}
