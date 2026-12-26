package crolclient.client.mixin;

import crolclient.client.gui.CrolLockScreen;
import crolclient.client.gui.CrolPauseScreen;
import crolclient.client.gui.CrolTitleScreen;
import crolclient.client.modules.render.FakePlayer;
import crolclient.client.modules.render.DamageNumbers;
import crolclient.client.modules.render.HitBubbles;
import crolclient.client.modules.render.TargetESP;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {
	@Shadow
	public HitResult hitResult;

	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true, require = 0)
	private void crolclient$replaceScreens(Screen screen, CallbackInfo ci) {
		Minecraft self = (Minecraft) (Object) this;
		if (screen instanceof TitleScreen && !(screen instanceof CrolTitleScreen)) {
			if (!CrolLockScreen.isUnlocked()) {
				self.setScreen(new CrolLockScreen());
			} else {
				self.setScreen(new CrolTitleScreen());
			}
			ci.cancel();
		} else if (screen instanceof PauseScreen) {
			self.setScreen(new CrolPauseScreen());
			ci.cancel();
		}
	}

	@Inject(method = "startAttack", at = @At("HEAD"), require = 0)
	private void crolclient$onAttack(CallbackInfoReturnable<Boolean> cir) {
		if (hitResult instanceof EntityHitResult ehr && ehr.getEntity() != null) {
			TargetESP.setTarget(ehr.getEntity());
			HitBubbles.spawn(ehr.getEntity().position().add(0, ehr.getEntity().getBbHeight() * 0.5, 0));
			DamageNumbers.spawnAttack();
			FakePlayer fp = FakePlayer.instance();
			if (fp != null && fp.isClone(ehr.getEntity())) {
				fp.onHitClone();
			}
		}
	}
}
