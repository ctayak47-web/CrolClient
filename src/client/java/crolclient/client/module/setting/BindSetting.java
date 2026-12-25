package crolclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.lwjgl.glfw.GLFW;

public class BindSetting extends Setting<Integer> {
	public BindSetting(String name, int defaultKey) {
		super(name, defaultKey);
	}

	public int key() { return value; }

	public String label() {
		if (value < 0) return "None";
		String n = GLFW.glfwGetKeyName(value, 0);
		if (n != null && !n.isEmpty()) return n.toUpperCase();
		return switch (value) {
			case GLFW.GLFW_KEY_C -> "C";
			case GLFW.GLFW_KEY_V -> "V";
			case GLFW.GLFW_KEY_Z -> "Z";
			case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
			case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
			default -> "K" + value;
		};
	}

	@Override
	public JsonElement toJson() { return new JsonPrimitive(value); }

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			value = element.getAsInt();
		}
	}
}
