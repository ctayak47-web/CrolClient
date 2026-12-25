package crolclient.client.anim;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Clean rewrite of Toast notification queue inspired by Phobia's Toast.
 */
public final class ToastManager {
	public enum Type {
		INFO, ENABLE, DISABLE, MEDIA, CONFIG, WARNING
	}

	public record Toast(Type type, String title, String detail, long createdAtMs, long durationMs) {
		public boolean expired(long now) {
			return now - createdAtMs >= durationMs;
		}
	}

	private static final Deque<Toast> QUEUE = new ArrayDeque<>();
	private static Toast active;

	private ToastManager() {
	}

	public static void show(Type type, String title, String detail) {
		show(type, title, detail, 2400L);
	}

	public static void show(Type type, String title, String detail, long durationMs) {
		synchronized (QUEUE) {
			if (QUEUE.size() > 6) {
				QUEUE.pollFirst();
			}
			QUEUE.offerLast(new Toast(type, title, detail, System.currentTimeMillis(), Math.max(800L, durationMs)));
		}
	}

	public static Toast current() {
		long now = System.currentTimeMillis();
		synchronized (QUEUE) {
			if (active != null && active.expired(now)) {
				active = null;
			}
			if (active == null && !QUEUE.isEmpty()) {
				Toast next = QUEUE.pollFirst();
				active = new Toast(next.type(), next.title(), next.detail(), now, next.durationMs());
			}
			return active;
		}
	}
}
