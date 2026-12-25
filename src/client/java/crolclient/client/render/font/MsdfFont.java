package crolclient.client.render.font;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

public final class MsdfFont {
	public record Glyph(float advance, float left, float top, float right, float bottom, float u0, float v0, float u1, float v1, boolean visible) {
	}

	private static final Glyph EMPTY = new Glyph(0.28f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, false);
	public static final float BASELINE = 0.80f;
	private static final int CACHE_SIZE = 512;

	private final Int2ObjectOpenHashMap<Glyph> glyphs = new Int2ObjectOpenHashMap<>();
	private final LinkedHashMap<String, TextLayout> layouts = new LinkedHashMap<>(CACHE_SIZE, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, TextLayout> eldest) {
			return size() > CACHE_SIZE;
		}
	};
	public final Identifier texture;
	public final float baseline;

	private MsdfFont(Identifier texture, String json) {
		this.texture = texture;
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		if (root.has("atlas") && root.get("atlas").isJsonObject()) {
			// msdf-atlas-gen full JSON format (supports Cyrillic SF Pro, Onest, GT Regular, Icons)
			JsonObject atlas = root.getAsJsonObject("atlas");
			float w = atlas.get("width").getAsFloat();
			float h = atlas.get("height").getAsFloat();
			boolean bottomOrigin = !atlas.has("yOrigin") || "bottom".equalsIgnoreCase(atlas.get("yOrigin").getAsString());
			float asc = root.has("metrics") ? root.getAsJsonObject("metrics").get("ascender").getAsFloat() : 0.80f;
			this.baseline = asc * 0.90f;
			for (JsonElement element : root.getAsJsonArray("glyphs")) {
				JsonObject g = element.getAsJsonObject();
				int cp = g.get("unicode").getAsInt();
				float advance = g.get("advance").getAsFloat();
				if (!g.has("planeBounds") || !g.has("atlasBounds")) {
					glyphs.put(cp, new Glyph(advance, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, false));
					continue;
				}
				JsonObject pb = g.getAsJsonObject("planeBounds");
				JsonObject ab = g.getAsJsonObject("atlasBounds");
				float left = pb.get("left").getAsFloat();
				float right = pb.get("right").getAsFloat();
				float top = -pb.get("top").getAsFloat();
				float bottom = -pb.get("bottom").getAsFloat();
				float u0 = ab.get("left").getAsFloat() / w;
				float u1 = ab.get("right").getAsFloat() / w;
				float v0 = bottomOrigin ? (1.0f - ab.get("top").getAsFloat() / h) : (ab.get("top").getAsFloat() / h);
				float v1 = bottomOrigin ? (1.0f - ab.get("bottom").getAsFloat() / h) : (ab.get("bottom").getAsFloat() / h);
				glyphs.put(cp, new Glyph(advance, left, top, right, bottom, u0, v0, u1, v1, true));
			}
		} else {
			// Asura compact array JSON format (Poppins, Lucide, Logo)
			this.baseline = BASELINE;
			float w = root.get("width").getAsFloat();
			float h = root.get("height").getAsFloat();
			for (JsonElement element : root.getAsJsonArray("glyphs")) {
				JsonArray a = element.getAsJsonArray();
				float advance = a.get(1).getAsFloat();
				Glyph glyph = a.size() < 10
					? new Glyph(advance, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, false)
					: new Glyph(
						advance,
						a.get(2).getAsFloat(),
						a.get(3).getAsFloat(),
						a.get(4).getAsFloat(),
						a.get(5).getAsFloat(),
						a.get(6).getAsFloat() / w,
						a.get(7).getAsFloat() / h,
						a.get(8).getAsFloat() / w,
						a.get(9).getAsFloat() / h,
						true
					);
				glyphs.put(a.get(0).getAsInt(), glyph);
			}
		}
	}

	public static MsdfFont load(Identifier texture, String resource) {
		try (InputStream in = MsdfFont.class.getResourceAsStream(resource)) {
			if (in == null) {
				throw new IllegalStateException("Missing font resource: " + resource);
			}
			return new MsdfFont(texture, new String(in.readAllBytes(), StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new IllegalStateException("Failed to read font resource: " + resource, e);
		}
	}

	public boolean hasGlyph(int codePoint) {
		return glyphs.containsKey(codePoint);
	}

	public Glyph glyph(int codePoint) {
		Glyph glyph = glyphs.get(codePoint);
		return glyph != null ? glyph : glyphs.getOrDefault(63, EMPTY);
	}

	public TextLayout layout(String text) {
		return layouts.computeIfAbsent(text, t -> TextLayout.build(this, t));
	}

	public float width(String text, float size) {
		if (text == null || text.isEmpty()) {
			return 0f;
		}
		return layout(text).width() * size;
	}
}
