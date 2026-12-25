package crolclient.client.mixin;

import crolclient.client.theme.SkinCatalogManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
	private void crolclient$applyCustomSkin(CallbackInfoReturnable<PlayerSkin> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || (Object) this != mc.player) return;
		Identifier custom = SkinCatalogManager.activeTexture();
		if (custom == null) return;
		PlayerSkin prev = cir.getReturnValue();
		if (prev == null) return;
		cir.setReturnValue(new PlayerSkin(
			new ClientAsset.ResourceTexture(custom),
			prev.cape(),
			prev.elytra(),
			prev.model(),
			true
		));
	}
}
