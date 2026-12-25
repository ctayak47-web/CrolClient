package crolclient.client.bind;

import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.modules.hud.CommandBind;
import crolclient.client.modules.hud.KeystrokesHud;
import crolclient.client.modules.render.Zoom;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class BindManager {
	private BindManager() {
	}

	public static void onKey(int key, int action) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.screen != null) {
			return;
		}
		if (action == GLFW.GLFW_PRESS) {
			CommandBind.handleKey(key);
		}
		Zoom.handleKey(key, action);

		for (Module mod : ModuleManager.all()) {
			if (!mod.bind.isBound() || mod.bind.isMouse() || mod.bind.key() != key) {
				continue;
			}
			if (mod.bind.mode() == Bind.Mode.TOGGLE && action == GLFW.GLFW_PRESS) {
				mod.toggle();
			} else if (mod.bind.mode() == Bind.Mode.HOLD) {
				if (action == GLFW.GLFW_PRESS) mod.setEnabled(true);
				else if (action == GLFW.GLFW_RELEASE) mod.setEnabled(false);
			}
		}
	}

	public static void onMouse(int button, int action) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) {
			return;
		}
		if (action == GLFW.GLFW_PRESS) {
			if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) KeystrokesHud.recordLeftClick();
			else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) KeystrokesHud.recordRightClick();
		}
		if (mc.screen != null) {
			return;
		}
		for (Module mod : ModuleManager.all()) {
			if (!mod.bind.isBound() || !mod.bind.isMouse() || mod.bind.key() != button) {
				continue;
			}
			if (mod.bind.mode() == Bind.Mode.TOGGLE && action == GLFW.GLFW_PRESS) {
				mod.toggle();
			} else if (mod.bind.mode() == Bind.Mode.HOLD) {
				if (action == GLFW.GLFW_PRESS) mod.setEnabled(true);
				else if (action == GLFW.GLFW_RELEASE) mod.setEnabled(false);
			}
		}
	}
}
