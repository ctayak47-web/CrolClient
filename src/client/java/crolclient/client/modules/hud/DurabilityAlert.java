package crolclient.client.modules.hud;

import crolclient.client.anim.ToastManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class DurabilityAlert extends Module {
	public final NumberSetting threshold = add(new NumberSetting("Threshold %", 15, 5, 40, 1, "%"));
	public final NumberSetting cooldown = add(new NumberSetting("Cooldown", 12, 4, 45, 1, "s"));
	public final BooleanSetting armor = add(new BooleanSetting("Armor", true));
	public final BooleanSetting hands = add(new BooleanSetting("Tools/Hands", true));

	private final Map<EquipmentSlot, Long> lastAlert = new HashMap<>();

	public DurabilityAlert() {
		super("DurabilityAlert", "DynamicIsland toast when armor or tool is low", Category.HUD, true);
	}

	public static DurabilityAlert instance() {
		return ModuleManager.get(DurabilityAlert.class);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) return;
		long now = System.currentTimeMillis();
		long cdMs = (long) (cooldown.get() * 1000.0);
		double limit = threshold.get() / 100.0;

		if (armor.isEnabled()) {
			checkSlot(mc, EquipmentSlot.HEAD, "Helmet", limit, now, cdMs);
			checkSlot(mc, EquipmentSlot.CHEST, "Chestplate", limit, now, cdMs);
			checkSlot(mc, EquipmentSlot.LEGS, "Leggings", limit, now, cdMs);
			checkSlot(mc, EquipmentSlot.FEET, "Boots", limit, now, cdMs);
		}
		if (hands.isEnabled()) {
			checkSlot(mc, EquipmentSlot.MAINHAND, "Mainhand", limit, now, cdMs);
			checkSlot(mc, EquipmentSlot.OFFHAND, "Offhand", limit, now, cdMs);
		}
	}

	private void checkSlot(Minecraft mc, EquipmentSlot slot, String label, double limit, long now, long cdMs) {
		ItemStack st = mc.player.getItemBySlot(slot);
		if (st.isEmpty() || !st.isDamageableItem()) return;
		int max = st.getMaxDamage();
		if (max <= 0) return;
		int rem = max - st.getDamageValue();
		double frac = rem / (double) max;
		if (frac > limit) return;
		long prev = lastAlert.getOrDefault(slot, 0L);
		if (now - prev < cdMs) return;
		lastAlert.put(slot, now);
		int pct = Math.max(1, (int) Math.round(frac * 100.0));
		ToastManager.show(ToastManager.Type.WARNING, "Low Durability", label + ": " + pct + "% (" + rem + ")", 2800L);
	}
}
