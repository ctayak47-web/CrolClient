package crolclient.client.modules.media;

import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ModeSetting;

public final class Playlist extends Module {
	public final BooleanSetting autoNext = add(new BooleanSetting("Auto Next", true));
	public final BooleanSetting shuffle = add(new BooleanSetting("Shuffle", false));
	public final ModeSetting repeat = add(new ModeSetting("Repeat", "All", "Off", "All", "One"));

	private long lastCheckMs;

	public Playlist() {
		super("Playlist", "Queue auto-advance, shuffle & repeat for MediaPlayer", Category.MEDIA, false);
	}

	public static Playlist instance() {
		return ModuleManager.get(Playlist.class);
	}

	@Override
	public void onTick() {
		long now = System.currentTimeMillis();
		if (now - lastCheckMs < 400L) return;
		lastCheckMs = now;
		LocalAudioPlayer.setLoop("One".equalsIgnoreCase(repeat.get()));
		if (autoNext.isEnabled()) {
			LocalAudioPlayer.tickAutoAdvance(shuffle.isEnabled(), repeat.get());
		}
	}
}
