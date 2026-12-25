package crolclient.client.mixin;

import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.impl.render.FakePlayerModule;
import crolclient.client.modules.impl.render.HitBubbleModule;
import crolclient.client.modules.impl.render.HitParticlesModule;
import crolclient.client.render.WorldFx;
import crolclient.client.util.CombatState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Attack hook: FakePlayer absorbs the hit; real hits trigger TargetESP/HitParticles/HitColor. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void crol$attack(Player player, Entity target, CallbackInfo ci) {
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc == null || mc.player == null || target == null) {
				return;
			}
			if (FakePlayerModule.onAttack()) {
				ci.cancel();
				return;
			}
			if (target instanceof LivingEntity living) {
				CombatState.setTarget(living);
				HitParticlesModule hp = ModuleManager.get(HitParticlesModule.class);
				if (hp != null && hp.enabled) {
					hp.onHit(living);
				}
				HitBubbleModule hb = ModuleManager.get(HitBubbleModule.class);
				if (hb != null && hb.enabled) {
					hb.onHit(living);
				}
				WorldFx.hitFlash();
			}
		} catch (Throwable ignored) {
		}
	}
}
