package crolclient.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import crolclient.client.modules.cosmetics.ItemSkins;
import crolclient.client.modules.render.SwingAnimations;
import crolclient.client.modules.render.ViewModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	private static final float[] CROL_SWING = new float[2];

	@ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
	private float crolclient$captureSwing(float swingProgress, AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand) {
		CROL_SWING[hand.ordinal()] = swingProgress;
		SwingAnimations sw = SwingAnimations.instance();
		if (sw == null || !sw.enabled) return swingProgress;
		String style = sw.style.get();
		if ("Smooth".equals(style)) {
			return swingProgress < 0.5f
				? 2.0f * swingProgress * swingProgress
				: 1.0f - (float) Math.pow(-2.0f * swingProgress + 2.0f, 2.0) / 2.0f;
		}
		if ("Classic".equals(style)) {
			return swingProgress;
		}
		return 0.0f;
	}

	@Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER), require = 0)
	private void crolclient$applyTransform(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swingProgress, ItemStack stack, float equippedProgress, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (poseStack == null || player == null) return;
		boolean mainHand = hand == InteractionHand.MAIN_HAND;
		HumanoidArm arm = mainHand ? player.getMainArm() : player.getMainArm().getOpposite();
		float side = arm == HumanoidArm.RIGHT ? 1.0f : -1.0f;

		ViewModel vm = ViewModel.instance();
		if (vm != null && vm.enabled) {
			poseStack.translate(side * vm.x.getFloat(), vm.y.getFloat(), vm.z.getFloat());
			float s = vm.scale.getFloat();
			poseStack.scale(s, s, s);
			poseStack.mulPose(Axis.XP.rotationDegrees(vm.rotX.getFloat()));
			poseStack.mulPose(Axis.YP.rotationDegrees(side * vm.rotY.getFloat()));
			poseStack.mulPose(Axis.ZP.rotationDegrees(side * vm.rotZ.getFloat()));
		}

		SwingAnimations sw = SwingAnimations.instance();
		if (sw == null || !sw.enabled || !mainHand) return;

		String style = sw.style.get();
		if ("Custom".equals(style)) {
			float raw = sw.effectiveSwing(CROL_SWING[hand.ordinal()]);
			float anim = sw.curvedProgress(raw);
			float pwrMul = sw.multiplyByPower.isEnabled() ? (sw.power.getFloat() / 10.0f) : 1.0f;
			float sr = Mth.sin(anim * (float) Math.PI);

			float tx = (sw.translateX.getFloat() - 0.56f) * side + sw.animTranslateX.getFloat() * sr * pwrMul * side;
			float ty = (sw.translateY.getFloat() + 0.52f) + sw.animTranslateY.getFloat() * sr * pwrMul;
			float tz = (sw.translateZ.getFloat() + 0.72f) + sw.animTranslateZ.getFloat() * sr * pwrMul;
			poseStack.translate(tx, ty, tz);
			poseStack.scale(sw.scaleX.getFloat(), sw.scaleY.getFloat(), sw.scaleZ.getFloat());

			float rx = sw.rotateX.getFloat() + sw.animRotateX.getFloat() * sr * pwrMul;
			float ry = (sw.rotateY.getFloat() + sw.animRotateY.getFloat() * sr * pwrMul) * side;
			float rz = (sw.rotateZ.getFloat() + sw.animRotateZ.getFloat() * sr * pwrMul) * side;
			if (rx != 0.0f) poseStack.mulPose(Axis.XP.rotationDegrees(rx));
			if (ry != 0.0f) poseStack.mulPose(Axis.YP.rotationDegrees(ry));
			if (rz != 0.0f) poseStack.mulPose(Axis.ZP.rotationDegrees(rz));
			return;
		}

		float p = Math.min(1.0f, Math.max(0.0f, CROL_SWING[hand.ordinal()] * sw.speed.getFloat()));
		if (p <= 0.001f) return;
		float k = sw.power.getFloat() / 5.0f;
		float wave = Mth.sin(p * (float) Math.PI) * k;
		switch (style) {
			case "Slide" -> {
				poseStack.translate(side * 0.04f * wave, -0.18f * wave, 0.06f * wave);
				poseStack.mulPose(Axis.XP.rotationDegrees(-28.0f * wave));
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * 10.0f * wave));
			}
			case "Punch" -> {
				float thrust = Mth.sin(Mth.sqrt(p) * (float) Math.PI) * k;
				poseStack.translate(side * -0.06f * thrust, 0.04f * thrust, -0.32f * thrust);
				poseStack.mulPose(Axis.XP.rotationDegrees(-14.0f * thrust));
			}
			case "Chop" -> {
				poseStack.translate(0.0f, 0.06f * wave, -0.08f * wave);
				poseStack.mulPose(Axis.XP.rotationDegrees(-80.0f * wave));
			}
			case "Stab" -> {
				float thrust = Mth.sin(Mth.sqrt(p) * (float) Math.PI) * k;
				poseStack.translate(side * -0.03f * thrust, 0.02f * thrust, -0.48f * thrust);
				poseStack.mulPose(Axis.YP.rotationDegrees(side * -12.0f * thrust));
			}
			case "Swipe" -> {
				poseStack.translate(side * -0.16f * wave, 0.02f * wave, -0.06f * wave);
				poseStack.mulPose(Axis.YP.rotationDegrees(side * -70.0f * wave));
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * 22.0f * wave));
			}
			case "Spin" -> {
				float eased = 1.0f - (1.0f - p) * (1.0f - p);
				poseStack.mulPose(Axis.YP.rotationDegrees(side * 360.0f * eased));
				poseStack.translate(0.0f, 0.05f * wave, 0.0f);
			}
			case "Wave" -> {
				poseStack.translate(0.0f, 0.05f * wave, 0.0f);
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * 32.0f * Mth.sin(p * (float) (Math.PI * 2.0)) * k));
			}
			default -> {}
		}
	}

	@ModifyVariable(method = "renderItem", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private ItemStack crolclient$swordSkin(ItemStack stack) {
		try {
			ItemSkins skins = ItemSkins.instance();
			return skins != null ? skins.replaceForRender(stack) : stack;
		} catch (Throwable ignored) {
			return stack;
		}
	}
}
