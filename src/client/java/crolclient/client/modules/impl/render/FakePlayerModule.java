package crolclient.client.modules.impl.render;

import crolclient.client.audio.SoundManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.modules.setting.StringSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.CombatState;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * FakePlayer: client-side clone hologram (own skin + custom nickname). Hit it in melee range:
 * knockback, white flash, HitParticles/HitColor/KillEffect/Swing anims trigger; with infinite
 * totems it pops totem-pop.ogg and restores HP. Turning the module off removes it cleanly.
 */
public final class FakePlayerModule extends Module {
	public final StringSetting name = add(new StringSetting("Name", "CrolClient", 20));
	public final NumberSetting maxHealth = add(new NumberSetting("Health", 20.0, 4.0, 100.0, 1.0));
	public final BooleanSetting infiniteTotems = add(new BooleanSetting("Infinite Totems", true));
	public final NumberSetting distance = add(new NumberSetting("Distance", 2.6, 1.5, 5.0, 0.1));

	private boolean spawned;
	private double x;
	private double y;
	private double z;
	private float yaw;
	private float health = 20f;
	private float flash;
	private float hitAnim;
	private float totemAnim;
	private double kvx;
	private double kvz;
	private float lastHealth = -1f;

	public FakePlayerModule() {
		super("FakePlayer", "Client-side clone you can hit", Category.RENDER);
	}

	@Override
	protected void onEnable() {
		spawn();
	}

	@Override
	protected void onDisable() {
		spawned = false;
		flash = 0f;
		hitAnim = 0f;
		totemAnim = 0f;
		kvx = 0;
		kvz = 0;
		WorldFx.clearTrail();
	}

	private void spawn() {
		if (mc.player == null) {
			spawned = false;
			return;
		}
		Vec3 look = mc.player.getLookAngle();
		double d = distance.getFloat();
		double nx = mc.player.getX() + look.x * d;
		double nz = mc.player.getZ() + look.z * d;
		double ny = mc.player.getY();
		// do not spawn inside the player
		if (Math.abs(nx - mc.player.getX()) + Math.abs(nz - mc.player.getZ()) < 0.8) {
			nx = mc.player.getX() + (look.x >= 0 ? d : -d);
		}
		x = nx;
		y = ny;
		z = nz;
		yaw = mc.player.getYRot() + 180f;
		health = maxHealth.getFloat();
		lastHealth = health;
		spawned = true;
	}

	@Override
	protected void onTick() {
		if (mc.player == null || mc.level == null) {
			spawned = false;
			return;
		}
		if (!spawned) {
			spawn();
			return;
		}
		float dt = crolclient.client.hud.HudManager.dt();
		// knockback decay
		x += kvx * dt;
		z += kvz * dt;
		kvx *= (1f - dt * 6f);
		kvz *= (1f - dt * 6f);
		flash = Math.max(0f, flash - dt * 4.5f);
		hitAnim = Math.max(0f, hitAnim - dt * 2.5f);
		totemAnim = Math.max(0f, totemAnim - dt * 1.6f);
		if (!infiniteTotems.get() && health <= 0f) {
			setEnabled(false);
		}
		if (lastHealth != maxHealth.getFloat() && Math.abs(health - lastHealth) < 0.01f) {
			health = maxHealth.getFloat();
		}
		lastHealth = maxHealth.getFloat();
		if (mc.player.distanceToSqr(x, y, z) > 64.0) {
			// too far away: quietly re-spawn in front of the player
			spawn();
		}
	}

	public boolean isSpawned() {
		return spawned;
	}

	private float[] projectAt(double py) {
		return WorldFx.project(x, y + py, z);
	}

	/** Called from the attack hook; returns true when the fake player absorbed the click. */
	public static boolean onAttack() {
		FakePlayerModule m = crolclient.client.modules.ModuleManager.get(FakePlayerModule.class);
		if (m == null || !m.enabled || !m.spawned || m.mc.player == null) {
			return false;
		}
		return m.tryHit();
	}

