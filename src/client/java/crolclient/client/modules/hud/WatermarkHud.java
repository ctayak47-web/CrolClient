package crolclient.client.modules.hud;

import crolclient.client.anim.RollingText;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public class WatermarkHud extends Module {
	public final BooleanSetting showLogo = add(new BooleanSetting("Logo", true));
	public final BooleanSetting showFps = add(new BooleanSetting("FPS", true));
	public final BooleanSetting showPing = add(new BooleanSetting("Ping", true));
	public final BooleanSetting showCoords = add(new BooleanSetting("Coords", true));
	public final BooleanSetting showMemory = add(new BooleanSetting("Memory", false));
	public final BooleanSetting showDividers = add(new BooleanSetting("Dividers", true));
	public final BooleanSetting showGlow = add(new BooleanSetting("Glow", true));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.75, 1.35, 0.05, "x"));

	private static final Identifier ICON_FPS = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/widgets/icons/fps.png");
	private static final Identifier ICON_PING = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/widgets/icons/ping.png");
	private static final Identifier ICON_COORDS = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/widgets/icons/coords.png");
	private static final Identifier ICON_MEM = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/widgets/icons/memory.png");
	private final RollingText fpsText = new RollingText();
	private final RollingText pingText = new RollingText();
	private final RollingText memText = new RollingText();
	private float lastW = 140f;

	public WatermarkHud() {
		super("Watermark", "Top-left glass bar with RollingText metrics", Category.HUD);
		HudManager.register(new HudElement("Watermark", this, 8f, 6f) {
			@Override public float width() { return lastW * scale.getFloat(); }
			@Override public float height() { return 22f * scale.getFloat(); }
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				renderBar(g, dx, dy, alpha);
			}
		});
	}

	@Override protected boolean defaultEnabled() { return true; }

	private void renderBar(GuiGraphics g, float dx, float dy, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		int fps = mc != null ? mc.getFps() : 0;
		int ping = 0;
		if (mc != null && mc.player != null && mc.getConnection() != null) {
			PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			if (info != null) ping = info.getLatency();
		}
		Runtime rt = Runtime.getRuntime();
		long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);

		fpsText.set(String.valueOf(fps));
		pingText.set(ping + "ms");
		memText.set(usedMb + "MB");

		List<String> labels = new ArrayList<>();
		if (showLogo.isEnabled()) labels.add("CrolClient");
		if (showFps.isEnabled()) labels.add(fpsText.get() + " fps");
		if (showPing.isEnabled()) labels.add(pingText.get());
		if (showCoords.isEnabled() && mc != null && mc.player != null) {
			labels.add((int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ());
		}
		if (showMemory.isEnabled()) labels.add(memText.get());
		if (labels.isEmpty()) labels.add("CrolClient");

		float s = scale.getFloat();
		float fontSize = 8.8f * s;
		float padX = 9f * s;
		float gap = 8f * s;
		float total = padX * 2f;
		for (int i = 0; i < labels.size(); i++) {
			total += MsdfText.width(labels.get(i), fontSize);
			if (i < labels.size() - 1) total += gap + (showDividers.isEnabled() ? 5f * s : 0f);
		}
		lastW = total / s;
		float h = 22f * s;
		float r = ThemeManager.effectiveRadius(h);

		if (showGlow.isEnabled()) {
			CrolDraw.glow(g, dx, dy, total, h, r, ThemeManager.accentStartRgb(), 0.20f * alpha);
		}
		CrolDraw.glassPanel(g, dx, dy, total, h, r, alpha);

		float cx = dx + padX;
		float ty = dy + (h - fontSize) * 0.5f;
		int primary = CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha);
		int muted = CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha);
		int idx = 0;

		if (showLogo.isEnabled()) {
			MsdfText.drawBold(g, "CrolClient", cx, ty, fontSize, primary);
			cx += MsdfText.width("CrolClient", fontSize);
			idx++;
		}
		if (showFps.isEnabled()) {
			cx = drawSep(g, cx, dy, h, gap, s, idx > 0, alpha);
			fpsText.draw(g, cx, ty, fontSize, primary);
			cx += fpsText.width(fontSize);
			MsdfText.draw(g, " fps", cx, ty, fontSize, muted);
			cx += MsdfText.width(" fps", fontSize);
			idx++;
		}
		if (showPing.isEnabled()) {
			cx = drawSep(g, cx, dy, h, gap, s, idx > 0, alpha);
			pingText.draw(g, cx, ty, fontSize, primary);
			cx += pingText.width(fontSize);
			idx++;
		}
		if (showCoords.isEnabled() && mc != null && mc.player != null) {
			cx = drawSep(g, cx, dy, h, gap, s, idx > 0, alpha);
			String c = (int) mc.player.getX() + " " + (int) mc.player.getY() + " " + (int) mc.player.getZ();
			MsdfText.draw(g, c, cx, ty, fontSize, muted);
			cx += MsdfText.width(c, fontSize);
			idx++;
		}
		if (showMemory.isEnabled()) {
			cx = drawSep(g, cx, dy, h, gap, s, idx > 0, alpha);
			memText.draw(g, cx, ty, fontSize, muted);
		}
	}

	private float drawSep(GuiGraphics g, float cx, float dy, float h, float gap, float s, boolean need, float alpha) {
		if (!need) return cx;
		if (showDividers.isEnabled()) {
			SdfRenderer.rect(g, cx + gap * 0.5f, dy + 6f * s, 1f, h - 12f * s, 0.5f, CrolDraw.withAlpha(0xFFFFFF, 0.14f * alpha));
			return cx + gap + 5f * s;
		}
		return cx + gap;
	}
}
