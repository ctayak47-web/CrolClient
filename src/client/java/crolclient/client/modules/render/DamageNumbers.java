package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;

public final class DamageNumbers extends Module {
	private static final long LIFE_MS = 900L;

	private record Popup(String text, float startX, float driftX, float rise, boolean crit, long bornMs) {}
	private static final List<Popup> POPUPS = new CopyOnWriteArrayList<>();
	private static int side = 1;

	public final ColorSetting color = add(new ColorSetting("Color", 0xFF6B6B));
	public final ColorSetting critColor = add(new ColorSetting("Crit Color", 0xFFD45A));

	public DamageNumbers() {
		super("Damage Numbers", "Floating hit & crit markers near crosshair", Category.RENDER, false);
	}

	public static DamageNumbers instance() {
		return ModuleManager.get(DamageNumbers.class);
	}

	/** Вызывается до ванильной атаки, пока кулдаун ещё не сброшен. */
	public static void spawnAttack() {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) return;
		boolean crit = p.getAttackStrengthScale(0.5f) > 0.9f && p.fallDistance > 0 && !p.onGround()
			&& !p.onClimbable() && !p.isInWater() && !p.isPassenger() && !p.isSprinting()
			&& !p.hasEffect(MobEffects.BLINDNESS);
		spawn(crit ? "CRIT!" : "HIT", crit);
	}

	public static void spawn(String label) {
		spawn(label, false);
	}

	private static void spawn(String label, boolean crit) {
		DamageNumbers dn = instance();
		if (dn == null || !dn.enabled) return;
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		side = -side; // соседние метки расходятся в разные стороны
		POPUPS.add(new Popup(label, side * rnd.nextFloat(8f, 24f), side * rnd.nextFloat(10f, 26f),
			rnd.nextFloat(30f, 44f), crit, System.currentTimeMillis()));
		while (POPUPS.size() > 8) POPUPS.remove(0);
	}

	public static void render(GuiGraphics g, int sw, int sh) {
		DamageNumbers dn = instance();
		if (dn == null || !dn.enabled || POPUPS.isEmpty()) return;
		long now = System.currentTimeMillis();
		for (Popup p : POPUPS) {
			float t = (now - p.bornMs()) / (float) LIFE_MS;
			if (t >= 1f) {
				POPUPS.remove(p);
				continue;
			}
			// дуга: быстрый подъём и мягкое оседание
			float x = sw * 0.5f + p.startX() + p.driftX() * t;
			float y = sh * 0.5f - 16f - p.rise() * (2.4f * t - 1.7f * t * t);
			float fade = t < 0.55f ? 1f : 1f - (t - 0.55f) / 0.45f;
			fade *= fade * (3f - 2f * fade);
			float pop = t < 0.16f ? 1f + (p.crit() ? 0.55f : 0.25f) * (float) Math.sin(t / 0.16f * Math.PI) : 1f;
			float size = (p.crit() ? 11.5f : 8.8f) * pop;
			int rgb = p.crit() ? dn.critColor.getRgb() : dn.color.getRgb();
			MsdfText.drawBoldCentered(g, p.text(), x + 0.8f, y + 0.8f, size, CrolDraw.withAlpha(0x000000, 0.6f * fade));
			MsdfText.drawBoldCentered(g, p.text(), x, y, size, CrolDraw.withAlpha(rgb, fade));
		}
	}
}
