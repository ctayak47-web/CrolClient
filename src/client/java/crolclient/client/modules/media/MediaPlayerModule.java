package crolclient.client.modules.media;

import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;

public class MediaPlayerModule extends Module {
	private static MediaPlayerModule INSTANCE;
	public final BooleanSetting loop = add(new BooleanSetting("Loop", false));
	public final NumberSetting volume = add(new NumberSetting("Volume", 0.70, 0.0, 1.0, 0.05));

	public MediaPlayerModule() {
		super("MediaPlayer", "Local audio & LRCLIB synced lyrics settings", Category.MEDIA);
		INSTANCE = this;
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	@Override
	public void onTick() {
		LocalAudioPlayer.setLoop(loop.isEnabled());
		LocalAudioPlayer.setVolume(volume.getFloat());
	}

	public static MediaPlayerModule instance() { return INSTANCE; }
}
