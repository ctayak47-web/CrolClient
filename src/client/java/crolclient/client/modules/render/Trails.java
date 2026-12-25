package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.phys.Vec3;

public class Trails extends Module {
	public record Point(Vec3 pos, long timeMs) {}
	private static Trails INSTANCE;
	private static final Deque<Point> POINTS = new ArrayDeque<>();

	public final ModeSetting mode = add(new ModeSetting("Style", "Ribbon", "Ribbon", "Particles"));
	public final NumberSetting length = add(new NumberSetting("Length", 24.0, 8.0, 60.0, 2.0));
	public final NumberSetting width = add(new NumberSetting("Width", 0.28, 0.08, 0.80, 0.02));
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));

	public Trails() {
		super("Trails", "Smooth quad-strip trail following player movement", Category.RENDER);
		INSTANCE = this;
	}

	public static Trails instance() { return INSTANCE; }
	public static Deque<Point> points() { return POINTS; }

	@Override
	public void onTick() {
		if (mc == null || mc.player == null) return;
		Vec3 p = mc.player.position().add(0, 0.15, 0);
		if (POINTS.isEmpty() || POINTS.peekLast().pos().distanceToSqr(p) > 0.01) {
			POINTS.addLast(new Point(p, System.currentTimeMillis()));
		}
		int max = length.getInt();
		while (POINTS.size() > max) POINTS.pollFirst();
		long cutoff = System.currentTimeMillis() - 1500L;
		while (!POINTS.isEmpty() && POINTS.peekFirst().timeMs() < cutoff) POINTS.pollFirst();
	}

	@Override protected void onDisable() { POINTS.clear(); }
}
