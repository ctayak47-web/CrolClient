package crolclient.client.modules.utility;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.NumberSetting;

public final class LockSlot extends Module {
	public final NumberSetting slot = add(new NumberSetting("Slot", 1, 1, 9, 1));

	public LockSlot() {
		super("Lock Slot", "Prevent accidental drop from hotbar slot", Category.UTILITY, false);
	}

	public static LockSlot instance() {
		return ModuleManager.get(LockSlot.class);
	}

	public boolean isLocked(int hotbarIndex) {
		return enabled && hotbarIndex == (int) slot.get() - 1;
	}
}
