package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;

public class TotemEffect extends Module {
	private static TotemEffect INSTANCE;
	public final NumberSetting scale = add(new NumberSetting("Scale", 0.75, 0.25, 1.25, 0.05));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.75, 0.15, 1.0, 0.05));
	public final ColorSetting color = add(new ColorSetting("Particle Color", 0x5CC28C));

	public TotemEffect() {
		super("TotemEffect", "Scaled totem animation & theme particles", Category.RENDER);
		INSTANCE = this;
	}

	public static TotemEffect instance() { return INSTANCE; }
}
