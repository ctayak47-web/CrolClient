package crolclient.client.mixin;

import crolclient.client.modules.cosmetics.CustomArmor;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
	@Inject(method = "getColorForLayer", at = @At("RETURN"), cancellable = true, require = 0)
	private static void crolclient$customArmorColor(EquipmentClientInfo.Layer layer, int color, CallbackInfoReturnable<Integer> cir) {
		CustomArmor ca = CustomArmor.instance();
		if (ca == null || !ca.enabled) return;
		cir.setReturnValue(ca.applyTint(cir.getReturnValue()));
	}
}