	private boolean tryHit() {
		float[] chest = projectAt(0.8);
		if (chest == null || chest[2] > 5.5f) {
			return false;
		}
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		float cx = sw * 0.5f;
		float cy = sh * 0.5f;
		float size = Math.min(150f, 1.5f * 60f / Math.max(0.6f, chest[2]));
		if (Math.abs(chest[0] - cx) > size * 0.7f || Math.abs(chest[1] - cy) > size * 1.1f) {
			return false;
		}
		float dmg = 4f;
		health -= dmg;
		flash = 1f;
		hitAnim = 1f;
		Vec3 look = mc.player.getLookAngle();
		kvx = look.x * 2.2;
		kvz = look.z * 2.2;
		// feedback hooks
		crolclient.client.render.WorldFx.hitFlash();
		crolclient.client.modules.impl.render.HitParticlesModule hp = crolclient.client.modules.ModuleManager.get(crolclient.client.modules.impl.render.HitParticlesModule.class);
		if (hp != null && hp.enabled) {
			// reuse texture burst at the clone
			String mode = hp.particle.get();
			Identifier tex = switch (mode) {
				case "Firefly" -> Ids.id("textures/particles/firefly.png");
				case "Bubble" -> Ids.id("textures/particles/hitbubble.png");
				case "Heart" -> Ids.id("textures/particles/heart.png");
				case "Snowflake" -> Ids.id("textures/particles/snowflake.png");
				case "Drop" -> Ids.id("textures/particles/drop.png");
				case "Dollar" -> Ids.id("textures/particles/dollar.png");
				default -> Ids.id("textures/particles/star.png");
			};
			WorldFx.burst(x, y + 1.0, z, hp.count.getInt(), tex, 0.32f, 1.1, Theme.accentEnd());
		}
		SoundManager.click();
		if (health <= 0f) {
			if (infiniteTotems.get()) {
				health = maxHealth.getFloat();
				totemAnim = 1f;
				SoundManager.totemPop();
				WorldFx.totemPop(x, y + 1.0, z);
				crolclient.client.modules.impl.render.KillEffectModule kill = crolclient.client.modules.ModuleManager.get(crolclient.client.modules.impl.render.KillEffectModule.class);
				if (kill != null && kill.enabled && kill.sound.get()) {
					SoundManager.kill();
				}
			} else {
				setEnabled(false);
			}
		}
		return true;
	}

