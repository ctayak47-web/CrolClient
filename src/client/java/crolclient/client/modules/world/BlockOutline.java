package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public final class BlockOutline extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));
	public final NumberSetting fillAlpha = add(new NumberSetting("Fill Alpha", 0.22, 0.05, 0.65, 0.02));
	public final ModeSetting mode = add(new ModeSetting("Mode", "Full", "Corners", "Full", "Pulse", "Fill"));
	public final NumberSetting width = add(new NumberSetting("Width", 0.018, 0.006, 0.05, 0.002));
	public final BooleanSetting pulse = add(new BooleanSetting("Pulse", true));

	public BlockOutline() {
		super("Block Outline", "Neon 3D frame on targeted block", Category.WORLD, false);
	}

	public static BlockOutline instance() {
		return ModuleManager.get(BlockOutline.class);
	}
}
