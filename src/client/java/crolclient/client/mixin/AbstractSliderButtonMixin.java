package crolclient.client.mixin;

import crolclient.client.gui.CrolWidgets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSliderButton.class)
public abstract class AbstractSliderButtonMixin {
	@Shadow
	protected double value;

	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true, require = 0)
	private void crolclient$customSlider(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (CrolWidgets.renderSlider((AbstractSliderButton) (Object) this, g, this.value)) {
			ci.cancel();
		}
	}
}
