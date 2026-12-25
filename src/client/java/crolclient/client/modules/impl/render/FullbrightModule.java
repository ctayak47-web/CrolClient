package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.util.Easing;
import net.minecraft.world.effect.MobEffects;

/**
 * Fullbright: smooth gamma boost (0-100%) applied directly inside LightTextureMixin
 * so it bypasses MC 1.21.11 OptionInstance [0..1] clamping while respecting Blindness/Darkness.
 */
public final class FullbrightModule extends Module {
	private static final float MAX_GAMMA = 12.0f;

	public final NumberSetting gamma = add(new NumberSetting("Gamma", 100.0, 10.0, 100.0, 5.0));
	private float currentLevel = 0.0f;
	private long lastNs = 0L;

	public FullbrightModule() {
		super("Fullbright", "Smooth gamma boost bypassing [0..1] clamp", Category.RENDER);
	}

	public static FullbrightModule instance() {
		return ModuleManager.get(FullbrightModule.class);
	}

	public float adjustGamma(float vanilla) {
		long now = System.nanoTime();
		float dt = lastNs == 0L ? 0.016f : Math.min(0.1f, (now - lastNs) * 1.0e-9f);
		lastNs = now;

		boolean blocked = mc.player != null
			&& (mc.player.hasEffect(MobEffects.BLINDNESS) || mc.player.hasEffect(MobEffects.DARKNESS));
		float target = (enabled && !blocked) ? Math.clamp(gamma.getFloat() / 100.0f, 0.0f, 1.0f) : 0.0f;
		float step = Math.min(1.0f, dt * 6.0f);
		currentLevel = Easing.lerp(currentLevel, target, step);

		if (currentLevel <= 0.001f) {
			return vanilla;
		}
		return vanilla + (Math.max(vanilla, MAX_GAMMA) - vanilla) * currentLevel;
	}
}
