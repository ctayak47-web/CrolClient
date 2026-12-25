package crolclient.client.theme;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages the 24 bundled 64x64 Minecraft skins in CrolClient's catalog,
 * persistence, category filtering, and crisp multi-part UV preview rendering.
 */
public final class SkinCatalogManager {
	public record SkinEntry(int id, String name, String style, Identifier texture) {}

	public static final String[] STYLES = {"All", "Hoodie", "Visor", "Mask", "Hood", "Crown"};

	private static final String[][] META = {
		{"Emerald Hacker", "Hoodie"},
		{"Shadow Ninja", "Mask"},
		{"Cyber Neon", "Visor"},
		{"Obsidian Mage", "Hood"},
		{"Arctic Ghost", "Hoodie"},
		{"Blood Moon", "Mask"},
		{"Golden King", "Crown"},
		{"Forest Druid", "Hood"},
		{"Void Walker", "Visor"},
		{"Mint Reaper", "Mask"},
		{"Crimson Rogue", "Hoodie"},
		{"Solar Knight", "Crown"},
		{"Frost Byte", "Visor"},
		{"Toxic Slime", "Hoodie"},
		{"Galaxy Pulse", "Visor"},
		{"Sunset Samurai", "Mask"},
		{"Moss Golem", "Hood"},
		{"Monochrome", "Hoodie"},
		{"Amber Fox", "Crown"},
		{"Abyss Diver", "Visor"},
		{"Plum Phantom", "Mask"},
		{"Olive SpecOps", "Hoodie"},
		{"Diamond Core", "Crown"},
		{"Matrix Ghost", "Visor"}
	};

	private static final List<SkinEntry> ALL = new ArrayList<>();
	private static final Path SAVE_PATH = FabricLoader.getInstance().getConfigDir()
		.resolve("crolclient").resolve("skin.txt");

	private static int selectedId = -1; // -1 = vanilla default
	private static boolean loaded = false;

	static {
		for (int i = 0; i < META.length; i++) {
			Identifier tex = Identifier.fromNamespaceAndPath("crolclient", "textures/skins/skin_" + i + ".png");
			ALL.add(new SkinEntry(i, META[i][0], META[i][1], tex));
		}
	}

	private SkinCatalogManager() {
	}

	private static void ensureLoaded() {
		if (loaded) return;
		loaded = true;
		try {
			if (Files.exists(SAVE_PATH)) {
				int id = Integer.parseInt(Files.readString(SAVE_PATH, StandardCharsets.UTF_8).trim());
				if (id >= -1 && id < ALL.size()) {
					selectedId = id;
				}
			}
		} catch (Exception ignored) {
			selectedId = -1;
		}
	}

	public static List<SkinEntry> all() {
		return ALL;
	}

	public static List<SkinEntry> filter(String style) {
		if (style == null || style.equalsIgnoreCase("All")) return ALL;
		List<SkinEntry> out = new ArrayList<>();
		for (SkinEntry e : ALL) {
			if (e.style.equalsIgnoreCase(style)) out.add(e);
		}
		return out;
	}

	public static int selectedId() {
		ensureLoaded();
		return selectedId;
	}

	public static SkinEntry selected() {
		ensureLoaded();
		if (selectedId < 0 || selectedId >= ALL.size()) return null;
		return ALL.get(selectedId);
	}

	public static void select(int id) {
		ensureLoaded();
		selectedId = (id >= 0 && id < ALL.size()) ? id : -1;
		try {
			Files.createDirectories(SAVE_PATH.getParent());
			Files.writeString(SAVE_PATH, Integer.toString(selectedId), StandardCharsets.UTF_8);
		} catch (Exception ignored) {
		}
	}

	/**
	 * Draws a crisp scaled Minecraft character preview directly from the 64x64 skin UV atlas.
	 * Uses exact standard Java Edition skin coordinates for head, hat layer, torso, arms, and legs.
	 */
	public static void drawFullBodyPreview(GuiGraphics g, Identifier tex, int cx, int topY, int scale, boolean back) {
		int s = Math.max(2, scale);
		int headW = 8 * s;
		int torsoW = 8 * s;
		int torsoH = 12 * s;
		int armW = 4 * s;
		int legW = 4 * s;
		int legH = 12 * s;

		int headX = cx - headW / 2;
		int headY = topY;
		int torsoX = cx - torsoW / 2;
		int torsoY = headY + headW;
		int legY = torsoY + torsoH;

		// Head (front: 8,8; back: 24,8) + hat overlay (+32 on X)
		int hu = back ? 24 : 8;
		g.blit(RenderPipelines.GUI_TEXTURED, tex, headX, headY, hu, 8f, headW, headW, 8, 8, 64, 64);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, headX - s / 2, headY - s / 2, hu + 32, 8f, headW + s, headW + s, 8, 8, 64, 64);

		// Torso (front: 20,20; back: 32,20)
		int tu = back ? 32 : 20;
		g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX, torsoY, tu, 20f, torsoW, torsoH, 8, 12, 64, 64);

		// Arms
		if (!back) {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX - armW, torsoY, 44f, 20f, armW, torsoH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX + torsoW, torsoY, 36f, 52f, armW, torsoH, 4, 12, 64, 64);
		} else {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX - armW, torsoY, 44f, 52f, armW, torsoH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX + torsoW, torsoY, 52f, 20f, armW, torsoH, 4, 12, 64, 64);
		}

		// Legs
		if (!back) {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX, legY, 4f, 20f, legW, legH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX + legW, legY, 20f, 52f, legW, legH, 4, 12, 64, 64);
		} else {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX, legY, 28f, 52f, legW, legH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX + legW, legY, 12f, 20f, legW, legH, 4, 12, 64, 64);
		}
	}

	/**
	 * Draws a compact card thumbnail (head + hat overlay).
	 */
	public static void drawHeadPreview(GuiGraphics g, Identifier tex, int x, int y, int size) {
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 8f, 8f, size, size, 8, 8, 64, 64);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x - 1, y - 1, 40f, 8f, size + 2, size + 2, 8, 8, 64, 64);
	}
}
