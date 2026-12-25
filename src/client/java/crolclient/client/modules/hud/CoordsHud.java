package crolclient.client.modules.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class CoordsHud extends Module {
	public final BooleanSetting showNether = add(new BooleanSetting("Nether Coords", true));
	public final BooleanSetting showFacing = add(new BooleanSetting("Facing", true));
	public final BooleanSetting showBiome = add(new BooleanSetting("Biome", true));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.75, 1.35, 0.05, "x"));

	private float lastW = 148f;
	private float lastH = 30f;

	public CoordsHud() {
		super("Coords", "Coordinates, Nether conversion, facing & biome pill", Category.HUD, false);
		HudManager.register(new HudElement("Coords", this, 8f, 180f) {
			@Override public float width() { return lastW * scale.getFloat(); }
			@Override public float height() { return lastH * scale.getFloat(); }
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				renderCoords(g, dx, dy, alpha);
			}
		});
	}

	private void renderCoords(GuiGraphics g, float dx, float dy, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) return;
		float s = scale.getFloat();
		float font = 8.4f * s;
		float small = 7.4f * s;

		int x = (int) Math.floor(mc.player.getX());
		int y = (int) Math.floor(mc.player.getY());
		int z = (int) Math.floor(mc.player.getZ());
		String line1 = x + "  " + y + "  " + z;
		if (showFacing.isEnabled()) {
			line1 += "  [" + facing(mc.player.getYRot()) + "]";
		}

		StringBuilder sub = new StringBuilder();
		if (showNether.isEnabled()) {
			boolean inNether = mc.level.dimension() == Level.NETHER;
			int ox = inNether ? x * 8 : x / 8;
			int oz = inNether ? z * 8 : z / 8;
			sub.append(inNether ? "O: " : "N: ").append(ox).append(", ").append(oz);
		}
		if (showBiome.isEnabled()) {
			BlockPos bp = BlockPos.containing(mc.player.getX(), mc.player.getY(), mc.player.getZ());
			String biome = mc.level.getBiome(bp).unwrapKey()
				.map(k -> prettifyBiome(k.identifier().getPath()))
				.orElse("");
			if (!biome.isEmpty()) {
				if (!sub.isEmpty()) sub.append("  •  ");
				sub.append(biome);
			}
		}

		String line2 = sub.toString();
		float w = Math.max(MsdfText.width(line1, font), line2.isEmpty() ? 0f : MsdfText.width(line2, small)) + 16f * s;
		float h = line2.isEmpty() ? 20f * s : 31f * s;
		lastW = w / s;
		lastH = h / s;

		CrolDraw.glassPanel(g, dx, dy, w, h, 6f * s, alpha);
		MsdfText.drawBold(g, line1, dx + 8f * s, dy + 5.2f * s, font, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		if (!line2.isEmpty()) {
			MsdfText.draw(g, line2, dx + 8f * s, dy + 17.5f * s, small, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
		}
	}

	private static String facing(float yaw) {
		float n = ((yaw % 360f) + 360f) % 360f;
		String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
		return dirs[Math.round(n / 45f) % 8];
	}

	private static String prettifyBiome(String raw) {
		if (raw == null || raw.isEmpty()) return "";
		String[] parts = raw.split("_");
		StringBuilder sb = new StringBuilder();
		for (String p : parts) {
			if (p.isEmpty()) continue;
			if (!sb.isEmpty()) sb.append(' ');
			sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
		}
		return sb.toString();
	}
}
