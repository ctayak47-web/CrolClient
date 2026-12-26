package crolclient.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import crolclient.client.modules.cosmetics.ItemSkins;
import crolclient.client.modules.render.SwingAnimations;
import crolclient.client.modules.render.ViewModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {

    /** Исходный swingProgress: ваниль получает 0, а наша анимация это значение. */
    @Unique
    private float crolclient$swing;

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private ItemStack crolclient$swordSkin(ItemStack stack) {
        ItemSkins skins = ItemSkins.instance();
        return skins == null ? stack : skins.replaceForRender(stack);
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private float crolclient$suppressSwing(float value,
                                           AbstractClientPlayer player, float partialTick, float pitch,
                                           InteractionHand hand, float swingProgress, ItemStack stack,
                                           float equippedProgress, PoseStack poseStack,
                                           SubmitNodeCollector collector, int light) {
        crolclient$swing = value;
        SwingAnimations sw = SwingAnimations.instance();
        return sw != null && sw.shouldAnimate(player, hand, stack) ? 0.0f : value;
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3, require = 0)
    private float crolclient$steadyEquip(float value,
                                         AbstractClientPlayer player, float partialTick, float pitch,
                                         InteractionHand hand, float swingProgress, ItemStack stack,
                                         float equippedProgress, PoseStack poseStack,
                                         SubmitNodeCollector collector, int light) {
        SwingAnimations sw = SwingAnimations.instance();
        return sw != null && sw.shouldAnimate(player, hand, stack)
                ? sw.filterEquip(hand, stack, value)
                : value;
    }

    // Инъекция перед отрисовкой предмета: ванильный перенос руки уже применён,
    // а push/pop делает сама ваниль.
    @Inject(
            method = "renderArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"
            ),
            require = 0
    )
    private void crolclient$transformItem(AbstractClientPlayer player, float partialTick, float pitch,
                                          InteractionHand hand, float swingProgress, ItemStack stack,
                                          float equippedProgress, PoseStack poseStack,
                                          SubmitNodeCollector collector, int light, CallbackInfo ci) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1f : -1f;

        ViewModel vm = ViewModel.instance();
        boolean useViewModel = vm != null && vm.enabled;
        if (useViewModel) {
            poseStack.translate(vm.x.getFloat() * side, vm.y.getFloat(), vm.z.getFloat());
        }

        SwingAnimations sw = SwingAnimations.instance();
        if (sw != null && sw.shouldAnimate(player, hand, stack)) {
            sw.applySwing(poseStack, player, hand, crolclient$swing, partialTick);
        }

        if (useViewModel) {
            // Поворот и масштаб вокруг рукояти, чтобы предмет не уезжал из кадра
            float gx = SwingAnimations.GRIP_X * side;
            float scale = vm.scale.getFloat();
            poseStack.translate(gx, SwingAnimations.GRIP_Y, SwingAnimations.GRIP_Z);
            poseStack.mulPose(Axis.XP.rotationDegrees(vm.rotX.getFloat()));
            poseStack.mulPose(Axis.YP.rotationDegrees(vm.rotY.getFloat() * side));
            poseStack.mulPose(Axis.ZP.rotationDegrees(vm.rotZ.getFloat() * side));
            poseStack.scale(scale, scale, scale);
            poseStack.translate(-gx, -SwingAnimations.GRIP_Y, -SwingAnimations.GRIP_Z);
        }
    }
}
