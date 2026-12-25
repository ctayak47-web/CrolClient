package crolclient.client.modules.impl.world;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;

/** TimeChanger: Day / Sunset / Midnight / slider 0..24000 (client world time). */
public final class TimeChangerModule extends Module {
	public final ModeSetting mode = add(new ModeSetting("Time", "Day", "Day", "Sunset", "Midnight", "Slider"));
	public final NumberSetting slider = add(new NumberSetting("Slider", 6000.0, 0.0, 24000.0, 100.0), () -> mode.is("Slider"));

	public TimeChangerModule() {
		super("TimeChanger", "Change the client-side world time", Category.WORLD);
	}

	public static TimeChangerModule instance() {
		return ModuleManager.get(TimeChangerModule.class);
	}

	public boolean isTimeEnabled() {
		return enabled;
	}

	public long dayTimeTicks() {
		return switch (mode.get()) {
			case "Day" -> 6000L;
			case "Sunset" -> 12500L;
			case "Midnight" -> 18000L;
			default -> Math.round(slider.get()) % 24000L;
		};
	}

	@Override
	protected void onTick() {
		if (mc.level != null && enabled) {
			try {
				mc.level.getLevelData().setDayTime(dayTimeTicks());
			} catch (Throwable ignored) {
			}
		}
	}
}
