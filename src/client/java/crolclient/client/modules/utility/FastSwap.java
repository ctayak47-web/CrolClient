package crolclient.client.modules.utility;

import crolclient.client.anim.ToastManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class FastSwap extends Module {
	public final ModeSetting target = add(new ModeSetting("Target", "Totem", "Totem", "Shield", "GApple", "Crystal"));
	public final BooleanSetting touchButton = add(new BooleanSetting("Touch Button", true));
	private long lastSwapMs;

	public FastSwap() {
		super("FastSwap", "One-tap offhand swap button for Zalith & Android", Category.UTILITY, false);
	}

	public static FastSwap instance() {
		return ModuleManager.get(FastSwap.class);
	}

	private Item wantedItem() {
		return switch (target.get()) {
			case "Shield" -> Items.SHIELD;
			case "GApple" -> Items.GOLDEN_APPLE;
			case "Crystal" -> Items.END_CRYSTAL;
			default -> Items.TOTEM_OF_UNDYING;
		};
	}

	public void triggerSwap() {
		long now = System.currentTimeMillis();
		if (now - lastSwapMs < 220L) return;
		lastSwapMs = now;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.gameMode == null) return;
		Item want = wantedItem();
		if (mc.player.getOffhandItem().is(want)) {
			ToastManager.show(ToastManager.Type.INFO, "FastSwap", "Already in offhand", 1200L);
			return;
		}
		Inventory inv = mc.player.getInventory();
		int found = -1;
		for (int i = 0; i < 36; i++) {
			if (inv.getItem(i).is(want)) {
				found = i;
				break;
			}
		}
		if (found < 0) {
			ToastManager.show(ToastManager.Type.WARNING, "FastSwap", target.get() + " not found", 1500L);
			return;
		}
		int containerSlot = found < 9 ? (found + 36) : found;
		mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, containerSlot, 40, ClickType.SWAP, mc.player);
		ToastManager.show(ToastManager.Type.ENABLE, "FastSwap", target.get() + " -> offhand", 1300L);
	}

	public static void renderTouchButton(GuiGraphics g, int sw, int sh) {
		FastSwap fs = instance();
		if (fs == null || !fs.enabled || !fs.touchButton.isEnabled()) return;
		float size = 34f;
		float x = sw - size - 14f;
		float y = sh * 0.56f;
		CrolDraw.glassPanel(g, x, y, size, size, 9f, 0.92f);
		SdfRenderer.outline(g, x, y, size, size, 9f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.72f));
		String lbl = fs.target.get().length() > 3 ? fs.target.get().substring(0, 3).toUpperCase() : fs.target.get().toUpperCase();
		float tw = MsdfText.width(lbl, 7.6f);
		MsdfText.drawBold(g, lbl, x + (size - tw) * 0.5f, y + (size - 7.6f) * 0.5f, 7.6f, ThemeManager.textPrimary());
	}

	public static boolean handleTouchClick(double mx, double my, int sw, int sh) {
		FastSwap fs = instance();
		if (fs == null || !fs.enabled || !fs.touchButton.isEnabled()) return false;
		float size = 34f;
		float x = sw - size - 14f;
		float y = sh * 0.56f;
		if (mx >= x && mx <= x + size && my >= y && my <= y + size) {
			fs.triggerSwap();
			return true;
		}
		return false;
	}
}
