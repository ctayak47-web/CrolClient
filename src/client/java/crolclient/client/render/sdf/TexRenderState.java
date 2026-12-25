package crolclient.client.render.sdf;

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

/** Rounded textured quad (PNG icons, particles, local logos). */
public record TexRenderState(
	Matrix3x2f pose,
	float x,
	float y,
	float width,
	float height,
	float radius,
	int color,
	TextureSetup textureSetup,
	@Nullable ScreenRectangle scissorArea,
	@Nullable ScreenRectangle bounds
) implements GuiElementRenderState {
	private static final float PADDING = 1f;
	private static final float RADIUS_SCALE = 16f;

	public static TexRenderState of(Matrix3x2f pose, float x, float y, float size, float radius, int color, GpuTextureView view, @Nullable ScreenRectangle scissor) {
		int left = Mth.floor(x - PADDING);
		int top = Mth.floor(y - PADDING);
		ScreenRectangle area = new ScreenRectangle(left, top, Mth.ceil(x + size + PADDING) - left, Mth.ceil(y + size + PADDING) - top).transformMaxBounds(pose);
		TextureSetup setup = TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		return new TexRenderState(pose, x, y, size, size, radius, color, setup, scissor, scissor == null ? area : scissor.intersection(area));
	}

	public static TexRenderState of(Matrix3x2f pose, float x, float y, float width, float height, float radius, int color, GpuTextureView view, @Nullable ScreenRectangle scissor) {
		int left = Mth.floor(x - PADDING);
		int top = Mth.floor(y - PADDING);
		ScreenRectangle area = new ScreenRectangle(left, top, Mth.ceil(x + width + PADDING) - left, Mth.ceil(y + height + PADDING) - top).transformMaxBounds(pose);
		TextureSetup setup = TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		return new TexRenderState(pose, x, y, width, height, radius, color, setup, scissor, scissor == null ? area : scissor.intersection(area));
	}

	@Override
	public void buildVertices(VertexConsumer consumer) {
		float x0 = x - PADDING;
		float y0 = y - PADDING;
		float x1 = x + width + PADDING;
		float y1 = y + height + PADDING;
		float hw = width / 2f + PADDING;
		float hh = height / 2f + PADDING;
		int r = Math.round(radius * RADIUS_SCALE);
		vertex(consumer, x0, y0, -hw, -hh, r);
		vertex(consumer, x0, y1, -hw, hh, r);
		vertex(consumer, x1, y1, hw, hh, r);
		vertex(consumer, x1, y0, hw, -hh, r);
	}

	@Override
	public RenderPipeline pipeline() {
		return SdfPipelines.TEX;
	}

	private void vertex(VertexConsumer consumer, float px, float py, float u, float v, int r) {
		consumer.addVertexWith2DPose(pose, px, py)
			.setUv(u, v)
			.setColor(color)
			.setUv1(r, r)
			.setUv2(r, r);
	}
}
