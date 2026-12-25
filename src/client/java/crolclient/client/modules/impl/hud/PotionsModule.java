package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Potions: compact HUD list of active status effects with color indicator bar,
 * Roman amplifier, and remaining timer (adapted from angelvisuals & asura).
 */
public final class PotionsModule extends Module {
	public final BooleanSetting blink = add(new BooleanSetting("Blink <10s", true));
	public final PotionsHud hud;

	public PotionsModule() {
		super("Potions", "Active status effects and durations", Category.HUD);
		this.hud = new PotionsHud(this);
		HudManager.register(hud);
	}

	public static PotionsModule instance() {
		return ModuleManager.get(PotionsModule.class);
	}

	private static String roman(int amp) {
		return switch (amp + 1) {
			case 1 -> "";
			case 2 -> " II";
			case 3 -> " III";
			case 4 -> " IV";
			case 5 -> " V";
			default -> " " + (amp + 1);
		};
	}

	private static String formatDuration(MobEffectInstance inst) {
		if (inst.isInfiniteDuration()) {
			return "∞";
		}
		int sec = Math.max(0, inst.getDuration() / 20);
		return String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60);
	}

	public static final class PotionsHud extends HudElement {
		private static final float FONT = 7.8f;
		private static final float ROW_H = 15.0f;
		private static final float PAD_X = 8.0f;
		private float measuredW = 104f;
		private float measuredH = 20f;

		public PotionsHud(PotionsModule m) {
			super("potions", m, 8f, 158f);
		}

		@Override
		public float width() {
			return measuredW;
		}

		@Override
		public float height() {
			return measuredH;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			Minecraft mc = mc();
			if (mc.player == null) {
				return;
			}
			Collection<MobEffectInstance> active = mc.player.getActiveEffects();
			if (active.isEmpty()) {
				measuredW = 90f;
				measuredH = 20f;
				return;
			}
			List<MobEffectInstance> list = new ArrayList<>(active);
			list.sort(Comparator.comparingInt(MobEffectInstance::getDuration).reversed());

			float maxW = 76f;
			for (MobEffectInstance inst : list) {
				String name = inst.getEffect().value().getDisplayName().getString() + roman(inst.getAmplifier());
				String dur = formatDuration(inst);
				float rw = Text.width(name, FONT) + 14f + Text.width(dur, FONT);
				if (rw > maxW) maxW = rw;
			}
			measuredW = maxW + PAD_X * 2f + 4f;
			measuredH = list.size() * ROW_H + 6f;

			Draw.panel(g, 0f, 0f, measuredW, measuredH, corner(Math.min(20f, measuredH)), alpha);

			PotionsModule m = (PotionsModule) module;
			boolean doBlink = m.blink.get();
			float pulse = 0.55f + 0.45f * (float) Math.sin(System.nanoTime() * 1.0e-9 * 8.0);
			int tc = Theme.withAlpha(Theme.textRgb(), alpha);

			for (int i = 0; i < list.size(); i++) {
				MobEffectInstance inst = list.get(i);
				float y = 3f + i * ROW_H;
				int effColor = inst.getEffect().value().getColor();
				String name = inst.getEffect().value().getDisplayName().getString() + roman(inst.getAmplifier());
				String dur = formatDuration(inst);
				float rowA = alpha;
				if (doBlink && !inst.isInfiniteDuration() && inst.getDuration() < 200) {
					rowA *= pulse;
				}
				SdfRenderer.rect(g, PAD_X - 3f, y + 3f, 2.2f, ROW_H - 6f, 1.1f, Theme.withAlpha(effColor, rowA));
				Text.draw(g, name, PAD_X + 3f, y + 3.5f, FONT, Theme.withAlpha(tc, rowA));
				float dw = Text.width(dur, FONT);
				Text.draw(g, dur, measuredW - PAD_X - dw, y + 3.5f, FONT, Theme.withAlpha(Theme.textDimRgb(), rowA));
			}
		}
	}
}
