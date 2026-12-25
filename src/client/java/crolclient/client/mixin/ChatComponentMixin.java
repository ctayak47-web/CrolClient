package crolclient.client.mixin;

import crolclient.client.modules.impl.hud.CleanChatModule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CleanChat: glass backdrop behind vanilla chat lines + mention sound hook. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIIZZ)V", at = @At("HEAD"))
	private void crol$renderBackdrop(GuiGraphics graphics, net.minecraft.client.gui.Font font, int mouseX, int mouseY, int tickCount, boolean focused, boolean something, CallbackInfo ci) {
		CleanChatModule.renderBackdrop(graphics, (ChatComponent) (Object) this, focused);
	}

	@Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"))
	private void crol$addMessage(Component component, CallbackInfo ci) {
		CleanChatModule.onChatMessage(component);
	}
}
