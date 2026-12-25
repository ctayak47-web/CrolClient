package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;

/** TotemEffect: scale/alpha reaction + star particles on totem pop. */
public final class TotemEffectModule extends Module {
	public final NumberSetting ringScale = add(new NumberSetting("Ring Scale", 1.35, 1.0, 2.2, 0.05));
	public final BooleanSetting particles = add(new BooleanSetting("Particles", true));
	public float flash;

	public TotemEffectModule() {
		super("TotemEffect", "Totem pop reaction with particles", Category.RENDER);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static TotemEffectModule instance() {
		return crolclient.client.modules.ModuleManager.get(TotemEffectModule.class);
	}

	public void trigger(double x, double y, double z) {
		flash = 1f;
		float s = ringScale.getFloat();
		WorldFx.spawnRing(x, y, z, 0.8f, 0.5f * s, 3.4f * s, crolclient.client.util.Ids.id("textures/particles/star.png"), 0xFFE08A);
		if (particles.get()) {
			WorldFx.burst(x, y + 0.8, z, 18, crolclient.client.util.Ids.id("textures/particles/star.png"), 0.34f, 1.4, 0xFFE08A);
		}
	}

	@Override
	protected void onTick() {
		if (flash > 0f) {
			flash = Math.max(0f, flash - 0.06f);
		}
	}
}
