package crolclient.client.util;

import crolclient.client.theme.Theme;

/**
 * Frame-rate independent exponential animation helper. All animations are driven by deltaTime
 * and scaled by the global Animation Speed slider.
 */
public final class Anim {
	private float value;
	private float target;
	private float speed;
	private float from;
	private float duration;
	private float elapsed;
	private boolean tween;

	public Anim(float initial, float speed) {
		this.value = initial;
		this.target = initial;
		this.from = initial;
		this.speed = speed;
	}

	public Anim(float speed) {
		this(0f, speed);
	}

	public float get() {
		return value;
	}

	public float target() {
		return target;
	}

	public Anim to(float next) {
		this.target = next;
		this.tween = false;
		return this;
	}

	public Anim tweenTo(float next, float seconds) {
		this.from = value;
		this.target = next;
		this.elapsed = 0f;
		this.duration = Math.max(0.001f, seconds);
		this.tween = true;
		return this;
	}

	public Anim snap(float next) {
		this.value = next;
		this.target = next;
		this.from = next;
		this.tween = false;
		return this;
	}

	/** Advance with delta seconds. Returns the new value. */
	public float update(float dt) {
		float sdt = dt * Theme.animSpeed;
		if (tween) {
			elapsed += sdt;
			float t = Easing.clamp01(elapsed / duration);
			value = Easing.lerp(from, target, Easing.easeOutCubic(t));
			if (t >= 1f) {
				value = target;
				tween = false;
			}
			return value;
		}
		float k = 1f - (float) Math.exp(-Math.max(0f, speed * Theme.animSpeed) * dt);
		value += (target - value) * k;
		if (Math.abs(target - value) < 0.0005f) {
			value = target;
		}
		return value;
	}

	/** Update and return the current value. */
	public float tick(float dt) {
		return update(dt);
	}

	/** Spring style approach with overshoot. */
	public float spring(float dt, float stiffness, float damping) {
		float sdt = Math.min(dt, 0.05f) * Theme.animSpeed;
		// semi-implicit euler with a tiny state kept in fields "from" (velocity) reused only here
		float v = from;
		v += (target - value) * stiffness * sdt;
		v *= (float) Math.exp(-damping * sdt);
		value += v * sdt;
		from = v;
		if (Math.abs(target - value) < 0.0005f && Math.abs(v) < 0.001f) {
			value = target;
			from = 0f;
		}
		return value;
	}
}
