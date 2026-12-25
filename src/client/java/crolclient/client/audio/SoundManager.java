package crolclient.client.audio;

import crolclient.client.theme.Theme;
import crolclient.client.util.Ids;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

/** Plays CrolClient UI sounds (assets/crolclient/sounds + sounds.json). Never throws into the game. */
public final class SoundManager {
	private SoundManager() {
	}

	public static void play(String name) {
		play(name, 1f, 1f, 1f);
	}

	public static void play(String name, float volumeMul, float pitch, float uiVolumeMul) {
		if (!Theme.soundsEnabled) {
			return;
		}
		float vol = Theme.soundVolume * uiVolumeMul * volumeMul;
		if (vol <= 0.01f) {
			return;
		}
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc == null || mc.getSoundManager() == null) {
				return;
			}
			SoundEvent event = SoundEvent.createVariableRangeEvent(Ids.id(name));
			mc.getSoundManager().play(SimpleSoundInstance.forUI(event, vol, pitch));
		} catch (Throwable ignored) {
		}
	}

	public static void startup() {
		play("startup");
	}

	public static void shutdown() {
		play("shutdown");
	}

	public static void firstLaunch() {
		play("first-launch");
	}

	public static void enable() {
		play("enable", 0.9f, 1.0f, 1f);
	}

	public static void disable() {
		play("disable", 0.9f, 1.0f, 1f);
	}

	public static void click() {
		play("switch-right", 0.55f, 1.0f, 1f);
	}

	public static void switchLeft() {
		play("switch-left", 0.8f, 1.0f, 1f);
	}

	public static void switchRight() {
		play("switch-right", 0.8f, 1.0f, 1f);
	}

	public static void settingsOpen() {
		play("settings-open");
	}

	public static void settingsClose() {
		play("settings-close");
	}

	public static void configLoad() {
		play("config-load");
	}

	public static void configSave() {
		play("config-save");
	}

	public static void armorAlert() {
		play("armor-alert");
	}

	public static void totemPop() {
		play("totem-pop");
	}

	public static void kill() {
		play("kill" + ThreadLocalRandom.current().nextInt(1, 7), 0.9f, 1.0f, 1f);
	}

	public static void chatMention() {
		play("chat-mention");
	}

	public static void privateMessage() {
		play("private-message");
	}

	public static void lag() {
		play("lag");
	}

	public static void lagBack() {
		play("lag-back");
	}

	public static void noSettings() {
		play("no-settings");
	}

	public static void rangeIn() {
		play("range-in");
	}

	public static void rangeOut() {
		play("range-out");
	}
}
