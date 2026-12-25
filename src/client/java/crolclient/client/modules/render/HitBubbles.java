package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.phys.Vec3;

public final class HitBubbles extends Module {
	public record Bubble(Vec3 pos, long bornMs) {}
	private static final List<Bubble> BUBBLES = new CopyOnWriteArrayList<>();

	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.75, 0.3, 1.5, 0.05));

	public HitBubbles() {
		super("Hit Bubbles", "Expanding 3D ring on entity hits", Category.RENDER, false);
	}

	public static HitBubbles instance() {
		return ModuleManager.get(HitBubbles.class);
	}

	public static void spawn(Vec3 pos) {
		HitBubbles hb = instance();
		if (hb == null || !hb.enabled || pos == null) return;
		BUBBLES.add(new Bubble(pos, System.currentTimeMillis()));
		if (BUBBLES.size() > 12) BUBBLES.remove(0);
	}

	public static List<Bubble> bubbles() {
		long now = System.currentTimeMillis();
		BUBBLES.removeIf(b -> now - b.bornMs() > 650L);
		return BUBBLES;
	}
}