	public void renderWorld(GuiGraphics g, float dt) {
		if (!spawned || mc.player == null) {
			return;
		}
		float[] feet = projectAt(0.0);
		float[] chest = projectAt(0.85);
		float[] head = projectAt(1.5);
		if (feet == null || chest == null || head == null || chest[2] > 32f) {
			return;
		}
		float depth = Math.max(0.6f, chest[2]);
		float unit = 58f / depth; // pixels per block
		float bodyW = 0.62f * unit;
		float bodyH = 1.35f * unit;
		float headS = 0.52f * unit;
		float pulse = 1f + 0.05f * (float) Math.sin(System.nanoTime() / 1.6e8);
		// soft shadow on the ground
		SdfRenderer.shadow(g, feet[0] - bodyW * 0.8f, feet[1] - bodyH * 0.08f, bodyW * 1.6f, bodyH * 0.16f, bodyH * 0.08f, Theme.withAlpha(0x000000, 0.45f));
		// torso
		int skinBase = Theme.mix(0x3C5A4C, Theme.accent(0.4f), 0.4f);
		float shake = hitAnim * 4f * (float) Math.sin(System.nanoTime() / 3.0e7);
		float bx = chest[0] - bodyW * 0.5f + shake;
		float by = feet[1] - bodyH;
		SdfRenderer.shadow(g, bx, by, bodyW, bodyH, bodyW * 0.32f, Theme.withAlpha(Theme.accent(0.4f), 0.25f + 0.2f * hitAnim));
		Draw.panel(g, bx, by, bodyW, bodyH, bodyW * 0.32f, 1f);
		Draw.fill(g, bx + bodyW * 0.12f, by + bodyH * 0.08f, bodyW * 0.76f, bodyH * 0.84f, bodyW * 0.24f, Theme.withAlpha(skinBase, 0.75f));
		Draw.gradient(g, bx + bodyW * 0.12f, by + bodyH * 0.08f, bodyW * 0.76f, bodyH * 0.42f, bodyW * 0.24f, Theme.withAlpha(Theme.accentEnd(), 0.35f));
		Draw.ring(g, bx + bodyW * 0.5f, by + bodyH * 0.5f, bodyW * 0.58f, Math.max(1f, bodyW * 0.04f), Theme.withAlpha(Theme.accentEnd(), 0.45f + 0.35f * hitAnim));
		// arms hint
		Draw.fill(g, bx - bodyW * 0.22f, by + bodyH * 0.18f, bodyW * 0.2f, bodyH * 0.5f, bodyW * 0.1f, Theme.withAlpha(skinBase, 0.6f));
		Draw.fill(g, bx + bodyW * 1.02f, by + bodyH * 0.18f, bodyW * 0.2f, bodyH * 0.5f, bodyW * 0.1f, Theme.withAlpha(skinBase, 0.6f));
		if (pulse != 1f) {
			Draw.ring(g, chest[0], by + bodyH * 0.5f, bodyW * 0.64f * pulse, 1.2f, Theme.withAlpha(Theme.accentEnd(), 0.22f));
		}
		// head with the real player skin (SDF head shader)
		float hx = head[0] - headS * 0.5f + shake * 0.6f;
		float hy = head[1] - headS * 0.55f;
		Identifier skin = null;
		try {
			skin = mc.player.getSkin().body().texturePath();
		} catch (Throwable ignored) {
		}
		if (skin != null) {
			Draw.head(g, skin, hx, hy, headS, headS * 0.2f, Theme.withAlpha(0xFFFFFF, 1f));
		} else {
			Draw.circle(g, hx + headS * 0.5f, hy + headS * 0.5f, headS * 0.5f, Theme.withAlpha(skinBase, 0.95f));
		}
		if (flash > 0.01f) {
			Draw.fill(g, hx, hy, headS, headS, headS * 0.2f, Theme.withAlpha(0xFFFFFF, flash * 0.55f));
			Draw.fill(g, bx, by, bodyW, bodyH, bodyW * 0.32f, Theme.withAlpha(0xFFFFFF, flash * 0.3f));
		}
		if (totemAnim > 0.01f) {
			float k = Easing.easeOutCubic(totemAnim);
			Draw.ring(g, chest[0], chest[1], (bodyW * 0.9f) * (1.7f - k * 0.8f), 2.2f, Theme.withAlpha(0xFFE08A, k));
			WorldFx.drawRotatedImage(g, Ids.id("textures/particles/star.png"), hx + headS * 0.5f, hy - headS * 0.35f - (1f - k) * 26f, 20f, (1f - k) * 180f, Theme.withAlpha(0xFFE08A, k));
		}
		// name tag + health bar
		float hpFrac = Easing.clamp01(health / Math.max(1f, maxHealth.getFloat()));
		String label = name.get().isBlank() ? "FakePlayer" : name.get();
		float fs = 6.8f;
		float tw = crolclient.client.render.font.Text.width(label, fs);
		float tagW = Math.max(tw + 14f, bodyW * 0.9f);
		float tagY = hy - 17f;
		Draw.panel(g, head[0] - tagW * 0.5f, tagY, tagW, 13f, 6f, 1f);
		crolclient.client.render.font.Text.drawCentered(g, label, head[0], tagY + 6.5f, fs, Theme.text());
		float barW = bodyW * 0.95f;
		float barX = chest[0] - barW * 0.5f;
		float barY = tagY - 5f;
		Draw.fill(g, barX, barY, barW, 2.6f, 1.3f, Theme.withAlpha(0x000000, 0.5f));
		Draw.fill(g, barX, barY, Math.max(2.6f, barW * hpFrac), 2.6f, 1.3f, Theme.withAlpha(Theme.mix(0xE06A6A, Theme.accentEnd(), hpFrac), 0.95f));
		// target highlight when recently hit
		if (hitAnim > 0.02f) {
			Draw.ring(g, chest[0], chest[1], bodyW * 0.82f, 1.5f, Theme.withAlpha(Theme.accentEnd(), 0.6f * hitAnim));
		}
	}
}
