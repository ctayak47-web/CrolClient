package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Single glass capsule with armor pieces + held item, durability bar/percent. */
public final class ArmorHudModule extends Module {
	public final ModeSetting orientation = add(new ModeSetting("Orientation", "Horizontal", "Horizontal", "Vertical"));
	public final ModeSetting durability = add(new ModeSetting("Durability", "Bar", "Bar", "Percent", "Both", "Off"));
	public final ArmorHud armor;

	public ArmorHudModule() {
		super("Armor HUD", "Armor and held item with durability", Category.HUD);
		this.armor = new ArmorHud(this);
		HudManager.register(armor);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static ArmorHudModule instance() {
		return crolclient.client.modules.ModuleManager.get(ArmorHudModule.class);
	}

	public static final class ArmorHud extends HudElement {
		private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
		};
		private static final float CELL_W = 42f;
		private static final float CELL_H = 30f;
		private int count = 1;

		public ArmorHud(ArmorHudModule m) {
			super("armor_hud", m, 520f, 200f);
		}

		private boolean collect(GuiGraphics g, List<ItemStack> out) {
			Minecraft mc = mc();
			if (mc.player == null) {
				return false;
			}
			out.clear();
			for (EquipmentSlot slot : SLOTS) {
				ItemStack stack = mc.player.getItemBySlot(slot);
				if (stack != null && !stack.isEmpty()) {
					out.add(stack);
				}
			}
			count = Math.max(1, out.size());
			return !out.isEmpty();
		}

		@Override
		public float width() {
			ArmorHudModule m = (ArmorHudModule) module;
			if (m.orientation.is("Vertical")) {
				return 96f;
			}
			return Math.max(1, count) * (CELL_W + 4f) + 8f;
		}

		@Override
		public float height() {
			ArmorHudModule m = (ArmorHudModule) module;
			if (m.orientation.is("Vertical")) {
				return Math.max(1, count) * (CELL_H + 2f) + 6f;
			}
			return CELL_H + 8f;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			ArmorHudModule m = (ArmorHudModule) module;
			List<ItemStack> items = new ArrayList<>();
			if (!collect(g, items)) {
				return;
			}
			boolean vertical = m.orientation.is("Vertical");
			float w = width();
			float h = height();
			Draw.panel(g, 0f, 0f, w, h, corner(h), alpha);
			String mode = m.durability.get();
			float pad = 5f;
			for (int i = 0; i < items.size(); i++) {
				ItemStack stack = items.get(i);
				float cx = vertical ? 8f : pad + i * (CELL_W + 4f);
				float cy = vertical ? pad + i * (CELL_H + 2f) : pad + 1f;
				if (!vertical && i > 0) {
					Draw.fill(g, cx - 2.2f, cy + 3f, 0.7f, CELL_H - 8f, 0.35f, Theme.withAlpha(0xFFFFFF, 0.10f * alpha));
				}
				float iconSize = 16f;
				float guiScale = mc().getWindow().getGuiScale();
				g.pose().pushMatrix();
				g.pose().translate(cx, cy + 1f);
				float s = iconSize / 16f;
				g.pose().scale(s, s);
				try {
					g.renderItem(stack, 0, 0);
				} catch (Throwable ignored) {
				}
				g.pose().popMatrix();

				float barX = cx + 19f;
				float barW = CELL_W - 23f;
				boolean damagedItem = stack.isDamageableItem();
				float frac = 1f;
				if (damagedItem && stack.getMaxDamage() > 0) {
					frac = 1f - stack.getDamageValue() / (float) stack.getMaxDamage();
				}
				int barColor = Theme.mix(0xC26B6B, Theme.accentEnd(), frac);
				if (!mode.equals("Off")) {
					if (damagedItem && (mode.equals("Bar") || mode.equals("Both"))) {
						drawBar(g, barX, cy + 8f, barW, 3.2f, frac, barColor, alpha);
					}
					if (damagedItem && (mode.equals("Percent") || mode.equals("Both"))) {
						String pct = Math.round(frac * 100f) + "%";
						Text.drawRight(g, pct, cx + CELL_W - 2f, cy + (mode.equals("Both") ? 19f : 10f), 5.8f, Theme.withAlpha(Theme.textDimRgb(), alpha));
					}
				}
				if (vertical) {
					String name = Text.trim(stack.getHoverName().getString(), 6f, 52f);
					Text.draw(g, name, cx + 19f, cy + 17f, 6f, Theme.withAlpha(Theme.textRgb(), alpha));
				}
			}
		}

		private void drawBar(GuiGraphics g, float x, float y, float w, float h, float frac, int rgb, float alpha) {
			float f = Math.max(0f, Math.min(1f, frac));
			float r = h * 0.5f;
			SdfRenderer.rect(g, x, y, w, h, r, Theme.withAlpha(0x000000, 0.35f * alpha));
			if (f > 0.001f) {
				SdfRenderer.rect(g, x, y, Math.max(h, w * f), h, r, Theme.withAlpha(rgb, 0.9f * alpha));
				SdfRenderer.gradient(g, x, y, Math.max(h, w * f), h, r, Theme.withAlpha(Theme.accentEnd(), 0.45f * alpha));
			}
		}
	}
}
