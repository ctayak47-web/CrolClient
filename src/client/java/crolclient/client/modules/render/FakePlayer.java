package crolclient.client.modules.render;

import com.mojang.authlib.GameProfile;
import crolclient.client.anim.ToastManager;
import crolclient.client.audio.SoundManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.StringSetting;
import java.util.UUID;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public class FakePlayer extends Module {
	private static FakePlayer INSTANCE;
	private RemotePlayer clone;

	// ClientAsset.ResourceTexture(id) automatically resolves to assets/<ns>/textures/<path>.png
	public static final Identifier FAKE_PLAYER_SKIN = Identifier.fromNamespaceAndPath("crolclient", "skins/fake_player");

	public final StringSetting nick = add(new StringSetting("Nickname", "CrolClient"));
	public final BooleanSetting infiniteTotems = add(new BooleanSetting("Infinite Totems", true));

	public FakePlayer() {
		super("FakePlayer", "Client-side dummy player for testing visuals", Category.RENDER);
		INSTANCE = this;
	}

	public static FakePlayer instance() { return INSTANCE; }
	public boolean isClone(Entity e) { return clone != null && e == clone; }

	@Override
	protected void onEnable() {
		if (mc == null || mc.player == null || mc.level == null) return;
		removeClone();
		GameProfile profile = new GameProfile(UUID.randomUUID(), nick.get().isEmpty() ? "CrolClient" : nick.get());
		clone = new RemotePlayer(mc.level, profile);
		clone.copyPosition(mc.player);
		clone.setYRot(mc.player.getYRot());
		clone.setYHeadRot(mc.player.getYHeadRot());
		clone.setHealth(20.0f);
		mc.level.addEntity(clone);
		ToastManager.show(ToastManager.Type.INFO, "FakePlayer", "Spawned " + profile.name(), 1800L);
	}

	@Override
	protected void onDisable() {
		removeClone();
	}

	private void removeClone() {
		if (clone != null) {
			clone.discard();
			clone = null;
		}
	}

	public void onHitClone() {
		if (clone == null) return;
		TargetESP.setTarget(clone);
		if (infiniteTotems.isEnabled()) {
			clone.setHealth(Math.max(4f, clone.getHealth() - 4f));
			if (clone.getHealth() <= 4.5f) {
				clone.setHealth(20f);
				SoundManager.playTotemPop();
				KillEffect.trigger(clone);
				ToastManager.show(ToastManager.Type.INFO, "FakePlayer", "Totem popped!", 1400L);
			}
		}
	}
}
