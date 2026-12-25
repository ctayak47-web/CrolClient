package crolclient.client;

import crolclient.client.audio.SoundManager;
import crolclient.client.config.ConfigManager;
import crolclient.client.gui.ClickGuiScreen;
import crolclient.client.hud.HudManager;
import crolclient.client.hud.ToastManager;
import crolclient.client.media.MediaManager;
import crolclient.client.modules.ModuleManager;
import crolclient.client.render.GuiBlur;
import crolclient.client.render.WorldFx;
import crolclient.client.render.sdf.SdfPipelines;
import crolclient.client.render.ttf.TtfFonts;
import crolclient.client.util.Ids;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class CrolClientClient implements ClientModInitializer {
	public static KeyMapping openGuiKey;

	@Override
	public void onInitializeClient() {
		SdfPipelines.init();
		GuiBlur.init();
		MediaManager.init();
		ModuleManager.init();
		HudManager.init();
		ConfigManager.init();

		try {
			openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.crolclient.open_gui",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				KeyMapping.Category.register(Ids.id("main"))
			));
		} catch (Throwable ignored) {
			openGuiKey = null;
		}

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (openGuiKey != null) {
				while (openGuiKey.consumeClick()) {
					if (mc.screen == null && mc.player != null) {
						mc.setScreen(new ClickGuiScreen());
						SoundManager.settingsOpen();
					}
				}
			}
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			try {
				ConfigManager.saveIfDirty();
			} catch (Throwable ignored) {
			}
			try {
				TtfFonts.flushAll();
			} catch (Throwable ignored) {
			}
			WorldFx.clear();
			ToastManager.clear();
			SoundManager.shutdown();
		});
	}
}
