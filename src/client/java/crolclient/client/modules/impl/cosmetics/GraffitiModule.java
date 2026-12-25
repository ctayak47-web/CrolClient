package crolclient.client.modules.impl.cosmetics;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Ids;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Graffiti: stamps any of the 12 bundled graffiti PNGs onto blocks in front of you,
 * projected via WorldFx.project (MobileGlues-safe).
 */
public final class GraffitiModule extends Module {
	public record Stamp(String texName, double x, double y, double z, float size, String dimension) {
	}

	public final ModeSetting image = add(new ModeSetting(
		"Art", "angel_kitty",
		"angel_kitty", "cat_cup", "cat_pair", "cat_suit", "charavisual_byctit",
		"cool_guy", "einstein", "face_mask", "god_mode", "i_am_cool", "red_eyes_guy", "socrates"
	));
	public final NumberSetting size = add(new NumberSetting("Size", 1.2, 0.5, 3.0, 0.1));
	public final BooleanSetting placeNow = add(new BooleanSetting("Place Now", false));
	public final BooleanSetting clearAll = add(new BooleanSetting("Clear All", false));

	private static final List<Stamp> STAMPS = new ArrayList<>();
	private static final Map<String, Identifier> TEX_CACHE = new HashMap<>();

	public GraffitiModule() {
		super("Graffiti", "Stamp 12 graffiti arts on blocks", Category.COSMETICS);
	}

	public static GraffitiModule instance() {
		return ModuleManager.get(GraffitiModule.class);
	}

	private static Identifier tex(String name) {
		return TEX_CACHE.computeIfAbsent(name, n -> Ids.id("textures/graffiti/graffiti_" + n + ".png"));
	}

	@Override
	protected void onTick() {
		if (clearAll.get()) {
			STAMPS.clear();
			clearAll.set(false);
		}
		if (placeNow.get()) {
			placeNow.set(false);
			if (mc.player == null || mc.level == null) {
				return;
			}
			double sx = mc.player.getX();
			double sy = mc.player.getY() + 1.2;
			double sz = mc.player.getZ();
			if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
				sx = hit.getLocation().x;
				sy = hit.getLocation().y;
				sz = hit.getLocation().z;
			}
			STAMPS.add(new Stamp(image.get(), sx, sy, sz, size.getFloat(), mc.level.dimension().toString()));
			while (STAMPS.size() > 24) {
				STAMPS.remove(0);
			}
		}
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null || STAMPS.isEmpty()) {
			return;
		}
		String dim = mc.level.dimension().toString();
		for (Stamp s : STAMPS) {
			if (!s.dimension.equals(dim)) {
				continue;
			}
			float[] pr = WorldFx.project(s.x, s.y, s.z);
			if (pr == null || pr[2] > 48f) {
				continue;
			}
			float px = Math.max(12f, Math.min(180f, (260f * s.size) / Math.max(1f, pr[2])));
			Draw.image(g, tex(s.texName), pr[0] - px * 0.5f, pr[1] - px * 0.5f, px, px, 2f, Theme.withAlpha(0xFFFFFF, 0.94f));
		}
	}
}
