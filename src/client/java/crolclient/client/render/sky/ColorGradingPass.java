package crolclient.client.render.sky;

import crolclient.client.modules.impl.world.ColorGradingModule;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;

/**
 * ColorGrading post pass. Uniforms are uploaded through a ring buffer (no allocations in the
 * render loop after warm-up); the chain itself is cached by the shader manager.
 */
public final class ColorGradingPass {
	private static final Identifier POST_ID = Identifier.fromNamespaceAndPath("crolclient", "color_grading");
	private static final String UBO_NAME = "CrolColor";
	private static MappableRingBuffer uniformBuffer;
	private static int uniformSize = -1;

	private ColorGradingPass() {
	}

	public static boolean render(FrameGraphBuilder frameGraph, LevelTargetBundle targets) {
		ColorGradingModule mod = ColorGradingModule.instance();
		if (mod == null || !mod.enabled) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		PostChain postChain;
		try {
			postChain = mc.getShaderManager().getPostChain(POST_ID, LevelTargetBundle.MAIN_TARGETS);
		} catch (Throwable ignored) {
			return false;
		}
		if (postChain == null) {
			return false;
		}
		if (!upload(postChain, mod.grading())) {
			return false;
		}
		int width = mc.getMainRenderTarget().width;
		int height = mc.getMainRenderTarget().height;
		postChain.addToFrame(frameGraph, width, height, targets);
		return true;
	}

	private static boolean upload(PostChain postChain, float[] g) {
		PostPass targetPass = null;
		GpuBuffer defaultUbo = null;
		for (PostPass pass : postChain.passes) {
			GpuBuffer ubo = pass.customUniforms.get(UBO_NAME);
			if (ubo != null) {
				targetPass = pass;
				defaultUbo = ubo;
				break;
			}
		}
		if (targetPass == null || defaultUbo == null) {
			return false;
		}
		int size = (int) defaultUbo.size();
		if (uniformBuffer == null || uniformSize != size) {
			if (uniformBuffer != null) {
				uniformBuffer.close();
			}
			uniformBuffer = new MappableRingBuffer(() -> "crolclient_color_grading_ubo", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, size);
			uniformSize = size;
		}
		uniformBuffer.rotate();
		GpuBuffer active = uniformBuffer.currentBuffer();
		if (active.isClosed()) {
			uniformBuffer.close();
			uniformBuffer = new MappableRingBuffer(() -> "crolclient_color_grading_ubo", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, size);
			active = uniformBuffer.currentBuffer();
		}
		int rgb = (int) g[5];
		float r = ((rgb >> 16) & 0xFF) / 255f;
		float gr = ((rgb >> 8) & 0xFF) / 255f;
		float b = (rgb & 0xFF) / 255f;
		try (GpuBuffer.MappedView mapped = RenderSystem.getDevice().createCommandEncoder().mapBuffer(active, false, true)) {
			Std140Builder.intoBuffer(mapped.data())
				.putVec4(g[0], g[1], g[2], g[3])
				.putVec4(r, gr, b, g[4]);
		}
		targetPass.customUniforms.put(UBO_NAME, active);
		return true;
	}
}
