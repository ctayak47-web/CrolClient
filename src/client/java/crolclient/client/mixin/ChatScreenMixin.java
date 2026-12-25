package crolclient.client.mixin;

import crolclient.client.hud.HudManager;
import crolclient.client.modules.hud.CleanChat;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
	private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm");

	@Inject(method = "render", at = @At("HEAD"), require = 0)
	private void crolclient$cleanChatBackdrop(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		CleanChat cc = CleanChat.instance();
		if (cc == null || !cc.enabled) return;
		ChatScreen self = (ChatScreen) (Object) this;
		float a = cc.opacity.getFloat();
		float r = cc.radius.getFloat();
		float x = 2f;
		float y = self.height - 16f;
		float w = self.width - 4f;
		SdfRenderer.glass(graphics, x, y, w, 14f, r, CrolDraw.withAlpha(ThemeManager.glassRgb(), a), Math.min(1f, a * 1.4f));
		SdfRenderer.outline(graphics, x, y, w, 14f, r, CrolDraw.withAlpha(0xFFFFFF, 0.14f));
		if (cc.timestamps.isEnabled()) {
			String ts = "[" + LocalTime.now().format(FMT) + "]";
			MsdfText.draw(graphics, ts, self.width - MsdfText.width(ts, 7.6f) - 8f, y + 3.5f, 7.6f, ThemeManager.textSecondary());
		}
	}

	@Inject(method = "render", at = @At("TAIL"), require = 0)
	private void crolclient$renderChatHudEditor(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		HudManager.renderEditorOverlay(graphics, mouseX, mouseY);
	}

	@Inject(method = "removed", at = @At("HEAD"), require = 0)
	private void crolclient$endChatHudDrag(CallbackInfo ci) {
		HudManager.endDrag();
	}
}
