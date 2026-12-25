package crolclient.client.modules.impl.media;

import crolclient.client.audio.SoundManager;
import crolclient.client.hud.ToastManager;
import crolclient.client.media.MediaManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.modules.setting.StringSetting;

/**
 * Media module: local music folder + Spotify quick mode (artist/title -> LRCLIB lyrics ->
 * Play/Pause/Restart/-1s/+1s timer) and the Sky Lyrics subtitles settings.
 */
public final class MediaModule extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Local Files", "Local Files", "Spotify Quick"));
	public final StringSetting artist = add(new StringSetting("Artist", "", 48), () -> mode.is("Spotify Quick"));
	public final StringSetting track = add(new StringSetting("Track", "", 64), () -> mode.is("Spotify Quick"));
	public final NumberSetting duration = add(new NumberSetting("Track Length", 240.0, 30.0, 600.0, 5.0), () -> mode.is("Spotify Quick"));
	public final BooleanSetting skyLyrics = add(new BooleanSetting("Sky Lyrics", true));
	public final NumberSetting skySize = add(new NumberSetting("Sky Size", 26.0, 10.0, 60.0, 1.0), () -> skyLyrics.get());
	public final NumberSetting skyHeight = add(new NumberSetting("Sky Height", 0.24, 0.05, 0.6, 0.01), () -> skyLyrics.get());
	public final NumberSetting skyDistance = add(new NumberSetting("Sky Distance", 1.0, 0.5, 2.5, 0.05), () -> skyLyrics.get());
	public final NumberSetting skyGlow = add(new NumberSetting("Sky Glow", 0.6, 0.0, 1.0, 0.05), () -> skyLyrics.get());
	public final ColorSetting skyColor = add(new ColorSetting("Sky Color", 0xF2F5F3), () -> skyLyrics.get());

	public MediaModule() {
		super("Media & Sky Lyrics", "Local music, Spotify quick subtitles and Sky Lyrics", Category.MUSIC);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	@Override
	protected void onEnable() {
		MediaManager.init();
		syncMode();
	}

	public static MediaModule instance() {
		return ModuleManager.get(MediaModule.class);
	}

	public void syncMode() {
		MediaManager.setMode(mode.is("Spotify Quick") ? MediaManager.Mode.SPOTIFY : MediaManager.Mode.LOCAL);
	}

	@Override
	protected void onTick() {
		syncMode();
		if (mode.is("Spotify Quick") && MediaManager.duration() != duration.getFloat() && MediaManager.position() == 0) {
			MediaManager.setQuickDuration(duration.getFloat());
		}
	}

	// ---- actions used by the MEDIA tab buttons in ClickGuiScreen ----
	public void applySpotify() {
		syncMode();
		MediaManager.startQuick(artist.get(), track.get(), duration.getFloat());
		SoundManager.configLoad();
	}

	public void togglePlay() {
		syncMode();
		MediaManager.toggle();
		SoundManager.click();
	}

	public void nextTrack() {
		syncMode();
		MediaManager.next();
		SoundManager.switchRight();
	}

	public void prevTrack() {
		syncMode();
		MediaManager.prev();
		SoundManager.switchLeft();
	}

	public void restartTrack() {
		MediaManager.restart();
		SoundManager.click();
	}

	public void minusOne() {
		MediaManager.addSeconds(-1.0);
		SoundManager.click();
	}

	public void plusOne() {
		MediaManager.addSeconds(1.0);
		SoundManager.click();
	}

	public void refreshLocal() {
		MediaManager.refreshLocal();
		int n = MediaManager.audio().tracks().size();
		ToastManager.info("Local Music", n + " track(s) in config/crolclient/music");
	}
}
