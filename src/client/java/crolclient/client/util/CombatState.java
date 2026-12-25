package crolclient.client.util;

import net.minecraft.world.entity.LivingEntity;

/** Remembers the last attacked entity for TargetESP, HitParticles and HitColor. */
public final class CombatState {
	private static LivingEntity target;
	private static long targetSetNs;

	private CombatState() {
	}

	public static void setTarget(LivingEntity entity) {
		target = entity;
		targetSetNs = System.nanoTime();
	}

	public static LivingEntity target() {
		if (target == null) {
			return null;
		}
		if (!target.isAlive() || target.isRemoved() || System.nanoTime() - targetSetNs > 6_000_000_000L) {
			target = null;
			return null;
		}
		return target;
	}

	public static void clear() {
		target = null;
	}
}
