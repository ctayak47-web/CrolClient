package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.audio.SoundManager;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.BackgroundManager;
import crolclient.client.theme.OnlineSkinDownloader;
import crolclient.client.theme.SkinCatalogManager;
import crolclient.client.theme.SkinCatalogManager.SkinEntry;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Full-screen CrolClient Skin Catalog with live username download (Mojang/Minotar API),
 * filter chips, paginated 4x3 preview grid, and large interactive Front/Back preview panel.
 */
public class CrolSkinsScreen extends Screen {
	private static final int PER_PAGE = 12;

	private final Screen parent;
	private String activeStyle = "All";
	private int page = 0;
	private int previewId = 0;
	private Identifier previewOverrideTex = null;
	private String previewOverrideName = "";
	private boolean showBack = false;
	private float openAnim = 0f;
	private String nickInput = "";
	private boolean nickFocused = false;
	private final float[] tileHover = new float[PER_PAGE];
	private final long startNs = System.nanoTime();

	public CrolSkinsScreen(Screen parent) {
		super(Component.literal("CrolClient Skins"));
		this.parent = parent;
		int sel = SkinCatalogManager.selectedId();
		this.previewId = sel >= 0 ? sel : 0;
	}

	private List<SkinEntry> filtered() {
		return SkinCatalogManager.filter(activeStyle);
	}

	private int maxPage(List<SkinEntry> list) {
		return Math.max(0, (list.size() - 1) / PER_PAGE);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, 1f, 16f);
		float eased = AnimUtil.easeOutCubic(openAnim);
		float t = (System.nanoTime() - startNs) * 1.0e-9f;

