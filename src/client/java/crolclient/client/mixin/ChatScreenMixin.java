package crolclient.client.mixin;

import crolclient.client.audio.SoundManager;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.impl.hud.CleanChatModule;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * ChatScreenMixin: allows dragging HUD elements directly while chat (T) is open
 * (saving positions to JSON on release) and tap-to-copy chat lines via CleanChat.
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void crol$chatClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		try {
			if (event.button() == 0 && HudManager.editorClick(event.x(), event.y())) {
				SoundManager.click();
				cir.setReturnValue(true);
				return;
			}
			Screen self = (Screen) (Object) this;
			if (event.x() < Math.min(200f, self.width * 0.5f) && event.y() > self.height - 92f) {
				if (CleanChatModule.onChatClick()) {
					cir.setReturnValue(true);
				}
			}
		} catch (Throwable ignored) {
		}
	}

	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true, require = 0)
	private void crol$chatDrag(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
		try {
			if (HudManager.isDragging()) {
				HudManager.editorMove(event.x(), event.y());
				cir.setReturnValue(true);
			}
		} catch (Throwable ignored) {
		}
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true, require = 0)
	private void crol$chatRelease(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
		try {
			if (HudManager.editorRelease()) {
				cir.setReturnValue(true);
			}
		} catch (Throwable ignored) {
		}
	}
}
