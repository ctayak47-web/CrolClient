package crolclient.client.mixin;

import crolclient.client.render.GuiBlur;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flushes the Kawase blur chain before the GUI is drawn so glass panels sample the blurred frame. */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void crol$blur(GpuBufferSlice fogBuffer, CallbackInfo ci) {
		GuiBlur.flush();
	}
}
