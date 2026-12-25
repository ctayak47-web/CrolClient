package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;

/**
 * SwingAnimations: distinct first-person hand swing styles applied via ItemInHandRendererMixin.
 * Includes classic modes plus Slide, Chop, Stab, and Wave aligned with angelvisuals' HandModule.
 * Reuses a single Quaternionf scratch instance to avoid per-frame allocations.
 */
public final class SwingAnimationsModule extends Module {
	public final ModeSetting mode = add(new ModeSetting(
		"Mode", "Smooth",
		"Smooth", "Slide", "Punch", "Chop", "Stab", "Swipe", "Spin", "Wave", "Bonk", "Exhibition", "Vanilla"
	));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.5, 2.5, 0.05));
	public final NumberSetting strength = add(new NumberSetting("Strength", 1.0, 0.2, 2.0, 0.05));

	private static final Quaternionf Q_SCRATCH = new Quaternionf();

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

	private static void rotX(PoseStack pose, float deg) {
		pose.mulPose(Q_SCRATCH.rotationX((float) Math.toRadians(deg)));
	}

	private static void rotY(PoseStack pose, float deg) {
		pose.mulPose(Q_SCRATCH.rotationY((float) Math.toRadians(deg)));
	}

	private static void rotZ(PoseStack pose, float deg) {
		pose.mulPose(Q_SCRATCH.rotationZ((float) Math.toRadians(deg)));
	}

	private static float easeInOutQuad(float t) {
		return t < 0.5f ? 2.0f * t * t : 1.0f - (float) Math.pow(-2.0f * t + 2.0f, 2.0) * 0.5f;
	}

	public void apply(PoseStack pose, float attackAnim) {
		if (!enabled || mode.is("Vanilla") || pose == null || attackAnim <= 0.001f) {
			return;
		}
		float sp = speed.getFloat();
		float s = strength.getFloat();
		float a = Math.min(1.0f, attackAnim * sp);
		float eased = easeInOutQuad(a);
		float wave = (float) Math.sin(a * Math.PI);
		float sqrtWave = (float) Math.sin(Math.sqrt(a) * Math.PI);

		switch (mode.get()) {
			case "Smooth" -> {
				pose.translate(0.0, -0.10 * wave * s, -0.12 * wave * s);
				rotX(pose, -28.0f * eased * wave * s);
				rotY(pose, -22.0f * sqrtWave * s);
				rotZ(pose, 14.0f * wave * s);
			}
			case "Slide" -> {
				pose.translate(-0.22 * wave * s, -0.06 * sqrtWave * s, -0.16 * wave * s);
				rotX(pose, -24.0f * wave * s);
				rotY(pose, -38.0f * eased * s);
				rotZ(pose, 20.0f * wave * s);
			}
			case "Punch" -> {
				pose.translate(0.0, -0.02 * wave * s, -0.32 * wave * s);
				rotX(pose, -18.0f * wave * s);
				rotZ(pose, 8.0f * wave * s);
			}
			case "Chop" -> {
				pose.translate(0.0, 0.04 * wave * s, -0.18 * sqrtWave * s);
				rotX(pose, -80.0f * wave * s);
				rotZ(pose, -6.0f * wave * s);
			}
			case "Stab" -> {
				pose.translate(0.0, -0.02 * wave * s, -0.48 * wave * s);
				rotX(pose, -12.0f * wave * s);
			}
			case "Swipe" -> {
				pose.translate(-0.16 * sqrtWave * s, -0.04 * wave * s, -0.14 * wave * s);
				rotX(pose, -16.0f * wave * s);
				rotY(pose, -70.0f * sqrtWave * s);
				rotZ(pose, 22.0f * wave * s);
			}
			case "Spin" -> {
				pose.translate(0.0, -0.08 * wave * s, -0.16 * wave * s);
				rotY(pose, 360.0f * eased * Math.min(1.0f, s));
				rotX(pose, -28.0f * wave * s);
			}
			case "Wave" -> {
				float sin2 = (float) Math.sin(a * Math.PI * 2.0);
				pose.translate(0.0, -0.06 * wave * s, -0.10 * wave * s);
				rotZ(pose, 32.0f * sin2 * s);
				rotX(pose, -14.0f * wave * s);
			}
			case "Bonk" -> {
				pose.translate(0.0, 0.06 * wave * s, -0.20 * sqrtWave * s);
				rotX(pose, -72.0f * wave * s);
				rotZ(pose, -12.0f * sqrtWave * s);
			}
			case "Exhibition" -> {
				pose.translate(0.08 * wave * s, -0.12 * sqrtWave * s, -0.15 * wave * s);
				rotX(pose, -42.0f * sqrtWave * s);
				rotY(pose, 34.0f * wave * s);
				rotZ(pose, -26.0f * sqrtWave * s);
			}
			default -> {
			}
		}
	}
}
