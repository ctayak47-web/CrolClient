package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.anim.ToastManager;
import crolclient.client.audio.SoundManager;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.BackgroundManager;
import crolclient.client.theme.OnlineSkinDownloader;
import crolclient.client.theme.SkinCatalogManager;
import crolclient.client.theme.SkinCatalogManager.SkinEntry;
import crolclient.client.theme.ThemeManager;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Clean dark-emerald skin library, 24 popular Minecraft skins quick-downloader,
 * and live online downloader for CrolClient.
 */
public class CrolSkinsScreen extends Screen {
	private static final String[] POPULAR_24 = {
		"Dream", "Technoblade", "Notch", "Herobrine", "Steve", "Alex",
		"GeorgeNotFound", "Sapnap", "TommyInnit", "Tubbo", "Ranboo", "WilburSoot",
		"Philza", "Quackity", "Grian", "MumboJumbo", "GoodTimesWithScar", "BdoubleO100",
		"PewDiePie", "DanTDM", "Stampy", "Skeppy", "BadBoyHalo", "Punz"
	};

	private final Screen parent;
	private float openAnim = 0f;
	private boolean closing = false;
	private boolean showBack = false;
	private boolean showPopular = false;
	private String nickInput = "";
	private boolean nickFocused = false;
	private String previewName = "";
	private Identifier previewTex = null;

	public CrolSkinsScreen(Screen parent) {
		super(Component.literal("CrolSkins"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		SkinCatalogManager.reloadLibrary();
		Identifier active = SkinCatalogManager.activeTexture();
		if (active != null) {
			previewTex = active;
			previewName = SkinCatalogManager.activeName();
		} else if (!SkinCatalogManager.all().isEmpty()) {
			SkinEntry first = SkinCatalogManager.all().get(0);
			previewTex = first.texture();
			previewName = first.name();
		} else {
			showPopular = true;
		}
	}

	private void beginClose() {
		if (!closing) {
			closing = true;
			SoundManager.play(SoundManager.SWITCH_RIGHT);
		}
	}

	private static String clip(String s, int max) {
		if (s == null) return "";
		return s.length() > max ? s.substring(0, Math.max(1, max - 1)) + "…" : s;
	}

	private static boolean myIn(double my, float y, float h) {
		return my >= y && my <= y + h;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, closing ? 0f : 1f, closing ? 18f : 14f);
		if (closing && openAnim <= 0.03f) {
			if (this.minecraft != null) this.minecraft.setScreen(parent);
			return;
		}
		float eased = AnimUtil.easeOutCubic(openAnim);
		int accent = ThemeManager.accentHoverRgb();

		BackgroundManager.renderBackground(g, this.width, this.height);
		SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(0x040705, 0.72f * eased));

		float panelW = Math.min(640f, this.width - 18f);
		float panelH = Math.min(352f, this.height - 18f);
		float px = (this.width - panelW) * 0.5f;
		float py = (this.height - panelH) * 0.5f + (1f - eased) * 18f;

		SdfRenderer.rect(g, px, py, panelW, panelH, 16f, CrolDraw.withAlpha(0x0C110E, 0.96f * eased));
		SdfRenderer.rect(g, px, py, panelW, 64f, 16f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.16f * eased));
		SdfRenderer.outline(g, px, py, panelW, panelH, 16f, CrolDraw.withAlpha(accent, 0.30f * eased));

		// Top bar: Brand + Status + Nick input + Download + Close
		MsdfText.drawBold(g, "Skins", px + 16f, py + 12f, 12.2f, CrolDraw.withAlpha(0xFFFFFF, eased));
		String dlStatus = OnlineSkinDownloader.status();
		if (dlStatus != null && !dlStatus.isEmpty()) {
			MsdfText.draw(g, clip(dlStatus, 26), px + 60f, py + 15f, 6.8f, CrolDraw.withAlpha(accent, 0.85f * eased));
		}

		float barY = py + 10f;
		float backW = 48f;
		float dlW = 68f;
		float backX = px + panelW - backW - 12f;
		float dlX = backX - dlW - 6f;
		float inW = Math.min(180f, Math.max(90f, panelW - 300f));
		float inX = dlX - inW - 6f;

		SdfRenderer.rect(g, inX, barY, inW, 21f, 9f, CrolDraw.withAlpha(0x161E1A, 0.95f * eased));
		SdfRenderer.outline(g, inX, barY, inW, 21f, 9f, CrolDraw.withAlpha(nickFocused ? accent : 0xFFFFFF, (nickFocused ? 0.9f : 0.16f) * eased));
		String shown = nickInput.isEmpty() ? "Enter nickname..." : nickInput;
		MsdfText.draw(g, clip(shown, 20), inX + 8f, barY + 6.6f, 7.4f, CrolDraw.withAlpha(nickInput.isEmpty() ? 0x8F9C95 : 0xFFFFFF, eased));

