package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;

public class TimeChanger extends Module {
	private static TimeChanger INSTANCE;
	public final ModeSetting preset = add(new ModeSetting("Preset", "Sunset", "Day", "Sunset", "Midnight", "Custom"));
	public final NumberSetting customTicks = add(new NumberSetting("Ticks", 13000.0, 0.0, 24000.0, 250.0));

	public TimeChanger() {
		super("TimeChanger", "Override client world time of day", Category.WORLD);
		INSTANCE = this;
	}

	public static TimeChanger instance() { return INSTANCE; }

	public long dayTimeTicks() {
		return switch (preset.get()) {
			case "Day" -> 6000L;
			case "Sunset" -> 13000L;
			case "Midnight" -> 18000L;
			default -> Math.round(customTicks.get());
		};
	}
}
