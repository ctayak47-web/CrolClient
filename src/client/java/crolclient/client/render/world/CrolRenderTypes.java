package crolclient.client.render.world;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class CrolRenderTypes {
	private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register(
		RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(id("pipeline/world_glow"))
			.withVertexShader("core/position_color")
			.withFragmentShader("core/position_color")
			.withBlend(BlendFunction.LIGHTNING)
			.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
			.withDepthWrite(false)
			.withCull(false)
			.build()
	);

	private static final RenderPipeline FACES_PIPELINE = RenderPipelines.register(
		RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(id("pipeline/world_faces"))
			.withVertexShader("core/position_color")
			.withFragmentShader("core/position_color")
			.withBlend(BlendFunction.TRANSLUCENT)
			.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
			.withDepthWrite(false)
			.withCull(false)
			.build()
	);

	public static final RenderType GLOW = RenderType.create(
		"crolclient_world_glow",
		RenderSetup.builder(GLOW_PIPELINE)
			.sortOnUpload()
			.createRenderSetup()
	);

	public static final RenderType FACES = RenderType.create(
		"crolclient_world_faces",
		RenderSetup.builder(FACES_PIPELINE)
			.sortOnUpload()
			.createRenderSetup()
	);

	private CrolRenderTypes() {
	}

	public static void init() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("crolclient", path);
	}
}
