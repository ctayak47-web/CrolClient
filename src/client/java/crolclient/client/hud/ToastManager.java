package crolclient.client.hud;

import crolclient.client.util.Anim;
import crolclient.client.util.Easing;
import java.util.ArrayList;
import java.util.List;

/**
 * Toast queue for the Dynamic Island. Rendered inside the
 * Dynamic Island and by HUD elements: type icon + title + text, fades in/out by deltaTime.
 */
public final class ToastManager {
	public enum Type {
		INFO("\uE002"), SUCCESS("\uE001"), WARN("\uE003"), MUSIC("\uE004"), ERROR("\uE005");

		public final String icon;

		Type(String icon) {
			this.icon = icon;
		}
	}

	public static final class Toast {
		public final Type type;
		public final String title;
		public final String text;
		public final long createdNs;
		public final long ttlNs;
		public final Anim anim = new Anim(0f, 12f);
		public float appear;

		Toast(Type type, String title, String text, long ttlNs) {
			this.type = type;
			this.title = title == null ? "" : title;
			this.text = text == null ? "" : text;
			this.createdNs = System.nanoTime();
			this.ttlNs = ttlNs;
		}

		public float lifeSeconds() {
			return (System.nanoTime() - createdNs) / 1_000_000_000f;
		}

		public float remainingSeconds() {
			return Math.max(0f, ttlNs / 1_000_000_000f - lifeSeconds());
		}

		public float alpha() {
			float in = Easing.easeOutCubic(Easing.clamp01(lifeSeconds() / 0.25f));
			float out = Easing.easeOutCubic(Easing.clamp01(remainingSeconds() / 0.35f));
			return Math.min(in, out);
		}
	}

	private static final List<Toast> TOASTS = new ArrayList<>();
	private static final int MAX = 4;

	private ToastManager() {
	}

	public static void push(Type type, String title, String text) {
		push(type, title, text, 2.8f);
	}

	public static void push(Type type, String title, String text, float seconds) {
		if (TOASTS.size() >= MAX) {
			TOASTS.remove(0);
		}
		TOASTS.add(new Toast(type, title, text, (long) (seconds * 1_000_000_000f)));
	}

	public static void info(String title, String text) {
		push(Type.INFO, title, text);
	}

	public static void success(String title, String text) {
		push(Type.SUCCESS, title, text);
	}

	public static void warn(String title, String text) {
		push(Type.WARN, title, text);
	}

	public static void error(String title, String text) {
		push(Type.ERROR, title, text);
	}

	public static void music(String title, String text) {
		push(Type.MUSIC, title, text, 3.4f);
	}

	public static List<Toast> active() {
		TOASTS.removeIf(t -> t.remainingSeconds() <= 0f);
		return TOASTS;
	}

	public static Toast latest() {
		List<Toast> list = active();
		return list.isEmpty() ? null : list.get(list.size() - 1);
	}

	public static boolean hasActive() {
		return !active().isEmpty();
	}

	public static void clear() {
		TOASTS.clear();
	}
}
