package crolclient.client.util;

import org.lwjgl.glfw.GLFW;

/** Counts left/right clicks per second for the Keystrokes HUD. */
public final class CpsTracker {
	private static final long[] LEFT = new long[32];
	private static final long[] RIGHT = new long[32];
	private static int leftIdx;
	private static int rightIdx;

	private CpsTracker() {
	}

	public static void onMouseButton(int button, int action) {
		if (action != GLFW.GLFW_PRESS) {
			return;
		}
		long now = System.currentTimeMillis();
		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			LEFT[leftIdx++ % LEFT.length] = now;
		} else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			RIGHT[rightIdx++ % RIGHT.length] = now;
		}
	}

	private static int count(long[] arr, int idx, long now) {
		int c = 0;
		int n = Math.min(idx, arr.length);
		for (int i = 0; i < n; i++) {
			if (now - arr[i] <= 1000L) {
				c++;
			}
		}
		return c;
	}

	public static int leftCps() {
		return count(LEFT, leftIdx, System.currentTimeMillis());
	}

	public static int rightCps() {
		return count(RIGHT, rightIdx, System.currentTimeMillis());
	}
}
