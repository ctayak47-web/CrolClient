package crolclient.client.mixin;

import crolclient.client.gui.CrolWidgets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TooltipRenderUtil.class)
public abstract class TooltipRenderUtilMixin {
	@Inject(method = "renderTooltipBackground", at = @At("HEAD"), cancellable = true, require = 0)
	private static void crolclient$customTooltip(GuiGraphics g, int x, int y, int width, int height, @Nullable Identifier style, CallbackInfo ci) {
		if (style == null) {
			CrolWidgets.renderTooltip(g, x, y, width, height);
			ci.cancel();
		}
	}
}
