package crolclient.client.modules.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class ArmorHud extends Module {
	public final ModeSetting layout = add(new ModeSetting("Layout", "Horizontal", "Horizontal", "Vertical"));
	public final ModeSetting durability = add(new ModeSetting("Durability", "Both", "Bar", "Percent", "Both", "Off"));
	public final BooleanSetting heldItem = add(new BooleanSetting("Held Item", true));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.75, 1.35, 0.05, "x"));

	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	public ArmorHud() {
		super("ArmorHud", "Single glass capsule for armor durability & held item", Category.HUD);
		HudManager.register(new HudElement("ArmorHud", this, 320f, 340f) {
			@Override public float width() {
				int count = SLOTS.length + (heldItem.isEnabled() ? 1 : 0);
				return (layout.is("Horizontal") ? count * 28f + 10f : 56f) * scale.getFloat();
			}
			@Override public float height() {
				int count = SLOTS.length + (heldItem.isEnabled() ? 1 : 0);
				return (layout.is("Horizontal") ? 36f : count * 24f + 10f) * scale.getFloat();
			}
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				renderCapsule(g, dx, dy, alpha);
			}
		});
	}

	private void renderCapsule(GuiGraphics g, float dx, float dy, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) return;
		float s = scale.getFloat();
		int count = SLOTS.length + (heldItem.isEnabled() ? 1 : 0);
		boolean horiz = layout.is("Horizontal");
		float w = (horiz ? count * 28f + 10f : 56f) * s;
		float h = (horiz ? 36f : count * 24f + 10f) * s;

		CrolDraw.glassPanel(g, dx, dy, w, h, ThemeManager.effectiveRadius(Math.min(w, h)), alpha);

		for (int i = 0; i < count; i++) {
			ItemStack stack = i < SLOTS.length ? mc.player.getItemBySlot(SLOTS[i]) : mc.player.getMainHandItem();
			if (stack == null || stack.isEmpty()) continue;

			float ix = horiz ? dx + (8f + i * 28f) * s : dx + 6f * s;
			float iy = horiz ? dy + 4f * s : dy + (6f + i * 24f) * s;
			g.renderItem(stack, Math.round(ix), Math.round(iy));

			if (!durability.is("Off") && stack.isDamageableItem() && stack.getMaxDamage() > 0) {
				float pct = Math.max(0f, Math.min(1f, (stack.getMaxDamage() - stack.getDamageValue()) / (float) stack.getMaxDamage()));
				int col = pct > 0.5f ? 0x5CC28C : (pct > 0.25f ? 0xD6A954 : 0xC95B5B);
				if (durability.is("Bar") || durability.is("Both")) {
					float bx = horiz ? ix : ix + 20f * s;
					float by = horiz ? iy + 18f * s : iy + 12f * s;
					float bw = horiz ? 16f * s : 28f * s;
					SdfRenderer.rect(g, bx, by, bw, 3f * s, 1.5f * s, CrolDraw.withAlpha(0x000000, 0.40f * alpha));
					SdfRenderer.rect(g, bx, by, bw * pct, 3f * s, 1.5f * s, CrolDraw.withAlpha(col, alpha));
				}
				if (durability.is("Percent") || durability.is("Both")) {
					String txt = Math.round(pct * 100f) + "%";
					float tx = horiz ? ix + 8f * s : ix + 20f * s;
					float ty = horiz ? iy + 22f * s : iy + 2f * s;
					if (horiz) MsdfText.drawCentered(g, txt, tx, ty, 6.8f * s, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
					else MsdfText.draw(g, txt, tx, ty, 7.2f * s, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
				}
			}
		}
	}
}
