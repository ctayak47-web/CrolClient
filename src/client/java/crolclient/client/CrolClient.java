package crolclient.client;

import com.mojang.blaze3d.platform.InputConstants;
import crolclient.CrolClientMod;
import crolclient.client.config.ConfigManager;
import crolclient.client.gui.ClickGuiScreen;
import crolclient.client.gui.CrolMusicScreen;
import crolclient.client.gui.HudEditorScreen;
import crolclient.client.hud.HudManager;
import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.module.ModuleManager;
import crolclient.client.render.GuiBlur;
import crolclient.client.render.sdf.SdfPipelines;
import crolclient.client.render.world.CrolRenderTypes;
import crolclient.client.render.world.WorldRender3D;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

public class CrolClient implements ClientModInitializer {
	private static KeyMapping openGuiKey;
	private static KeyMapping hudEditorKey;
	private static KeyMapping openMusicKey;

	@Override
	public void onInitializeClient() {
		SdfPipelines.init();
		CrolRenderTypes.init();
		WorldRenderEvents.AFTER_ENTITIES.register(WorldRender3D::renderWorld);
		GuiBlur.init();
		HudManager.init();
		ModuleManager.init();
		ConfigManager.init();
		LocalAudioPlayer.init();

		KeyMapping.Category cat = KeyMapping.Category.register(CrolClientMod.id("main"));
		openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.crolclient.open_gui",
			InputConstants.KEY_RSHIFT,
			cat
		));
		hudEditorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.crolclient.hud_editor",
			InputConstants.UNKNOWN.getValue(),
			cat
		));
		openMusicKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.crolclient.open_music",
			InputConstants.KEY_M,
			cat
		));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc == null) return;
			while (openGuiKey.consumeClick()) {
				if (mc.screen == null) {
					mc.setScreen(new ClickGuiScreen());
				}
			}
			while (hudEditorKey.consumeClick()) {
				if (mc.screen == null) {
					mc.setScreen(new HudEditorScreen(null));
				}
			}
			while (openMusicKey.consumeClick()) {
				if (mc.screen == null) {
					mc.setScreen(new CrolMusicScreen(null));
				}
			}
			ModuleManager.tickAll();
			ConfigManager.tickAutoSave();
		});
	}
}
