package crolclient.client.modules.utility;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;

public final class StreamerHide extends Module {
	public final BooleanSetting hideCoords = add(new BooleanSetting("Hide Coords", true));
	public final BooleanSetting hideName = add(new BooleanSetting("Hide Name", true));

	public StreamerHide() {
		super("Streamer Hide", "Mask player name and coords in HUD", Category.UTILITY, false);
	}

	public static StreamerHide instance() {
		return ModuleManager.get(StreamerHide.class);
	}

	public static String maskName(String real) {
		StreamerHide sh = instance();
		if (sh != null && sh.enabled && sh.hideName.isEnabled()) return "Player";
		return real;
	}

	public static boolean shouldHideCoords() {
		StreamerHide sh = instance();
		return sh != null && sh.enabled && sh.hideCoords.isEnabled();
	}
}
