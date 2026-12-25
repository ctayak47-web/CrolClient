package crolclient.client.mixin;

import crolclient.client.gui.CrolWidgets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true, require = 0)
	private void crolclient$customButton(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (CrolWidgets.renderButton((AbstractButton) (Object) this, g)) {
			ci.cancel();
		}
	}
}
