package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public class JumpCircle extends Module {
	public record Circle(Vec3 pos, long bornMs, float maxRadius) {}
	private static JumpCircle INSTANCE;
	private static final List<Circle> CIRCLES = new ArrayList<>();
	private boolean wasOnGround = true;

	public final NumberSetting radius = add(new NumberSetting("Radius", 1.8, 0.8, 4.0, 0.1));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.4, 2.5, 0.1));
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));

	public JumpCircle() {
		super("JumpCircle", "Expanding ground ring on jump (quad strip)", Category.RENDER);
		INSTANCE = this;
	}

	public static JumpCircle instance() { return INSTANCE; }
	public static List<Circle> circles() { return CIRCLES; }

	@Override
	public void onTick() {
		if (mc == null || mc.player == null) return;
		boolean onGround = mc.player.onGround();
		if (wasOnGround && !onGround && mc.player.getDeltaMovement().y > 0.1) {
			CIRCLES.add(new Circle(mc.player.position(), System.currentTimeMillis(), radius.getFloat()));
			if (CIRCLES.size() > 8) CIRCLES.remove(0);
		}
		wasOnGround = onGround;
		long lifeMs = (long) (1100.0 / Math.max(0.2, speed.get()));
		long now = System.currentTimeMillis();
		Iterator<Circle> it = CIRCLES.iterator();
		while (it.hasNext()) {
			if (now - it.next().bornMs() > lifeMs) it.remove();
		}
	}

	@Override protected void onDisable() { CIRCLES.clear(); }
}
