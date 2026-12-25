package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;

/**
 * Cooldowns: compact HUD list of active item cooldowns in hotbar & offhand
 * (pearls, chorus fruit, wind charges, shield) without touching private ItemCooldowns maps.
 * Inspired by asura & srcxueta CooldownsModule.
 */
public final class CooldownsModule extends Module {
	public final CooldownsHud hud;

	public CooldownsModule() {
		super("Cooldowns", "Active item cooldowns from hotbar", Category.UTILITY);
		this.hud = new CooldownsHud(this);
		HudManager.register(hud);
	}

	public static CooldownsModule instance() {
		return ModuleManager.get(CooldownsModule.class);
	}

	private record Entry(String name, float pct) {
	}

	public static final class CooldownsHud extends HudElement {
		private static final float FONT = 7.4f;
		private static final float ROW_H = 15.0f;
		private static final float PAD_X = 8.0f;
		private float measuredW = 104f;
		private float measuredH = 20f;

		public CooldownsHud(CooldownsModule m) {
			super("cooldowns", m, 8f, 238f);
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
			ItemCooldowns cds = mc.player.getCooldowns();
			List<Entry> entries = new ArrayList<>();
			Set<Item> seen = new HashSet<>();

			for (int i = 0; i < 9; i++) {
				checkStack(cds, mc.player.getInventory().getItem(i), seen, entries);
			}
			checkStack(cds, mc.player.getOffhandItem(), seen, entries);

			if (entries.isEmpty()) {
				measuredW = 90f;
				measuredH = 18f;
				return;
			}

			float maxW = 76f;
			for (Entry e : entries) {
				float w = Text.width(e.name, FONT) + 32f;
				if (w > maxW) maxW = w;
			}
			measuredW = maxW + PAD_X * 2f;
			measuredH = entries.size() * ROW_H + 6f;

			Draw.panel(g, 0f, 0f, measuredW, measuredH, corner(Math.min(18f, measuredH)), alpha);
			for (int i = 0; i < entries.size(); i++) {
				Entry e = entries.get(i);
				float y = 3f + i * ROW_H;
				String pctStr = String.format(Locale.ROOT, "%.0f%%", e.pct * 100f);
				Text.draw(g, e.name, PAD_X, y + 2.2f, FONT, Theme.withAlpha(Theme.textRgb(), alpha));
				float pw = Text.width(pctStr, FONT);
				Text.draw(g, pctStr, measuredW - PAD_X - pw, y + 2.2f, FONT, Theme.withAlpha(Theme.accentEnd(), alpha));
				float barW = measuredW - PAD_X * 2f;
				SdfRenderer.rect(g, PAD_X, y + 11f, barW, 2.2f, 1.1f, Theme.withAlpha(0x000000, 0.3f * alpha));
				SdfRenderer.rect(g, PAD_X, y + 11f, barW * e.pct, 2.2f, 1.1f, Theme.withAlpha(Theme.accentEnd(), 0.9f * alpha));
			}
		}

		private static void checkStack(ItemCooldowns cds, ItemStack stack, Set<Item> seen, List<Entry> out) {
			if (stack == null || stack.isEmpty() || !seen.add(stack.getItem())) {
				return;
			}
			float pct = cds.getCooldownPercent(stack, 0f);
			if (pct > 0.01f) {
				out.add(new Entry(stack.getHoverName().getString(), Math.clamp(pct, 0f, 1f)));
			}
		}
	}
}
