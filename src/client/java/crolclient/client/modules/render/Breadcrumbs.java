package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class Breadcrumbs extends Module {
	private static final List<Vec3> POINTS = new CopyOnWriteArrayList<>();

	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));
	public final NumberSetting maxPoints = add(new NumberSetting("Length", 40, 10, 100, 5));

	public Breadcrumbs() {
		super("Breadcrumbs", "Glowing 3D footstep markers behind player", Category.RENDER, false);
	}

	public static Breadcrumbs instance() {
		return ModuleManager.get(Breadcrumbs.class);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) return;
		Vec3 cur = mc.player.position().add(0, 0.08, 0);
		if (POINTS.isEmpty() || POINTS.get(POINTS.size() - 1).distanceToSqr(cur) > 0.28) {
			POINTS.add(cur);
			int limit = (int) maxPoints.get();
			while (POINTS.size() > limit) POINTS.remove(0);
		}
	}

	public static List<Vec3> points() {
		return POINTS;
	}
}
