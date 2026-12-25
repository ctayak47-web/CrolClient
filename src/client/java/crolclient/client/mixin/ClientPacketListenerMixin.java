package crolclient.client.mixin;

import crolclient.client.modules.impl.render.TotemEffectModule;
import crolclient.client.render.WorldFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TotemEffect: local player totem pop (entity event 35) triggers ring + particles. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "handleEntityEvent", at = @At("HEAD"))
	private void crol$entityEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
		try {
			if (packet == null || minecraft == null || minecraft.level == null || minecraft.player == null) {
				return;
			}
			if (packet.getEventId() != 35) {
				return;
			}
			Entity entity = packet.getEntity(minecraft.level);
			if (entity == minecraft.player) {
				TotemEffectModule totem = TotemEffectModule.instance();
				if (totem != null && totem.enabled) {
					totem.trigger(entity.getX(), entity.getY() + 1.0, entity.getZ());
				}
				WorldFx.hitFlash();
			}
		} catch (Throwable ignored) {
		}
	}
}
