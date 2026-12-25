package crolclient.client.mixin;

import crolclient.client.modules.world.TimeChanger;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.ClientLevelData.class)
public abstract class ClientLevelDataMixin {
	@Shadow
	private long dayTime;

	@Inject(method = "setDayTime", at = @At("HEAD"), cancellable = true, require = 0)
	private void crolclient$setDayTime(long time, CallbackInfo ci) {
		TimeChanger mod = TimeChanger.instance();
		if (mod != null && mod.enabled) {
			this.dayTime = mod.dayTimeTicks();
			ci.cancel();
		}
	}
}