		BackgroundManager.renderBackground(g, this.width, this.height);
		SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(0x040A07, 0.42f * eased));

		float panelW = Math.min(620f, this.width - 24f);
		float panelH = Math.min(340f, this.height - 24f);
		float px = (this.width - panelW) * 0.5f;
		float py = (this.height - panelH) * 0.5f + (1f - eased) * 10f;
		CrolDraw.glassPanel(g, px, py, panelW, panelH, 16f, eased);

		// Header: Title + Online Username Downloader + Back
		MsdfText.drawBold(g, "Skin Catalog", px + 14f, py + 12f, 11.8f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		// Live nickname input + Download button
		float dlBtnW = 66f;
		float inW = Math.min(148f, Math.max(92f, panelW - 310f));
		float backW = 48f;
		float backX = px + panelW - backW - 12f;
		float dlBtnX = backX - dlBtnW - 6f;
		float inX = dlBtnX - inW - 5f;
		float barY = py + 10f;

		SdfRenderer.rect(g, inX, barY, inW, 20f, 8f, CrolDraw.withAlpha(0x060B08, 0.78f * eased));
		SdfRenderer.outline(g, inX, barY, inW, 20f, 8f, CrolDraw.withAlpha(nickFocused ? ThemeManager.accentHoverRgb() : 0xFFFFFF, (nickFocused ? 0.85f : 0.18f) * eased));
		String inTxt = nickInput.isEmpty() ? "Player nick..." : nickInput;
		MsdfText.draw(g, inTxt, inX + 7f, barY + 6.5f, 7.6f, CrolDraw.withAlpha(nickInput.isEmpty() ? ThemeManager.textSecondary() : ThemeManager.textPrimary(), eased));

		boolean dlHov = mouseX >= dlBtnX && mouseX <= dlBtnX + dlBtnW && mouseY >= barY && mouseY <= barY + 20f;
		CrolDraw.button(g, dlBtnX, barY, dlBtnW, 20f, 8f, true, dlHov ? 1f : 0f, eased);
		MsdfText.drawBoldCentered(g, "Download", dlBtnX + dlBtnW * 0.5f, barY + 6f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		boolean backHov = mouseX >= backX && mouseX <= backX + backW && mouseY >= barY && mouseY <= barY + 20f;
		CrolDraw.button(g, backX, barY, backW, 20f, 8f, false, backHov ? 1f : 0f, eased);
		MsdfText.drawBoldCentered(g, "Back", backX + backW * 0.5f, barY + 6f, 7.8f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		// Style filter chips + Live downloader status
		float chipX = px + 14f;
		float chipY = py + 34f;
		for (String st : SkinCatalogManager.STYLES) {
			float cw = Math.max(36f, MsdfText.widthBold(st, 7.4f) + 14f);
			boolean act = activeStyle.equalsIgnoreCase(st);
			boolean hov = mouseX >= chipX && mouseX <= chipX + cw && mouseY >= chipY && mouseY <= chipY + 18f;
			CrolDraw.button(g, chipX, chipY, cw, 18f, 9f, act, hov ? 0.8f : 0f, eased);
			MsdfText.drawBoldCentered(g, st, chipX + cw * 0.5f, chipY + 5.5f, 7.3f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
			chipX += cw + 4f;
		}
		String dlStatus = OnlineSkinDownloader.status();
		if (!"Idle".equals(dlStatus)) {
			MsdfText.draw(g, dlStatus, chipX + 6f, chipY + 5.5f, 7.2f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), eased));
		}

		// Left grid area (4x3)
		List<SkinEntry> list = filtered();
		float previewPanelW = Math.min(182f, panelW * 0.32f);
		float gridAreaW = panelW - previewPanelW - 36f;
		float gridX = px + 14f;
		float gridY = py + 60f;
		float gridH = panelH - 96f;
		float gap = 6f;
		int cols = 4;
		int rows = 3;
		float tileW = (gridAreaW - gap * (cols - 1)) / cols;
		float tileH = (gridH - gap * (rows - 1)) / rows;

		int mp = maxPage(list);
		if (page > mp) page = mp;
		int startIdx = page * PER_PAGE;

		for (int i = 0; i < PER_PAGE; i++) {
			int idx = startIdx + i;
			if (idx >= list.size()) break;
			SkinEntry e = list.get(idx);
			int c = i % cols;
			int r = i / cols;
			float tx = gridX + c * (tileW + gap);
			float ty = gridY + r * (tileH + gap);

			boolean isPreview = (previewOverrideTex == null) && e.id() == previewId;
			boolean isApplied = e.id() == SkinCatalogManager.selectedId();
			boolean hov = mouseX >= tx && mouseX <= tx + tileW && mouseY >= ty && mouseY <= ty + tileH;
			tileHover[i] = AnimUtil.approach(tileHover[i], hov ? 1f : 0f, 16f);

			CrolDraw.card(g, tx, ty, tileW, tileH, 9f, isPreview || isApplied, tileHover[i], eased);
			int headSize = Math.round(Math.min(tileW - 18f, tileH - 22f));
			int hx = Math.round(tx + (tileW - headSize) * 0.5f);
			int hy = Math.round(ty + 6f);
			SkinCatalogManager.drawHeadPreview(g, e.texture(), hx, hy, headSize);

			String shortName = e.name().length() > 13 ? e.name().substring(0, 12) + "…" : e.name();
			MsdfText.drawCentered(g, shortName, tx + tileW * 0.5f, ty + tileH - 12f, 6.8f, CrolDraw.withAlpha(isApplied ? ThemeManager.accentHoverRgb() : ThemeManager.textPrimary(), eased));
		}

		// Pagination bar below grid
		float pgY = py + panelH - 28f;
		float prevX = gridX;
		float nextX = gridX + gridAreaW - 44f;
		CrolDraw.button(g, prevX, pgY, 44f, 18f, 8f, false, (mouseX >= prevX && mouseX <= prevX + 44f && mouseY >= pgY && mouseY <= pgY + 18f) ? 1f : 0f, eased);
		MsdfText.drawBoldCentered(g, "Prev", prevX + 22f, pgY + 5.5f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		MsdfText.drawCentered(g, (page + 1) + " / " + (mp + 1), gridX + gridAreaW * 0.5f, pgY + 5.5f, 7.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));
		CrolDraw.button(g, nextX, pgY, 44f, 18f, 8f, false, (mouseX >= nextX && mouseX <= nextX + 44f && mouseY >= pgY && mouseY <= pgY + 18f) ? 1f : 0f, eased);
		MsdfText.drawBoldCentered(g, "Next", nextX + 22f, pgY + 5.5f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		// Right panel: Large Live Full-Body Preview
		float rvX = px + panelW - previewPanelW - 12f;
		float rvY = py + 36f;
		float rvH = panelH - 48f;
		CrolDraw.card(g, rvX, rvY, previewPanelW, rvH, 12f, false, 0f, eased);

		SkinEntry cur = SkinCatalogManager.all().get(Math.max(0, Math.min(SkinCatalogManager.all().size() - 1, previewId)));
		Identifier activeTex = previewOverrideTex != null ? previewOverrideTex : cur.texture();
		String activeTitle = previewOverrideTex != null ? previewOverrideName : cur.name();
		String activeSub = previewOverrideTex != null ? "Online · Downloaded" : (cur.style() + (cur.id() == SkinCatalogManager.selectedId() ? " · Active" : ""));
		boolean applied = (previewOverrideTex == null) && cur.id() == SkinCatalogManager.selectedId();

		MsdfText.drawBoldCentered(g, activeTitle, rvX + previewPanelW * 0.5f, rvY + 10f, 9.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		MsdfText.drawCentered(g, activeSub, rvX + previewPanelW * 0.5f, rvY + 22f, 7.2f, CrolDraw.withAlpha(applied || previewOverrideTex != null ? ThemeManager.accentHoverRgb() : ThemeManager.textSecondary(), eased));

		int scale = Math.max(3, Math.min(6, Math.round((rvH - 102f) / 34f)));
		int bob = Math.round((float) Math.sin(t * 2.4f) * 2.0f);
		int bodyTop = Math.round(rvY + 38f) + bob;
		SdfRenderer.shadow(g, rvX + previewPanelW * 0.5f - 30f, bodyTop + scale * 30f, 60f, 12f, 6f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.35f * eased));
		SkinCatalogManager.drawFullBodyPreview(g, activeTex, Math.round(rvX + previewPanelW * 0.5f), bodyTop, scale, showBack);

		float btnW = previewPanelW - 20f;
		float btnX = rvX + 10f;
		float flipY = rvY + rvH - 54f;
		float applyY = rvY + rvH - 28f;
		boolean flipHov = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= flipY && mouseY <= flipY + 20f;
		boolean applyHov = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= applyY && mouseY <= applyY + 22f;

		CrolDraw.button(g, btnX, flipY, btnW, 20f, 8f, false, flipHov ? 1f : 0f, eased);
		MsdfText.drawBoldCentered(g, showBack ? "View Front" : "View Back", btnX + btnW * 0.5f, flipY + 6f, 7.8f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		CrolDraw.button(g, btnX, applyY, btnW, 22f, 9f, !applied, applyHov ? 1f : 0f, eased);
		MsdfText.drawBoldCentered(g, applied ? "Applied" : "Apply Skin", btnX + btnW * 0.5f, applyY + 7f, 8.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
	}

	private void triggerDownload() {
		String target = nickInput.trim();
		if (target.isEmpty()) return;
		SoundManager.play(SoundManager.SETTINGS_OPEN);
		OnlineSkinDownloader.downloadByUsername(target, tex -> {
			this.previewOverrideTex = tex;
			this.previewOverrideName = target;
		});
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		float panelW = Math.min(620f, this.width - 24f);
		float panelH = Math.min(340f, this.height - 24f);
		float px = (this.width - panelW) * 0.5f;
		float py = (this.height - panelH) * 0.5f;

		float dlBtnW = 66f;
		float inW = Math.min(148f, Math.max(92f, panelW - 310f));
		float backW = 48f;
		float backX = px + panelW - backW - 12f;
		float dlBtnX = backX - dlBtnW - 6f;
		float inX = dlBtnX - inW - 5f;
		float barY = py + 10f;

		nickFocused = (mx >= inX && mx <= inX + inW && my >= barY && my <= barY + 20f);
		if (nickFocused) return true;

		if (mx >= dlBtnX && mx <= dlBtnX + dlBtnW && my >= barY && my <= barY + 20f) {
			triggerDownload();
			return true;
		}
		if (mx >= backX && mx <= backX + backW && my >= barY && my <= barY + 20f) {
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			if (this.minecraft != null) this.minecraft.setScreen(parent);
			return true;
		}

		// Filter chips
		float chipX = px + 14f;
		float chipY = py + 34f;
		for (String st : SkinCatalogManager.STYLES) {
			float cw = Math.max(36f, MsdfText.widthBold(st, 7.4f) + 14f);
			if (mx >= chipX && mx <= chipX + cw && my >= chipY && my <= chipY + 18f) {
				activeStyle = st;
				page = 0;
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
			chipX += cw + 4f;
		}

		List<SkinEntry> list = filtered();
		int mp = maxPage(list);
		float previewPanelW = Math.min(182f, panelW * 0.32f);
		float gridAreaW = panelW - previewPanelW - 36f;
		float gridX = px + 14f;
		float gridY = py + 60f;
		float gridH = panelH - 96f;
		float gap = 6f;
		float tileW = (gridAreaW - gap * 3f) / 4f;
		float tileH = (gridH - gap * 2f) / 3f;

		int startIdx = page * PER_PAGE;
		for (int i = 0; i < PER_PAGE; i++) {
			int idx = startIdx + i;
			if (idx >= list.size()) break;
			float tx = gridX + (i % 4) * (tileW + gap);
			float ty = gridY + (i / 4) * (tileH + gap);
			if (mx >= tx && mx <= tx + tileW && my >= ty && my <= ty + tileH) {
				previewId = list.get(idx).id();
				previewOverrideTex = null;
				previewOverrideName = "";
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
		}

		float pgY = py + panelH - 28f;
		if (mx >= gridX && mx <= gridX + 44f && my >= pgY && my <= pgY + 18f && page > 0) {
			page--;
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}
		float nextX = gridX + gridAreaW - 44f;
		if (mx >= nextX && mx <= nextX + 44f && my >= pgY && my <= pgY + 18f && page < mp) {
			page++;
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}

		float rvX = px + panelW - previewPanelW - 12f;
		float rvY = py + 36f;
		float rvH = panelH - 48f;
		float btnW = previewPanelW - 20f;
		float btnX = rvX + 10f;
		float flipY = rvY + rvH - 54f;
		float applyY = rvY + rvH - 28f;
		if (mx >= btnX && mx <= btnX + btnW && my >= flipY && my <= flipY + 20f) {
			showBack = !showBack;
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}
		if (mx >= btnX && mx <= btnX + btnW && my >= applyY && my <= applyY + 22f) {
			if (previewOverrideTex == null) {
				SkinCatalogManager.select(previewId);
			}
			SoundManager.play(SoundManager.SETTINGS_OPEN);
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (nickFocused) {
			String s = event.codepointAsString();
			if (s != null && !s.isEmpty() && nickInput.length() < 24) {
				char c = s.charAt(0);
				if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_') {
					nickInput += c;
				}
			}
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (nickFocused) {
			int key = event.key();
			if (key == GLFW.GLFW_KEY_BACKSPACE && !nickInput.isEmpty()) {
				nickInput = nickInput.substring(0, nickInput.length() - 1);
				return true;
			}
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				triggerDownload();
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		if (this.minecraft != null) this.minecraft.setScreen(parent);
		return false;
	}
}
