package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class SwingAnimations extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Custom", "Custom", "Smooth", "Classic", "Slide", "Punch", "Chop", "Stab", "Swipe", "Spin", "Wave"));
	public final ModeSetting animType = add(new ModeSetting("Anim Type", "Smooth", "Linear", "Smooth", "EaseOut", "Sin", "Sqrt"));
	public final BooleanSetting multiplyByPower = add(new BooleanSetting("Multiply Power", true));
	public final NumberSetting power = add(new NumberSetting("Power", 5.0, 1.0, 10.0, 0.5));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.3, 2.5, 0.05));
	public final NumberSetting previewSpeed = add(new NumberSetting("Preview Spd", 7.0, 1.0, 10.0, 0.5));

	// Full YouGame-style customizable transforms
	public final NumberSetting translateX = add(new NumberSetting("Translate X", 0.56, -2.0, 2.0, 0.02));
	public final NumberSetting translateY = add(new NumberSetting("Translate Y", -0.52, -2.0, 2.0, 0.02));
	public final NumberSetting translateZ = add(new NumberSetting("Translate Z", -0.72, -2.0, 2.0, 0.02));

	public final NumberSetting rotateX = add(new NumberSetting("Rotate X", 0.0, -180.0, 180.0, 1.0));
	public final NumberSetting rotateY = add(new NumberSetting("Rotate Y", 0.0, -180.0, 180.0, 1.0));
	public final NumberSetting rotateZ = add(new NumberSetting("Rotate Z", 0.0, -180.0, 180.0, 1.0));

	public final NumberSetting animTranslateX = add(new NumberSetting("Anim Tr X", 0.0, -1.5, 1.5, 0.02));
	public final NumberSetting animTranslateY = add(new NumberSetting("Anim Tr Y", -0.10, -1.5, 1.5, 0.02));
	public final NumberSetting animTranslateZ = add(new NumberSetting("Anim Tr Z", -0.25, -1.5, 1.5, 0.02));

	public final NumberSetting animRotateX = add(new NumberSetting("Anim Rot X", -75.0, -360.0, 360.0, 1.0));
	public final NumberSetting animRotateY = add(new NumberSetting("Anim Rot Y", -25.0, -360.0, 360.0, 1.0));
	public final NumberSetting animRotateZ = add(new NumberSetting("Anim Rot Z", 18.0, -360.0, 360.0, 1.0));

	public final NumberSetting scaleX = add(new NumberSetting("Scale X", 1.0, 0.2, 2.5, 0.02));
	public final NumberSetting scaleY = add(new NumberSetting("Scale Y", 1.0, 0.2, 2.5, 0.02));
	public final NumberSetting scaleZ = add(new NumberSetting("Scale Z", 1.0, 0.2, 2.5, 0.02));

	private float previewProgress = 0.0f;
	private boolean previewIncreasing = true;

	public SwingAnimations() {
		super("Swing Animations", "Custom YouGame-style first-person swing editor", Category.RENDER, false);
	}

	public static SwingAnimations instance() {
		return ModuleManager.get(SwingAnimations.class);
	}

	public float effectiveSwing(float originalProgress) {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.screen != null) {
			float speedFactor = 0.02f * Mth.clamp(previewSpeed.getFloat() / 5.0f, 0.2f, 2.0f);
			if (previewIncreasing) {
				previewProgress += speedFactor;
				if (previewProgress >= 1.0f) {
					previewProgress = 1.0f;
					previewIncreasing = false;
				}
			} else {
				previewProgress -= speedFactor;
				if (previewProgress <= 0.0f) {
					previewProgress = 0.0f;
					previewIncreasing = true;
				}
			}
			return previewProgress;
		}
		previewProgress = 0.0f;
		previewIncreasing = true;
		return Math.min(1.0f, Math.max(0.0f, originalProgress * speed.getFloat()));
	}

	public float curvedProgress(float swingProgress) {
		return switch (animType.get()) {
			case "Smooth" -> swingProgress * swingProgress * (3.0f - 2.0f * swingProgress);
			case "EaseOut" -> 1.0f - (1.0f - swingProgress) * (1.0f - swingProgress);
			case "Sin" -> Mth.sin(swingProgress * (float) (Math.PI * 0.5));
			case "Sqrt" -> Mth.sqrt(Math.max(0.0f, swingProgress));
			default -> swingProgress;
		};
	}
}
