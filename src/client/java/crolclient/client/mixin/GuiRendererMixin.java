package crolclient.client.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import crolclient.client.render.GuiBlur;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
	@Inject(method = "render", at = @At("HEAD"), require = 0)
	private void crolclient$flushBlur(GpuBufferSlice fogBuffer, CallbackInfo ci) {
		GuiBlur.flush();
	}
}
