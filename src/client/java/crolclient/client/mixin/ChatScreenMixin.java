package crolclient.client.mixin;

import crolclient.client.modules.impl.hud.CleanChatModule;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CleanChat: tap/click on the chat area copies the newest line. */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void crol$chatClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		try {
			Screen self = (Screen) (Object) this;
			if (event.x() < Math.min(200f, self.width * 0.5f) && event.y() > self.height - 92f) {
				if (CleanChatModule.onChatClick()) {
					cir.setReturnValue(true);
				}
			}
		} catch (Throwable ignored) {
		}
	}
}
