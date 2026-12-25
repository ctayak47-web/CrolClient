package crolclient.client.modules.hud;

import crolclient.client.anim.AnimUtil;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.render.TargetESP;
import crolclient.client.modules.utility.StreamerHide;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class TargetHud extends Module {
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.75, 1.4, 0.05, "x"));
	public final BooleanSetting showItems = add(new BooleanSetting("Armor & Items", true));
	public final BooleanSetting previewInChat = add(new BooleanSetting("Chat Preview", true));

	private float hpAnim = 1.0f;
	private static final float W = 166f;
	private static final float H = 48f;

	public TargetHud() {
		super("TargetHud", "Compact target card matching reference", Category.HUD);
		HudManager.register(new HudElement("TargetHud", this, 120f, 160f) {
			@Override public float width() { return W * scale.getFloat(); }
			@Override public float height() { return H * scale.getFloat(); }
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				renderCard(g, dx, dy, alpha);
			}
		});
	}

	public static TargetHud instance() {
		return ModuleManager.get(TargetHud.class);
	}

	private void renderCard(GuiGraphics g, float dx, float dy, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) return;

		Entity raw = TargetESP.activeTarget();
		LivingEntity target = raw instanceof LivingEntity le ? le : null;
		boolean preview = target == null && previewInChat.isEnabled() && (mc.screen instanceof ChatScreen);
		if (preview) target = mc.player;
		if (target == null) return;

		float s = scale.getFloat();
		float cw = W * s;
		float ch = H * s;

		// Dark rounded glass card
		SdfRenderer.glass(g, dx, dy, cw, ch, 12f * s, CrolDraw.withAlpha(0x111514, 0.88f * alpha), 0.92f * alpha);
		SdfRenderer.outline(g, dx, dy, cw, ch, 12f * s, CrolDraw.withAlpha(0xFFFFFF, 0.10f * alpha));

		// Rounded head avatar on left
		float headSz = 34f * s;
		float hx = dx + 7f * s;
		float hy = dy + (ch - headSz) * 0.5f;
		Identifier skin = null;
		if (target instanceof AbstractClientPlayer acp) {
			try {
				skin = acp.getSkin().body().texturePath();
			} catch (Throwable ignored) {
			}
		}
		if (skin != null) {
			SdfRenderer.head(g, skin, hx, hy, headSz, 7f * s, CrolDraw.withAlpha(0xFFFFFF, alpha));
		} else {
			SdfRenderer.rect(g, hx, hy, headSz, headSz, 7f * s, CrolDraw.withAlpha(ThemeManager.accentRgb(), 0.85f * alpha));
			String initial = target.getName().getString().isEmpty() ? "?" : target.getName().getString().substring(0, 1).toUpperCase();
			MsdfText.drawBoldCentered(g, initial, hx + headSz * 0.5f, hy + 11f * s, 12f * s, CrolDraw.withAlpha(0xFFFFFF, alpha));
		}

		// Right content area
		float rx = hx + headSz + 8f * s;
		float rw = cw - (rx - dx) - 9f * s;

		String name = target.getName().getString();
		if (target == mc.player) name = StreamerHide.maskName(name);
		if (name.length() > 12) name = name.substring(0, 12);

		float hp = Math.max(0f, target.getHealth());
		float maxHp = Math.max(1f, target.getMaxHealth());
		float hpFrac = Math.min(1f, hp / maxHp);
		hpAnim = AnimUtil.approach(hpAnim, hpFrac, 18f);

		String hpText = Math.round(hp) + " HP";
		int hpColor = hpFrac > 0.55f ? 0x56D679 : (hpFrac > 0.28f ? 0xF5C242 : 0xFF5A5F);

		MsdfText.drawBold(g, name, rx, dy + 8f * s, 8.6f * s, CrolDraw.withAlpha(0xF2F5F3, alpha));
		MsdfText.drawBold(g, hpText, rx + rw - MsdfText.widthBold(hpText, 8.0f * s), dy + 8.5f * s, 8.0f * s, CrolDraw.withAlpha(hpColor, alpha));

		// Armor & held items row (matches screenshot)
		if (showItems.isEnabled()) {
			EquipmentSlot[] slots = {
				EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
				EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
			};
			float ix = rx;
			float iy = dy + 19f * s;
			for (int i = 0; i < slots.length; i++) {
				ItemStack stack = target.getItemBySlot(slots[i]);
				if (i == 4) ix += 10f * s;
				if (!stack.isEmpty()) {
					g.renderItem(stack, Math.round(ix), Math.round(iy));
				}
				ix += 15f * s;
			}
		}

		// Smooth rounded blue/accent HP bar pill at bottom
		float barH = 5.5f * s;
		float barY = dy + ch - 11.5f * s;
		SdfRenderer.rect(g, rx, barY, rw, barH, barH * 0.5f, CrolDraw.withAlpha(0xFFFFFF, 0.14f * alpha));
		SdfRenderer.rect(g, rx, barY, Math.max(barH, rw * hpAnim), barH, barH * 0.5f, CrolDraw.withAlpha(0x4C8DF6, alpha));
	}
}
