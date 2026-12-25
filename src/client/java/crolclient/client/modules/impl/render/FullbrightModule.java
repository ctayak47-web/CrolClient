package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.util.Easing;

/** Fullbright: smooth gamma 0-100% by raising the client gamma option, restored on disable. */
public final class FullbrightModule extends Module {
	public final NumberSetting gamma = add(new NumberSetting("Gamma", 80.0, 0.0, 100.0, 1.0));
	private Double original;

	public FullbrightModule() {
		super("Fullbright", "Smooth gamma boost (0-100%)", Category.RENDER);
	}

	@Override
	protected void onEnable() {
		original = null;
		try {
			if (mc.options != null) {
				original = mc.options.gamma().get();
			}
		} catch (Throwable ignored) {
		}
	}

	@Override
	protected void onDisable() {
		try {
			if (mc.options != null && original != null) {
				mc.options.gamma().set(original);
			}
		} catch (Throwable ignored) {
		}
		original = null;
	}

	@Override
	protected void onTick() {
		try {
			if (mc.options == null) {
				return;
			}
			double base = original == null ? 0.5 : original;
			// vanilla gamma slider is 0..1; 100% fullbright pushes far above
			double target = Easing.lerp((float) base, (float) Math.max(10.0, base * 10.0), gamma.getFloat() / 100f) * 1.0;
			mc.options.gamma().set(target);
		} catch (Throwable ignored) {
		}
	}
}
