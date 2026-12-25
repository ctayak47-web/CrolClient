package crolclient.client.modules.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public final class PotionsHud extends Module {
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.75, 1.35, 0.05, "x"));
	public final BooleanSetting showBar = add(new BooleanSetting("Progress Bar", true));

	private final Map<String, Integer> maxDurations = new HashMap<>();
	private float lastW = 112f;
	private float lastH = 26f;

	public PotionsHud() {
		super("Potions", "Active potion effects with timers and progress bars", Category.HUD, false);
		HudManager.register(new HudElement("Potions", this, 8f, 44f) {
			@Override public float width() { return lastW * scale.getFloat(); }
			@Override public float height() { return lastH * scale.getFloat(); }
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				renderPotions(g, dx, dy, alpha);
			}
		});
	}

	private void renderPotions(GuiGraphics g, float dx, float dy, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) return;
		Collection<MobEffectInstance> active = mc.player.getActiveEffects();
		if (active.isEmpty()) {
			lastW = 90f;
			lastH = 20f;
			return;
		}
		float s = scale.getFloat();
		float font = 8.0f * s;
		float rowH = 19f * s;
		float gap = 3f * s;
		float maxW = 98f * s;

		List<MobEffectInstance> list = new ArrayList<>(active);
		for (MobEffectInstance inst : list) {
			String label = formatLabel(inst);
			String time = formatTime(inst);
			float w = 16f * s + MsdfText.width(label, font) + 10f * s + MsdfText.width(time, font) + 8f * s;
			if (w > maxW) maxW = w;
		}

		lastW = maxW / s;
		lastH = (list.size() * rowH + Math.max(0, list.size() - 1) * gap) / s;

		float y = dy;
		for (MobEffectInstance inst : list) {
			MobEffect effect = inst.getEffect().value();
			String name = effect.getDisplayName().getString();
			String label = formatLabel(inst);
			String time = formatTime(inst);
			int dur = inst.getDuration();
			int prevMax = maxDurations.getOrDefault(name, Math.max(1, dur));
			if (dur > prevMax) {
				prevMax = dur;
				maxDurations.put(name, prevMax);
			}
			float frac = inst.isInfiniteDuration() ? 1f : Math.max(0f, Math.min(1f, dur / (float) Math.max(1, prevMax)));
			int accentRgb = effect.isBeneficial() ? ThemeManager.accentStartRgb() : 0xE85A5A;

			CrolDraw.glassPanel(g, dx, y, maxW, rowH, 5.5f * s, alpha);
			SdfRenderer.rect(g, dx + 5f * s, y + (rowH - 5f * s) * 0.5f, 5f * s, 5f * s, 2.5f * s, CrolDraw.withAlpha(accentRgb, 0.95f * alpha));
			MsdfText.drawBold(g, label, dx + 14f * s, y + 4.8f * s, font, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
			float tw = MsdfText.width(time, font);
			MsdfText.draw(g, time, dx + maxW - tw - 6f * s, y + 4.8f * s, font, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));

			if (showBar.isEnabled()) {
				float bx = dx + 14f * s;
				float bw = Math.max(10f, maxW - 20f * s);
				float by = y + rowH - 3.2f * s;
				SdfRenderer.rect(g, bx, by, bw, 1.6f * s, 0.8f * s, CrolDraw.withAlpha(0xFFFFFF, 0.10f * alpha));
				SdfRenderer.rect(g, bx, by, bw * frac, 1.6f * s, 0.8f * s, CrolDraw.withAlpha(accentRgb, 0.85f * alpha));
			}
			y += rowH + gap;
		}
	}

	private static String formatLabel(MobEffectInstance inst) {
		String base = inst.getEffect().value().getDisplayName().getString();
		int amp = inst.getAmplifier();
		if (amp <= 0) return base;
		return base + " " + toRoman(amp + 1);
	}

	private static String formatTime(MobEffectInstance inst) {
		if (inst.isInfiniteDuration()) return "∞";
		int sec = Math.max(0, inst.getDuration() / 20);
		return String.format("%d:%02d", sec / 60, sec % 60);
	}

	private static String toRoman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> String.valueOf(n);
		};
	}
}
