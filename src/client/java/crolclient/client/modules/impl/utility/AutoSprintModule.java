package crolclient.client.modules.impl.utility;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;

/**
 * AutoSprint: simple toggle-sprint QoL (automatically sprints when moving forward,
 * not sneaking, not colliding, and with sufficient food level).
 */
public final class AutoSprintModule extends Module {
	public AutoSprintModule() {
		super("AutoSprint", "Toggle sprint when moving forward", Category.UTILITY);
	}

	public static AutoSprintModule instance() {
		return ModuleManager.get(AutoSprintModule.class);
	}

	@Override
	protected void onTick() {
		if (mc.player == null || mc.options == null) {
			return;
		}
		boolean forward = mc.options.keyUp.isDown();
		boolean canSprint = forward && !mc.player.isShiftKeyDown() && !mc.player.horizontalCollision
			&& (mc.player.isCreative() || mc.player.getFoodData().getFoodLevel() > 6);
		if (canSprint) {
			mc.player.setSprinting(true);
		}
	}
}
