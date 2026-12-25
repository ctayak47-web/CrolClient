package crolclient.client.modules.render;

import crolclient.client.audio.SoundManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import net.minecraft.world.entity.Entity;

public class KillEffect extends Module {
	private static KillEffect INSTANCE;
	public final BooleanSetting playSound = add(new BooleanSetting("Sound", true));
	public final BooleanSetting particles = add(new BooleanSetting("Particles", true));

	public KillEffect() {
		super("KillEffect", "Particle burst & random kill1..6.ogg on death", Category.RENDER);
		INSTANCE = this;
	}

	public static KillEffect instance() { return INSTANCE; }

	public static void trigger(Entity entity) {
		if (INSTANCE == null || !INSTANCE.enabled) return;
		if (INSTANCE.playSound.isEnabled()) {
			SoundManager.playRandomKill();
		}
	}
}
