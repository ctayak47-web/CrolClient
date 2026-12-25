package crolclient.client.render.ttf;

import crolclient.client.render.sdf.SdfPipelines;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

/** GUI render state for TTF (alpha atlas) text quads. */
public record TtfTextRenderState(
	Matrix3x2f pose,
	TtfFont font,
	float[] layout,
	float x,
	float y,
	float size,
	int color,
	@Nullable ScreenRectangle scissorArea,
	@Nullable ScreenRectangle bounds
) implements GuiElementRenderState {
	private static Object cachedView;
	private static TextureSetup cachedSetup;
	private static TtfFont cachedFont;

	public static TtfTextRenderState of(Matrix3x2f pose, TtfFont font, String text, float x, float y, float size, int color, float guiScale, @Nullable ScreenRectangle scissor) {
		font.flush();
		float[] layout = font.layout(text, size, guiScale);
		int left = Mth.floor(x) - 2;
		int top = Mth.floor(y) - 2;
		ScreenRectangle area = new ScreenRectangle(left, top, Mth.ceil(layout[0]) + 4, Mth.ceil(size * 1.5f) + 4).transformMaxBounds(pose);
		return new TtfTextRenderState(pose, font, layout, x, y, size, color, scissor, scissor == null ? area : scissor.intersection(area));
	}

	@Override
	public void buildVertices(VertexConsumer consumer) {
		for (int i = 1; i + 7 < layout.length; i += 8) {
			float x0 = x + layout[i];
			float y0 = y + layout[i + 1];
			float x1 = x + layout[i + 2];
			float y1 = y + layout[i + 3];
			vertex(consumer, x0, y0, layout[i + 4], layout[i + 5]);
			vertex(consumer, x0, y1, layout[i + 4], layout[i + 7]);
			vertex(consumer, x1, y1, layout[i + 6], layout[i + 7]);
			vertex(consumer, x1, y0, layout[i + 6], layout[i + 5]);
		}
	}

	@Override
	public RenderPipeline pipeline() {
		return SdfPipelines.TTF_TEXT;
	}

	@Override
	public TextureSetup textureSetup() {
		var view = Minecraft.getInstance().getTextureManager().getTexture(font.atlasId(0)).getTextureView();
		if (view != cachedView || font != cachedFont) {
			cachedView = view;
			cachedFont = font;
			cachedSetup = TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		}
		return cachedSetup;
	}

	private void vertex(VertexConsumer consumer, float px, float py, float u, float v) {
		consumer.addVertexWith2DPose(pose, px, py).setUv(u, v).setColor(color);
	}
}
