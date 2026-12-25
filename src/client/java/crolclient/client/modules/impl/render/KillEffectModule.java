package crolclient.client.modules.impl.render;

import crolclient.client.audio.SoundManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.theme.Theme;
import crolclient.client.util.Ids;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/** KillEffect: particles + random kill1..kill6.ogg when a living entity dies nearby. */
public final class KillEffectModule extends Module {
	public final BooleanSetting sound = add(new BooleanSetting("Sound", true));
	public final BooleanSetting particles = add(new BooleanSetting("Particles", true));
	private final Map<Integer, double[]> alive = new HashMap<>();
	private boolean primed;

	public KillEffectModule() {
		super("KillEffect", "Particles and kill sounds on entity death", Category.RENDER);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	@Override
	protected void onDisable() {
		alive.clear();
		primed = false;
	}

	public void triggerAt(double x, double y, double z) {
		if (particles.get()) {
			WorldFx.burst(x, y, z, 16, Ids.id("textures/particles/star.png"), 0.34f, 1.3, Theme.accentEnd());
			WorldFx.burst(x, y, z, 6, Ids.id("textures/particles/firefly.png"), 0.28f, 1.0, 0xE8F2A0);
		}
		if (sound.get()) {
			SoundManager.kill();
		}
	}

	@Override
	protected void onTick() {
		if (mc.player == null || mc.level == null) {
			return;
		}
		AABB box = mc.player.getBoundingBox().inflate(48.0);
		List<Entity> list = mc.level.getEntities(mc.player, box, e -> e instanceof LivingEntity && e != mc.player);
		Set<Integer> nowAlive = new HashSet<>();
		for (Entity e : list) {
			if (e instanceof LivingEntity le && le.isAlive()) {
				int id = e.getId();
				nowAlive.add(id);
				if (!alive.containsKey(id)) {
					alive.put(id, new double[]{e.getX(), e.getY() + e.getBoundingBox().getYsize() * 0.5, e.getZ()});
				}
			}
		}
		if (primed) {
			for (Iterator<Map.Entry<Integer, double[]>> it = alive.entrySet().iterator(); it.hasNext(); ) {
				Map.Entry<Integer, double[]> entry = it.next();
				if (!nowAlive.contains(entry.getKey())) {
					double[] p = entry.getValue();
					triggerAt(p[0], p[1], p[2]);
					it.remove();
				}
			}
		} else {
			primed = true;
		}
		// keep only nearby tracked ids
		alive.keySet().retainAll(nowAlive);
	}
}
