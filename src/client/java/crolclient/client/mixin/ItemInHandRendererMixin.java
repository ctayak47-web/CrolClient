package crolclient.client.mixin;

import crolclient.client.modules.impl.cosmetics.ItemSkinsModule;
import crolclient.client.modules.impl.render.SwingAnimationsModule;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import crolclient.client.modules.impl.render.ViewModelModule;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies SwingAnimations and ViewModel transforms to the first-person hands pose. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Inject(method = "renderHandsWithItems", at = @At("HEAD"))
	private void crol$hands(float partialTick, PoseStack poseStack, SubmitNodeCollector collector, LocalPlayer player, int light, CallbackInfo ci) {
		if (player == null || poseStack == null) {
			return;
		}
		try {
			SwingAnimationsModule swing = SwingAnimationsModule.instance();
			if (swing != null && swing.enabled) {
				swing.apply(poseStack, player.getAttackAnim(partialTick));
			}
		} catch (Throwable ignored) {
		}
		try {
			ViewModelModule vm = ViewModelModule.instance();
			if (vm != null && vm.enabled) {
				vm.apply(poseStack, false);
			}
		} catch (Throwable ignored) {
		}
	}

	@ModifyVariable(method = "renderItem", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private ItemStack crol$swordSkin(ItemStack stack) {
		try {
			ItemSkinsModule skins = ItemSkinsModule.instance();
			return skins != null ? skins.replaceForRender(stack) : stack;
		} catch (Throwable ignored) {
			return stack;
		}
	}
}
