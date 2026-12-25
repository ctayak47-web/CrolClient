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
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/**
 * CosmeticsCatalog: equips any of the 49 extracted chara cosmetic items
 * (13 Hats, 13 Wings, 11 Bodywear, 12 Pets) using their bundled preview sprites
 * projected safely in world-space via WorldFx.project (MobileGlues-safe).
 */
public final class CosmeticsCatalogModule extends Module {
	public final ModeSetting hat = add(new ModeSetting(
		"Hat", "None",
		"None", "Dark Hat", "Armadillo Hat", "Camel Hat", "Chicken Hat", "Frog Hat",
		"Sheep Hat", "Fluger Hat", "Hat Mask", "Penguin Hat", "Bear Hat", "Frog Hat 2", "Leaf Hat", "Nimb"
	));
	public final ModeSetting wings = add(new ModeSetting(
		"Wings", "None",
		"None", "Dark Wings", "Ghoul Wings", "Classic Wings", "Vulcano Wings", "Angel Wings",
		"Baby Dragon", "Dragon Blue", "Spider Wings", "Easter Wings", "Fluger Wings", "Trident Wings", "Wota Wings", "Rocker Wings"
	));
	public final ModeSetting bodywear = add(new ModeSetting(
		"Bodywear", "None",
		"None", "Katana Back", "Backpack 1", "Backpack 2", "Backpack 3", "Backpack 4",
		"Backpack 5", "Backpack 6", "Backpack 7", "Backpack 8", "Backpack 9", "Frog Backpack"
	));
	public final ModeSetting pet = add(new ModeSetting(
		"Pet", "None",
		"None", "Cake Pet", "Pet 1", "Pet 2", "Pet 3", "Pet 4",
		"Angel Pet", "Demon Pet", "Radish Pet", "Fluger Pet", "Diamond Pet", "Akvi4 Pet", "Bee"
	));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 1.8, 0.05));
	public final BooleanSetting onlyThirdPerson = add(new BooleanSetting("Only 3rd Person", true));

	private static final Map<String, String> HAT_IDS = new HashMap<>();
	private static final Map<String, String> WINGS_IDS = new HashMap<>();
	private static final Map<String, String> BODY_IDS = new HashMap<>();
	private static final Map<String, String> PET_IDS = new HashMap<>();
	private static final Map<String, Identifier> TEX_CACHE = new HashMap<>();

	static {
		HAT_IDS.put("Dark Hat", "125");
		HAT_IDS.put("Armadillo Hat", "48");
		HAT_IDS.put("Camel Hat", "49");
		HAT_IDS.put("Chicken Hat", "50");
		HAT_IDS.put("Frog Hat", "53");
		HAT_IDS.put("Sheep Hat", "57");
		HAT_IDS.put("Fluger Hat", "80");
		HAT_IDS.put("Hat Mask", "85");
		HAT_IDS.put("Penguin Hat", "88");
		HAT_IDS.put("Bear Hat", "92");
		HAT_IDS.put("Frog Hat 2", "96");
		HAT_IDS.put("Leaf Hat", "97");
		HAT_IDS.put("Nimb", "98");

		WINGS_IDS.put("Dark Wings", "123");
		WINGS_IDS.put("Ghoul Wings", "124");
		WINGS_IDS.put("Classic Wings", "136");
		WINGS_IDS.put("Vulcano Wings", "25");
		WINGS_IDS.put("Angel Wings", "61");
		WINGS_IDS.put("Baby Dragon", "62");
		WINGS_IDS.put("Dragon Blue", "63");
		WINGS_IDS.put("Spider Wings", "64");
		WINGS_IDS.put("Easter Wings", "65");
		WINGS_IDS.put("Fluger Wings", "82");
		WINGS_IDS.put("Trident Wings", "86");
		WINGS_IDS.put("Wota Wings", "91");
		WINGS_IDS.put("Rocker Wings", "99");

		BODY_IDS.put("Katana Back", "137");
		BODY_IDS.put("Backpack 1", "36");
		BODY_IDS.put("Backpack 2", "37");
		BODY_IDS.put("Backpack 3", "38");
		BODY_IDS.put("Backpack 4", "39");
		BODY_IDS.put("Backpack 5", "40");
		BODY_IDS.put("Backpack 6", "41");
		BODY_IDS.put("Backpack 7", "42");
		BODY_IDS.put("Backpack 8", "43");
		BODY_IDS.put("Backpack 9", "44");
		BODY_IDS.put("Frog Backpack", "95");

		PET_IDS.put("Cake Pet", "126");
		PET_IDS.put("Pet 1", "132");
		PET_IDS.put("Pet 2", "133");
		PET_IDS.put("Pet 3", "134");
		PET_IDS.put("Pet 4", "135");
		PET_IDS.put("Angel Pet", "45");
		PET_IDS.put("Demon Pet", "46");
		PET_IDS.put("Radish Pet", "47");
		PET_IDS.put("Fluger Pet", "81");
		PET_IDS.put("Diamond Pet", "84");
		PET_IDS.put("Akvi4 Pet", "90");
		PET_IDS.put("Bee", "93");
	}

	private double petX, petY, petZ;
	private boolean petInit;

	public CosmeticsCatalogModule() {
		super("CosmeticsPack", "49 hats, wings, backpacks & pets", Category.COSMETICS);
	}

	public static CosmeticsCatalogModule instance() {
		return ModuleManager.get(CosmeticsCatalogModule.class);
	}

	private static Identifier sprite(String folder, String id) {
		String key = folder + "/" + id;
		return TEX_CACHE.computeIfAbsent(key, k -> Ids.id("cosmetic/chara/" + k + "/preview.png"));
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null) {
			petInit = false;
			return;
		}
		if (onlyThirdPerson.get() && mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		Player p = mc.player;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double px = Easing.lerp((float) p.xo, (float) p.getX(), pt);
		double py = Easing.lerp((float) p.yo, (float) p.getY(), pt);
		double pz = Easing.lerp((float) p.zo, (float) p.getZ(), pt);
		double yaw = Math.toRadians(Easing.lerp(p.yBodyRotO, p.yBodyRot, pt));
		float sc = scale.getFloat();

		// Hat on top of head
		String hatId = HAT_IDS.get(hat.get());
		if (hatId != null) {
			drawSprite(g, sprite("hat", hatId), px, py + p.getBbHeight() + (p.isCrouching() ? 0.08 : 0.18), pz, 230f * sc);
		}

		// Wings behind back
		String wingsId = WINGS_IDS.get(wings.get());
		if (wingsId != null) {
			double wx = px + Math.sin(yaw) * 0.28;
			double wz = pz - Math.cos(yaw) * 0.28;
			drawSprite(g, sprite("wings", wingsId), wx, py + p.getBbHeight() * 0.68, wz, 340f * sc);
		}

		// Bodywear (backpack / katana) behind torso
		String bodyId = BODY_IDS.get(bodywear.get());
		if (bodyId != null) {
			double bx = px + Math.sin(yaw) * 0.26;
			double bz = pz - Math.cos(yaw) * 0.26;
			drawSprite(g, sprite("bodywear", bodyId), bx, py + p.getBbHeight() * 0.56, bz, 220f * sc);
		}

		// Pet floating beside shoulder with smooth follow
		String petId = PET_IDS.get(pet.get());
		if (petId != null) {
			double bob = Math.sin(System.nanoTime() * 1.0e-9 * 2.6) * 0.12;
			double tx = px + Math.cos(yaw) * 0.85 + Math.sin(yaw) * 0.25;
			double ty = py + p.getBbHeight() * 0.92 + bob;
			double tz = pz + Math.sin(yaw) * 0.85 - Math.cos(yaw) * 0.25;
			if (!petInit) {
				petX = tx;
				petY = ty;
				petZ = tz;
				petInit = true;
			}
			float k = Math.min(1f, dt * 6.5f);
			petX = Easing.lerp((float) petX, (float) tx, k);
			petY = Easing.lerp((float) petY, (float) ty, k);
			petZ = Easing.lerp((float) petZ, (float) tz, k);
			drawSprite(g, sprite("pet", petId), petX, petY, petZ, 175f * sc);
		} else {
			petInit = false;
		}
	}

	private static void drawSprite(GuiGraphics g, Identifier tex, double wx, double wy, double wz, float basePx) {
		float[] pr = WorldFx.project(wx, wy, wz);
		if (pr == null || pr[2] > 48f) {
			return;
		}
		float sz = Math.max(12f, Math.min(160f, basePx / Math.max(1f, pr[2])));
		Draw.image(g, tex, pr[0] - sz * 0.5f, pr[1] - sz * 0.5f, sz, sz, 0f, Theme.withAlpha(0xFFFFFF, 0.98f));
	}
}
