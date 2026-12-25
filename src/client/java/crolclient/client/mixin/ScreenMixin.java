package crolclient.client.mixin;

import crolclient.client.theme.BackgroundManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
	@Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true, require = 0)
	private void crolclient$customBackground(GuiGraphics g, float partialTick, CallbackInfo ci) {
		Screen screen = (Screen) (Object) this;
		BackgroundManager.renderBackground(g, screen.width, screen.height);
		ci.cancel();
	}
}
