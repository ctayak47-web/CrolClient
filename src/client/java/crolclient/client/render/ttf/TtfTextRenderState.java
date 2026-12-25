package crolclient.client.render.ttf;

import crolclient.client.render.sdf.SdfPipelines;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

/** GUI render state for TTF (alpha atlas) text quads. One state per atlas page. */
public record TtfTextRenderState(
	Matrix3x2f pose,
	TtfFont.Layout layout,
	int ref,
	float x,
	float y,
	int color,
	@Nullable ScreenRectangle scissorArea,
	@Nullable ScreenRectangle bounds,
	@Nullable TextureSetup textureSetup
) implements GuiElementRenderState {
	public static TtfTextRenderState of(Matrix3x2f pose, TtfFont.Layout layout, int ref, float x, float y, float size, int color, @Nullable ScreenRectangle scissor) {
		int left = Mth.floor(x) - 3;
		int top = Mth.floor(y) - 3;
		ScreenRectangle area = new ScreenRectangle(left, top, Mth.ceil(layout.width) + 6, Mth.ceil(size * 1.6f) + 8).transformMaxBounds(pose);
		GpuTextureView view = TtfFont.view(ref);
		TextureSetup setup = view == null ? null : TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		return new TtfTextRenderState(pose, layout, ref, x, y, color, scissor, scissor == null ? area : scissor.intersection(area), setup);
	}

	@Override
	public void buildVertices(VertexConsumer consumer) {
		float[] q = layout.quads;
		for (int qi = 0; qi < layout.count; qi++) {
			if (layout.refs[qi] != ref) {
				continue;
			}
			int o = qi * 8;
			float x0 = x + q[o];
			float y0 = y + q[o + 1];
			float x1 = x + q[o + 2];
			float y1 = y + q[o + 3];
			vertex(consumer, x0, y0, q[o + 4], q[o + 5]);
			vertex(consumer, x0, y1, q[o + 4], q[o + 7]);
			vertex(consumer, x1, y1, q[o + 6], q[o + 7]);
			vertex(consumer, x1, y0, q[o + 6], q[o + 5]);
		}
	}

	@Override
	public RenderPipeline pipeline() {
		return SdfPipelines.TTF_TEXT;
	}

	@Override
	public TextureSetup textureSetup() {
		return textureSetup;
	}

	private void vertex(VertexConsumer consumer, float px, float py, float u, float v) {
		consumer.addVertexWith2DPose(pose, px, py).setUv(u, v).setColor(color);
	}
}
