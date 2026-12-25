package crolclient.client.util;

public final class Easing {
	private Easing() {
	}

	public static float clamp(float v, float lo, float hi) {
		return v < lo ? lo : (v > hi ? hi : v);
	}

	public static float clamp01(float v) {
		return clamp(v, 0f, 1f);
	}

	public static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	public static float easeOutCubic(float t) {
		float u = 1f - clamp01(t);
		return 1f - u * u * u;
	}

	public static float easeInOutCubic(float t) {
		float x = clamp01(t);
		return x < 0.5f ? 4f * x * x * x : 1f - (float) Math.pow(-2f * x + 2f, 3f) / 2f;
	}

	public static float easeOutQuint(float t) {
		float u = 1f - clamp01(t);
		return 1f - u * u * u * u * u;
	}

	public static float easeOutBack(float t) {
		float x = clamp01(t);
		float c1 = 1.70158f;
		float c3 = c1 + 1f;
		float u = x - 1f;
		return 1f + c3 * u * u * u + c1 * u * u;
	}

	public static float easeOutElastic(float t) {
		float x = clamp01(t);
		if (x <= 0f || x >= 1f) {
			return x;
		}
		return (float) (Math.pow(2f, -10f * x) * Math.sin((x * 10f - 0.75f) * (2f * Math.PI / 3f)) + 1f);
	}

	public static float smoothstep(float edge0, float edge1, float x) {
		float t = clamp01((x - edge0) / (edge1 - edge0));
		return t * t * (3f - 2f * t);
	}
}
