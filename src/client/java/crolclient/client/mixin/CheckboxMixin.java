package crolclient.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import crolclient.client.gui.CrolWidgets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Checkbox.class)
public abstract class CheckboxMixin {
	@Shadow
	private boolean selected;

	@WrapWithCondition(
		method = "renderWidget",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"
		),
		require = 0
	)
	private boolean crolclient$customCheckbox(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height, int color) {
		return !CrolWidgets.renderCheckbox((Checkbox) (Object) this, g, this.selected, x, y, width);
	}
}
