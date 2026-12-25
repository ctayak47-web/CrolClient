package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.NumberSetting;

public final class ItemPhysics extends Module {
	public final NumberSetting spin = add(new NumberSetting("Spin", 100, 0, 200, 10));

	public ItemPhysics() {
		super("Item Physics", "Flat lying and tumbling dropped items", Category.WORLD, false);
	}

	public static ItemPhysics instance() {
		return ModuleManager.get(ItemPhysics.class);
	}
}
