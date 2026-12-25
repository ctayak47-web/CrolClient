package crolclient.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import crolclient.client.modules.world.ItemPhysics;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("HEAD"), require = 0)
	private void crolclient$itemPhysics(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState, CallbackInfo ci) {
		ItemPhysics ip = ItemPhysics.instance();
		if (ip == null || !ip.enabled || poseStack == null || state == null) return;
		float spinFactor = ip.spin.getFloat() / 100.0f;
		poseStack.translate(0.0f, 0.025f, 0.0f);
		poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
		if (spinFactor > 0.01f) {
			poseStack.mulPose(Axis.ZP.rotationDegrees((state.ageInTicks * 6.0f * spinFactor) % 360.0f));
		}
	}
}