		SdfRenderer.rect(g, dlX, barY, dlW, 21f, 9f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.92f * eased));
		MsdfText.drawBoldCentered(g, "Download", dlX + dlW * 0.5f, barY + 6.6f, 7.4f, CrolDraw.withAlpha(0xFFFFFF, eased));

		SdfRenderer.rect(g, backX, barY, backW, 21f, 9f, CrolDraw.withAlpha(0x1E2622, 0.88f * eased));
		MsdfText.drawBoldCentered(g, "Close", backX + backW * 0.5f, barY + 6.6f, 7.4f, CrolDraw.withAlpha(0xFFFFFF, eased));

		// Main split: Left grid (My Skins / Popular 24) | Right live preview
		float bodyY = py + 42f;
		float bodyH = panelH - 54f;
		float previewW = Math.min(198f, panelW * 0.32f);
		float gridW = panelW - previewW - 32f;
		float gridX = px + 12f;
		float rvX = gridX + gridW + 8f;

		SdfRenderer.rect(g, gridX, bodyY, gridW, bodyH, 12f, CrolDraw.withAlpha(0x111714, 0.94f * eased));

		// Tabs: My Skins | Popular (24)
		float tabY = bodyY + 8f;
		float tabW = 86f;
		SdfRenderer.rect(g, gridX + 8f, tabY, tabW, 18f, 7f, CrolDraw.withAlpha(!showPopular ? ThemeManager.accentStartRgb() : 0x1A221E, eased));
		MsdfText.drawBoldCentered(g, "My Skins", gridX + 8f + tabW * 0.5f, tabY + 5.5f, 7.1f, CrolDraw.withAlpha(!showPopular ? 0xFFFFFF : 0x9BA6A0, eased));

		SdfRenderer.rect(g, gridX + 100f, tabY, tabW + 12f, 18f, 7f, CrolDraw.withAlpha(showPopular ? ThemeManager.accentStartRgb() : 0x1A221E, eased));
		MsdfText.drawBoldCentered(g, "Popular (24)", gridX + 100f + (tabW + 12f) * 0.5f, tabY + 5.5f, 7.1f, CrolDraw.withAlpha(showPopular ? 0xFFFFFF : 0x9BA6A0, eased));

		float listTop = bodyY + 34f;
		if (showPopular) {
			int cols = 4;
			float gap = 6f;
			float cardW = (gridW - 16f - gap * (cols - 1)) / cols;
			float cardH = 38f;
			for (int i = 0; i < POPULAR_24.length; i++) {
				String name = POPULAR_24[i];
				int col = i % cols;
				int row = i / cols;
				float cx = gridX + 8f + col * (cardW + gap);
				float cy = listTop + row * (cardH + gap);
				if (cy + cardH > bodyY + bodyH - 4f) break;
				boolean isSel = name.equalsIgnoreCase(previewName);
				boolean isAct = name.equalsIgnoreCase(SkinCatalogManager.activeName());
				boolean hov = mouseX >= cx && mouseX <= cx + cardW && myIn(mouseY, cy, cardH);

				SdfRenderer.rect(g, cx, cy, cardW, cardH, 7f, CrolDraw.withAlpha(isSel ? 0x1B3224 : (hov ? 0x1D2621 : 0x151C19), eased));
				SdfRenderer.outline(g, cx, cy, cardW, cardH, 7f, CrolDraw.withAlpha(isAct ? accent : (isSel ? 0xFFFFFF : 0xFFFFFF), (isAct ? 0.90f : isSel ? 0.42f : 0.08f) * eased));
				MsdfText.drawBoldCentered(g, clip(name, 13), cx + cardW * 0.5f, cy + 10f, 7.2f, CrolDraw.withAlpha(isAct ? accent : 0xFFFFFF, eased));
				MsdfText.drawCentered(g, isAct ? "Active" : "Click to get", cx + cardW * 0.5f, cy + 23f, 6.0f, CrolDraw.withAlpha(isAct ? accent : 0x89968F, eased));
			}
		} else {
			List<SkinEntry> list = SkinCatalogManager.all();
			if (list.isEmpty()) {
				MsdfText.drawBoldCentered(g, "No saved skins yet", gridX + gridW * 0.5f, bodyY + bodyH * 0.44f, 9.4f, CrolDraw.withAlpha(0xDCE5E0, eased));
				MsdfText.drawCentered(g, "Open Popular (24) tab or download", gridX + gridW * 0.5f, bodyY + bodyH * 0.44f + 16f, 7.3f, CrolDraw.withAlpha(0x8FA097, eased));
				MsdfText.drawCentered(g, "by nickname above", gridX + gridW * 0.5f, bodyY + bodyH * 0.44f + 28f, 7.3f, CrolDraw.withAlpha(0x8FA097, eased));
			} else {
				int cols = 4;
				float gap = 8f;
				float cardW = (gridW - 16f - gap * (cols - 1)) / cols;
				float cardH = 74f;
				for (int i = 0; i < Math.min(12, list.size()); i++) {
					SkinEntry e = list.get(i);
					int col = i % cols;
					int row = i / cols;
					float cx = gridX + 8f + col * (cardW + gap);
					float cy = listTop + row * (cardH + gap);
					boolean isSel = e.texture().equals(previewTex);
					boolean isActive = e.name().equalsIgnoreCase(SkinCatalogManager.activeName());
					SdfRenderer.rect(g, cx, cy, cardW, cardH, 9f, CrolDraw.withAlpha(isSel ? 0x1A2E23 : 0x161D1A, eased));
					SdfRenderer.outline(g, cx, cy, cardW, cardH, 9f, CrolDraw.withAlpha(isActive ? accent : 0xFFFFFF, (isActive ? 0.90f : isSel ? 0.35f : 0.08f) * eased));
					SkinCatalogManager.drawHeadPreview(g, e.texture(), Math.round(cx + (cardW - 34f) * 0.5f), Math.round(cy + 10f), 34);
					MsdfText.drawBoldCentered(g, clip(e.name(), 12), cx + cardW * 0.5f, cy + 52f, 6.8f, CrolDraw.withAlpha(isActive ? accent : 0xE6ECE9, eased));
				}
			}
		}

		// --- RIGHT: Live Full-Body Preview ---
		SdfRenderer.rect(g, rvX, bodyY, previewW, bodyH, 12f, CrolDraw.withAlpha(0x111714, 0.94f * eased));
		String title = previewName.isEmpty() ? "Default Skin" : clip(previewName, 18);
		boolean isApplied = previewTex != null && previewName.equalsIgnoreCase(SkinCatalogManager.activeName());
		MsdfText.drawBoldCentered(g, title, rvX + previewW * 0.5f, bodyY + 12f, 9.6f, CrolDraw.withAlpha(0xFFFFFF, eased));
		MsdfText.drawCentered(g, isApplied ? "Active in-game" : (previewTex != null ? "Ready to apply" : "Vanilla"), rvX + previewW * 0.5f, bodyY + 25f, 7.0f, CrolDraw.withAlpha(isApplied ? accent : 0x8FA097, eased));

		if (previewTex != null) {
			int scale = Math.max(3, Math.min(5, (int) ((bodyH - 126f) / 32f)));
			int bodyTop = Math.round(bodyY + 46f);
			SkinCatalogManager.drawFullBodyPreview(g, previewTex, Math.round(rvX + previewW * 0.5f), bodyTop, scale, showBack);
		} else {
			MsdfText.drawCentered(g, "Pick a skin", rvX + previewW * 0.5f, bodyY + bodyH * 0.45f, 8.0f, CrolDraw.withAlpha(0x708078, eased));
		}

		float btnX = rvX + 12f;
		float btnW = previewW - 24f;
		float flipY = bodyY + bodyH - 72f;
		SdfRenderer.rect(g, btnX, flipY, btnW, 18f, 7f, CrolDraw.withAlpha(0x1D2621, eased));
		MsdfText.drawBoldCentered(g, showBack ? "View: Back" : "View: Front", btnX + btnW * 0.5f, flipY + 5.5f, 7.0f, CrolDraw.withAlpha(0xDCE4DF, eased));

		float applyY = bodyY + bodyH - 48f;
		boolean canApply = previewTex != null && !isApplied;
		SdfRenderer.rect(g, btnX, applyY, btnW, 22f, 8f, CrolDraw.withAlpha(isApplied ? 0x203529 : (canApply ? ThemeManager.accentStartRgb() : 0x1A211E), eased));
		SdfRenderer.outline(g, btnX, applyY, btnW, 22f, 8f, CrolDraw.withAlpha(accent, (isApplied ? 0.5f : 0.8f) * eased));
		MsdfText.drawBoldCentered(g, isApplied ? "Applied" : "Apply Skin", btnX + btnW * 0.5f, applyY + 7.2f, 7.8f, CrolDraw.withAlpha(0xFFFFFF, eased));

		float rstY = bodyY + bodyH - 22f;
		SdfRenderer.rect(g, btnX, rstY, btnW, 16f, 6f, CrolDraw.withAlpha(0x1B1F1D, eased));
		MsdfText.drawCentered(g, "Reset to Vanilla", btnX + btnW * 0.5f, rstY + 4.5f, 6.8f, CrolDraw.withAlpha(0x9BA6A0, eased));
	}

	private void fetchSkin(String target) {
		String clean = target == null ? "" : target.trim();
		if (clean.isEmpty()) return;
		SoundManager.play(SoundManager.SETTINGS_OPEN);
		OnlineSkinDownloader.downloadByUsername(clean, tex -> {
			this.previewTex = tex;
			this.previewName = clean;
			SkinCatalogManager.reloadLibrary();
			ToastManager.show(ToastManager.Type.INFO, "Skins", "Downloaded: " + clean, 1600L);
		});
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		float panelW = Math.min(640f, this.width - 18f);
		float panelH = Math.min(352f, this.height - 18f);
		float px = (this.width - panelW) * 0.5f;
		float py = (this.height - panelH) * 0.5f;

		float barY = py + 10f;
		float backW = 48f;
		float dlW = 68f;
		float backX = px + panelW - backW - 12f;
		float dlX = backX - dlW - 6f;
		float inW = Math.min(180f, Math.max(90f, panelW - 300f));
		float inX = dlX - inW - 6f;

		nickFocused = (mx >= inX && mx <= inX + inW && myIn(my, barY, 21f));
		if (nickFocused) return true;
		if (mx >= dlX && mx <= dlX + dlW && myIn(my, barY, 21f)) {
			fetchSkin(nickInput);
			return true;
		}
		if (mx >= backX && mx <= backX + backW && myIn(my, barY, 21f)) {
			beginClose();
			return true;
		}

		float bodyY = py + 42f;
		float bodyH = panelH - 54f;
		float previewW = Math.min(198f, panelW * 0.32f);
		float gridW = panelW - previewW - 32f;
		float gridX = px + 12f;
		float rvX = gridX + gridW + 8f;

		// Tabs
		float tabY = bodyY + 8f;
		float tabW = 86f;
		if (myIn(my, tabY, 18f)) {
			if (mx >= gridX + 8f && mx <= gridX + 8f + tabW) {
				showPopular = false;
				SkinCatalogManager.reloadLibrary();
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
			if (mx >= gridX + 100f && mx <= gridX + 100f + tabW + 12f) {
				showPopular = true;
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
		}

		float listTop = bodyY + 34f;
		if (showPopular) {
			int cols = 4;
			float gap = 6f;
			float cardW = (gridW - 16f - gap * (cols - 1)) / cols;
			float cardH = 38f;
			for (int i = 0; i < POPULAR_24.length; i++) {
				int col = i % cols;
				int row = i / cols;
				float cx = gridX + 8f + col * (cardW + gap);
				float cy = listTop + row * (cardH + gap);
				if (cy + cardH > bodyY + bodyH - 4f) break;
				if (mx >= cx && mx <= cx + cardW && myIn(my, cy, cardH)) {
					fetchSkin(POPULAR_24[i]);
					return true;
				}
			}
		} else {
			List<SkinEntry> list = SkinCatalogManager.all();
			int cols = 4;
			float gap = 8f;
			float cardW = (gridW - 16f - gap * (cols - 1)) / cols;
			float cardH = 74f;
			for (int i = 0; i < Math.min(12, list.size()); i++) {
				int col = i % cols;
				int row = i / cols;
				float cx = gridX + 8f + col * (cardW + gap);
				float cy = listTop + row * (cardH + gap);
				if (mx >= cx && mx <= cx + cardW && myIn(my, cy, cardH)) {
					SkinEntry e = list.get(i);
					previewTex = e.texture();
					previewName = e.name();
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					return true;
				}
			}
		}

		float btnX = rvX + 12f;
		float btnW = previewW - 24f;
		float flipY = bodyY + bodyH - 72f;
		if (mx >= btnX && mx <= btnX + btnW && myIn(my, flipY, 18f)) {
			showBack = !showBack;
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}
		float applyY = bodyY + bodyH - 48f;
		if (mx >= btnX && mx <= btnX + btnW && myIn(my, applyY, 22f)) {
			if (previewTex != null) {
				SkinCatalogManager.selectCustom(previewName, previewTex);
				SoundManager.play(SoundManager.ENABLE);
				ToastManager.show(ToastManager.Type.ENABLE, "Skins", "Applied: " + previewName, 1800L);
			}
			return true;
		}
		float rstY = bodyY + bodyH - 22f;
		if (mx >= btnX && mx <= btnX + btnW && myIn(my, rstY, 16f)) {
			SkinCatalogManager.clear();
			previewTex = null;
			previewName = "";
			SoundManager.play(SoundManager.DISABLE);
			ToastManager.show(ToastManager.Type.INFO, "Skins", "Reset to vanilla", 1500L);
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
				if (c >= 32) nickInput += c;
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
				fetchSkin(nickInput);
				return true;
			}
		}
		if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
			beginClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		beginClose();
		return false;
	}
}
