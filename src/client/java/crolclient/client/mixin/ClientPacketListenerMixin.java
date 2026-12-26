package crolclient.client.mixin;

import crolclient.client.modules.render.TotemEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	/** 35 = EntityEvent.PROTECTED_FROM_DEATH (срабатывание тотема). */
	@Inject(method = "handleEntityEvent", at = @At("HEAD"), require = 0)
	private void crolclient$totemTrigger(ClientboundEntityEventPacket packet, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		// HEAD выполняется и на сетевом потоке (там пакет только перепланируется)
		if (!mc.isSameThread() || mc.level == null || packet.getEventId() != 35) return;
		Entity entity = packet.getEntity(mc.level);
		if (entity != null) TotemEffect.instance().trigger(entity);
	}
}
