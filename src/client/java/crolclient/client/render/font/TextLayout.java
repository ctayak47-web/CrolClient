package crolclient.client.render.font;

import java.util.Arrays;

public record TextLayout(float[] quads, float width) {
	static TextLayout build(MsdfFont font, String text) {
		float[] data = new float[Math.max(16, text.length() * 8)];
		int n = 0;
		float cursor = 0f;
		for (int i = 0; i < text.length(); i = text.offsetByCodePoints(i, 1)) {
			MsdfFont.Glyph g = font.glyph(text.codePointAt(i));
			if (g.visible()) {
				if (n + 8 > data.length) {
					data = Arrays.copyOf(data, data.length * 2);
				}
				data[n++] = cursor + g.left();
				data[n++] = font.baseline + g.top();
				data[n++] = cursor + g.right();
				data[n++] = font.baseline + g.bottom();
				data[n++] = g.u0();
				data[n++] = g.v0();
				data[n++] = g.u1();
				data[n++] = g.v1();
			}
			cursor += g.advance();
		}
		return new TextLayout(Arrays.copyOf(data, n), cursor);
	}
}
