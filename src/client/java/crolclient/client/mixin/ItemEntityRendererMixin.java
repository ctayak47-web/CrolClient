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
		// Lay items flat on the ground without infinite spinning.
		// Apply only a gentle, bounded initial rotation while recently dropped (< 25 ticks),
		// then settle calmly at a deterministic angle.
		poseStack.translate(0.0f, 0.025f, 0.0f);
		poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
		float settle = Math.min(1.0f, state.ageInTicks / 25.0f);
		float yaw = (state.bobOffset * 57.2957795f) % 360.0f;
		if (settle < 1.0f) {
			float spinFactor = ip.spin.getFloat() / 100.0f;
			yaw += (1.0f - settle) * (1.0f - settle) * 180.0f * spinFactor;
		}
		poseStack.mulPose(Axis.ZP.rotationDegrees(yaw));
	}
}
