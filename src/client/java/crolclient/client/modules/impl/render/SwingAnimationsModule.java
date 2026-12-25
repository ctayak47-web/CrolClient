package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;

/**
 * SwingAnimations: Smooth / Swipe / Spin / Vanilla applied to the first-person hands pose
 * (ItemInHandRendererMixin) with speed and strength controls.
 */
public final class SwingAnimationsModule extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Smooth", "Smooth", "Swipe", "Spin", "Vanilla"));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.5, 2.5, 0.05));
	public final NumberSetting strength = add(new NumberSetting("Strength", 1.0, 0.2, 2.0, 0.05));

	public SwingAnimationsModule() {
		super("SwingAnimations", "Hand swing animation styles", Category.RENDER);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static SwingAnimationsModule instance() {
		return crolclient.client.modules.ModuleManager.get(SwingAnimationsModule.class);
	}

	public void apply(PoseStack pose, float attackAnim) {
		if (!enabled || mode.is("Vanilla") || pose == null || attackAnim <= 0.001f) {
			return;
		}
		float a = attackAnim;
		float s = strength.getFloat();
		float sp = speed.getFloat();
		float wave = (float) Math.sin(a * Math.PI * sp);
		switch (mode.get()) {
			case "Smooth" -> {
				pose.translate(0.0, -0.045 * wave * s, -0.035 * wave * s);
				pose.mulPose(new Quaternionf().rotationX((float) Math.toRadians(-10.0 * wave * s)));
				pose.mulPose(new Quaternionf().rotationY((float) Math.toRadians(7.0 * wave * s)));
			}
			case "Swipe" -> {
				pose.translate(0.10 * wave * s, -0.03 * wave * s, -0.07 * wave * s);
				pose.mulPose(new Quaternionf().rotationZ((float) Math.toRadians(28.0 * wave * s)));
				pose.mulPose(new Quaternionf().rotationY((float) Math.toRadians(-18.0 * wave * s)));
			}
			case "Spin" -> {
				pose.translate(0.0, -0.05 * wave * s, -0.10 * wave * s);
				pose.mulPose(new Quaternionf().rotationY((float) Math.toRadians(140.0 * a * sp * s)));
				pose.mulPose(new Quaternionf().rotationX((float) Math.toRadians(-25.0 * wave * s)));
			}
			default -> {
			}
		}
	}
}
