package crolclient.client.modules.impl.world;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.theme.Theme;

/** Fog: theme or custom color with density/distance tied to render distance (FogRendererMixin). */
public final class FogModule extends Module {
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Fog Color", 0x1F4A37), () -> !useTheme.get());
	public final BooleanSetting scaleToRenderDistance = add(new BooleanSetting("Follow Render Dist", true));
	public final NumberSetting density = add(new NumberSetting("Density", 0.65, 0.1, 1.0, 0.05));
	public final NumberSetting start = add(new NumberSetting("Start", 6.0, 0.0, 200.0, 1.0));
	public final NumberSetting end = add(new NumberSetting("End", 48.0, 8.0, 512.0, 4.0));
	public final NumberSetting softness = add(new NumberSetting("Softness", 0.6, 0.0, 1.0, 0.05));

	public FogModule() {
		super("Fog", "Custom fog color, density and distance", Category.WORLD);
	}

	public static FogModule instance() {
		return ModuleManager.get(FogModule.class);
	}

	public boolean isFogEnabled() {
		return enabled;
	}

	public int fogRgb() {
		if (useTheme.get()) {
			int a = Theme.accentStart();
			int b = Theme.accentEnd();
			return Theme.mix(a, b, 0.25f);
		}
		return color.getRgb();
	}

	public float softness() {
		return softness.getFloat();
	}
}
