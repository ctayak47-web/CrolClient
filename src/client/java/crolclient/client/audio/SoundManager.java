package crolclient.client.audio;

import crolclient.CrolClientMod;
import crolclient.client.theme.ThemeManager;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

public final class SoundManager {
	public static final SoundEvent STARTUP = event("startup");
	public static final SoundEvent FIRST_LAUNCH = event("first-launch");
	public static final SoundEvent SHUTDOWN = event("shutdown");
	public static final SoundEvent ENABLE = event("enable");
	public static final SoundEvent DISABLE = event("disable");
	public static final SoundEvent SWITCH_LEFT = event("switch-left");
	public static final SoundEvent SWITCH_RIGHT = event("switch-right");
	public static final SoundEvent SETTINGS_OPEN = event("settings-open");
	public static final SoundEvent SETTINGS_CLOSE = event("settings-close");
	public static final SoundEvent CONFIG_SAVE = event("config-save");
	public static final SoundEvent CONFIG_LOAD = event("config-load");
	public static final SoundEvent ARMOR_ALERT = event("armor-alert");
	public static final SoundEvent TOTEM_POP = event("totem-pop");
	public static final SoundEvent CRYSTAL_KILL = event("crystal-kill");
	public static final SoundEvent FOUND_STASH = event("found-stash");
	public static final SoundEvent CHAT_MENTION = event("chat-mention");
	public static final SoundEvent PRIVATE_MESSAGE = event("private-message");
	public static final SoundEvent LAG = event("lag");
	public static final SoundEvent LAG_BACK = event("lag-back");
	public static final SoundEvent NO_SETTINGS = event("no-settings");
	public static final SoundEvent RANGE_IN = event("range-in");
	public static final SoundEvent RANGE_OUT = event("range-out");

	public static final SoundEvent[] KILLS = {
		event("kill1"), event("kill2"), event("kill3"),
		event("kill4"), event("kill5"), event("kill6")
	};

	private static boolean startupPlayed;

	private SoundManager() {
	}

	private static SoundEvent event(String name) {
		return SoundEvent.createVariableRangeEvent(CrolClientMod.id(name));
	}

	public static void play(SoundEvent event) {
		play(event, 1.0f);
	}

	public static void play(SoundEvent event, float pitch) {
		if (!ThemeManager.uiSounds() || event == null) {
			return;
		}
		float vol = ThemeManager.uiSoundVolume();
		if (vol <= 0.005f) {
			return;
		}
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc != null && mc.getSoundManager() != null) {
				mc.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, vol));
			}
		} catch (Throwable ignored) {
		}
	}

	public static void playRandomKill() {
		int idx = ThreadLocalRandom.current().nextInt(KILLS.length);
		play(KILLS[idx], 1.0f);
	}

	public static void playTotemPop() {
		play(TOTEM_POP, 1.0f);
	}

	public static void playStartupOnce() {
		if (startupPlayed) {
			return;
		}
		startupPlayed = true;
		play(STARTUP, 1.0f);
	}
}
