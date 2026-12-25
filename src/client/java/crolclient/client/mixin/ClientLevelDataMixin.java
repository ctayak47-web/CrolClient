package crolclient.client.mixin;

import crolclient.client.modules.impl.world.TimeChangerModule;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TimeChanger: overrides the client level day time. */
@Mixin(ClientLevel.ClientLevelData.class)
public abstract class ClientLevelDataMixin {
	@Shadow
	private long dayTime;

	@Inject(method = "setDayTime", at = @At("HEAD"), cancellable = true)
	private void crol$setDayTime(long time, CallbackInfo ci) {
		TimeChangerModule mod = TimeChangerModule.instance();
		if (mod != null && mod.enabled && mod.isTimeEnabled()) {
			this.dayTime = mod.dayTimeTicks();
			ci.cancel();
		}
	}
}
