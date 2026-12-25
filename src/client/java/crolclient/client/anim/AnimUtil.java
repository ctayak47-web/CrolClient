package crolclient.client.anim;

import crolclient.client.theme.ThemeManager;

public final class AnimUtil {
	private static long lastNanos = System.nanoTime();
	private static float dt = 0.016f;

	private AnimUtil() {
	}

	public static void tickFrame() {
		long now = System.nanoTime();
		float raw = (now - lastNanos) * 1.0e-9f;
		lastNanos = now;
		dt = Math.max(0.002f, Math.min(0.05f, raw));
	}

	public static float deltaTime() {
		return dt;
	}

	public static float approach(float current, float target, float speed) {
		float scaledSpeed = speed * ThemeManager.animationSpeed();
		float factor = 1.0f - (float) Math.exp(-scaledSpeed * dt);
		float next = current + (target - current) * factor;
		return Math.abs(target - next) < 0.0005f ? target : next;
	}

	public static float easeOutCubic(float t) {
		t = Math.max(0f, Math.min(1f, t));
		float inv = 1f - t;
		return 1f - inv * inv * inv;
	}

	public static float easeOutBack(float t) {
		t = Math.max(0f, Math.min(1f, t));
		float c1 = 1.70158f;
		float c3 = c1 + 1f;
		return 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2);
	}

	public static float clamp01(float v) {
		return Math.max(0f, Math.min(1f, v));
	}
}
