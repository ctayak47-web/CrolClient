package crolclient.client.bind;

import org.lwjgl.glfw.GLFW;

public final class Bind {
	public enum Mode {
		TOGGLE, HOLD
	}

	private int key = -1;
	private boolean mouse;
	private Mode mode = Mode.TOGGLE;

	public int key() { return key; }
	public boolean isMouse() { return mouse; }
	public Mode mode() { return mode; }

	public boolean isBound() { return key >= 0; }

	public void setKey(int key) {
		this.key = key;
		this.mouse = false;
	}

	public void setMouse(int button) {
		this.key = button;
		this.mouse = true;
	}

	public void clear() {
		this.key = -1;
		this.mouse = false;
	}

	public void setMode(Mode mode) {
		this.mode = mode == null ? Mode.TOGGLE : mode;
	}

	public String label() {
		if (!isBound()) return "None";
		if (mouse) {
			return switch (key) {
				case GLFW.GLFW_MOUSE_BUTTON_LEFT -> "LMB";
				case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> "RMB";
				case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> "MMB";
				default -> "M" + (key + 1);
			};
		}
		String name = GLFW.glfwGetKeyName(key, 0);
		if (name != null && !name.isEmpty()) {
			return name.toUpperCase();
		}
		return switch (key) {
			case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
			case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
			case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
			case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
			case GLFW.GLFW_KEY_SPACE -> "SPACE";
			case GLFW.GLFW_KEY_TAB -> "TAB";
			case GLFW.GLFW_KEY_ESCAPE -> "ESC";
			default -> "K" + key;
		};
	}
}
