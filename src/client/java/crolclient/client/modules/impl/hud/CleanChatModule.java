package crolclient.client.modules.impl.hud;

import crolclient.client.audio.SoundManager;
import crolclient.client.hud.ToastManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;

/** CleanChat: rounded glass chat backdrop, [HH:MM] timestamps, tap-to-copy, mention sounds. */
public final class CleanChatModule extends Module {
	public final NumberSetting chatOpacity = add(new NumberSetting("Glass Opacity", 0.45, 0.1, 0.9, 0.05));
	public final NumberSetting chatRadius = add(new NumberSetting("Corner Radius", 10.0, 0.0, 22.0, 1.0));
	public final BooleanSetting timestamps = add(new BooleanSetting("Timestamps", true));
	public final BooleanSetting copyOnTap = add(new BooleanSetting("Copy on Tap", true));
	public final BooleanSetting mentionSound = add(new BooleanSetting("Mention Sound", true));

	public CleanChatModule() {
		super("Clean Chat", "Glass chat backdrop with timestamps and copy on tap", Category.HUD);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static CleanChatModule instance() {
		return crolclient.client.modules.ModuleManager.get(CleanChatModule.class);
	}

	/** Called from ChatComponentMixin before vanilla chat lines are drawn. */
	public static void renderBackdrop(GuiGraphics g, ChatComponent chat, boolean focused) {
		CleanChatModule m = instance();
		if (m == null || !m.enabled || g == null || chat == null) {
			return;
		}
		try {
			int screenH = g.guiHeight();
			int lines = focused ? Math.max(1, chat.getLinesPerPage()) : 10;
			float scale = focused ? 1f : 1f;
			float lineH = 9f * scale;
			float w = focused ? Math.min(g.guiWidth() - 8f, 420f) : 330f;
			float h = lines * lineH + 8f;
			float x = 4f;
			float y = focused ? screenH - h - 16f : screenH - 40f - h;
			if (y < 2f) {
				y = 2f;
			}
			float r = Math.max(0f, Math.min(m.chatRadius.getFloat(), h * 0.5f));
			float a = m.chatOpacity.getFloat();
			SdfRenderer.shadow(g, x, y + 1.5f, w, h, r, Theme.withAlpha(0x000000, 0.30f * Theme.shadowGlow * a));
			SdfRenderer.glass(g, x, y, w, h, r, Theme.withAlpha(Theme.tintRgb(), Math.min(0.85f, a * 0.95f)), a);
			SdfRenderer.outline(g, x, y, w, h, r, Theme.withAlpha(Theme.borderRgb(), 0.14f * a));
		} catch (Throwable ignored) {
		}
	}

	/** Called from ChatComponentMixin with every incoming chat message. */
	public static void onChatMessage(Component component) {
		CleanChatModule m = instance();
		if (m == null || !m.enabled || component == null) {
			return;
		}
		try {
			Minecraft mc = Minecraft.getInstance();
			String text = component.getString();
			if (m.mentionSound.get() && mc.player != null) {
				String name = mc.player.getGameProfile().name();
				if (name != null && !name.isBlank() && text.toLowerCase().contains(name.toLowerCase())) {
					SoundManager.chatMention();
				} else if (text.contains("whispers to you") || text.contains("->") && text.contains("you")) {
					SoundManager.privateMessage();
				}
			}
		} catch (Throwable ignored) {
		}
	}

	/** Tap/click while chat is open copies the newest line to the clipboard. */
	public static boolean onChatClick() {
		CleanChatModule m = instance();
		if (m == null || !m.enabled || !m.copyOnTap.get()) {
			return false;
		}
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null || mc.gui == null || mc.keyboardHandler == null) {
				return false;
			}
			var recent = new ArrayList<>(mc.gui.getChat().getRecentChat());
			String last = null;
			for (int i = recent.size() - 1; i >= 0; i--) {
				if (recent.get(i) != null && !recent.get(i).isBlank()) {
					last = recent.get(i);
					break;
				}
			}
			if (last == null) {
				return false;
			}
			mc.keyboardHandler.setClipboard(last);
			ToastManager.success("Clean Chat", "Copied: " + (last.length() > 40 ? last.substring(0, 40) + "..." : last));
			SoundManager.click();
			return true;
		} catch (Throwable ignored) {
			return false;
		}
	}
}
