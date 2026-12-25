package crolclient.client.render.ttf;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Pure-Java TrueType rasterizer (no AWT, safe on Android / Zalith). Parses cmap, hmtx, loca
 * and glyf tables, flattens quadratic outlines and rasterizes them into a dynamic atlas with
 * 4x4 supersampling. Used for SF Pro and Inter (Cyrillic + Latin).
 */
public final class TtfFont {
	public static final int PAGE_SIZE = 1024;

	public record Glyph(Page page, int u, int v, int w, int h, int xOff, int yOff, float advance, boolean visible) {
	}

	public static final class Page {
		final NativeImage image;
		final DynamicTexture texture;
		final Identifier id;
		int cursorX = 1;
		int cursorY = 1;
		int rowHeight = 0;
		boolean dirty;

		Page(String name, Identifier id) {
			this.id = id;
			this.image = new NativeImage(PAGE_SIZE, PAGE_SIZE, true);
			this.texture = new DynamicTexture(() -> "crolclient ttf " + name, image);
			Minecraft.getInstance().getTextureManager().register(id, texture);
			this.dirty = true;
		}

		void flush() {
			if (dirty) {
				texture.upload();
				dirty = false;
			}
		}
	}

	public static final class Size {
		final float px;
		final float scale;
		final Int2ObjectOpenHashMap<Glyph> glyphs = new Int2ObjectOpenHashMap<>();

		Size(float px, float scale) {
			this.px = px;
			this.scale = scale;
		}
	}

	private final String name;
	private final byte[] data;
	private final int unitsPerEm;
	private final int indexToLocFormat;
	private final int numGlyphs;
	private final int ascender;
	private final int descender;
	private final int numberOfHMetrics;
	private final int[] advances;
	private final int[] cmap;
	private final int cmapFormat;
	private final int[] cmapSegStart;
	private final int[] cmapSegEnd;
	private final int[] cmapSegDelta;
	private final int[] cmapSegRangeOffset;
	private final int cmapRangeOffsetPos;
	private final int cmapGroupsOff;
	private final int cmapGroupsCount;
	private final int cmap12Offset;
	private final int locaOffset;
	private final int locaLength;
	private final int glyfOffset;
	private final int glyfLength;
	private final List<Page> pages = new ArrayList<>();
	private final Map<Integer, Size> sizes = new HashMap<>();
	private final Map<String, float[]> layoutCache = new LinkedHashMapCache(512);
	private final String atlasPrefix;

	private TtfFont(String name, byte[] data) {
		this.name = name;
		this.data = data;
		this.atlasPrefix = "crolclient/textures/font/ttf_" + name;
		int numTables = u16(4);
		int head = 0;
		int hhea = 0;
		int maxp = 0;
		int hmtx = 0;
		int cmapOff = 0;
		int loca = 0;
		int glyf = 0;
		int locaLength = 0;
		int glyfLength = 0;
		for (int i = 0; i < numTables; i++) {
			int e = 12 + i * 16;
			String tag = new String(data, e, 4, StandardCharsets.US_ASCII);
			int off = s32(e + 8);
			int len = s32(e + 12);
			switch (tag) {
				case "head" -> head = off;
				case "hhea" -> hhea = off;
				case "maxp" -> maxp = off;
				case "hmtx" -> hmtx = off;
				case "cmap" -> cmapOff = off;
				case "loca" -> {
					loca = off;
					locaLength = len;
				}
				case "glyf" -> {
					glyf = off;
					glyfLength = len;
				}
				// lengths are captured above (locaLength / glyfLength)
				default -> {
				}
			}
		}
		this.unitsPerEm = Math.max(16, u16(head + 18));
		this.indexToLocFormat = s16(head + 50);
		this.ascender = s16(hhea + 4);
		this.descender = s16(hhea + 6);
		this.numberOfHMetrics = u16(hhea + 34);
		this.numGlyphs = u16(maxp + 4);
		this.locaOffset = loca;
		this.glyfOffset = glyf;
		this.locaLength = locaLength;
		this.glyfLength = glyfLength;
		this.advances = new int[numGlyphs];
		for (int i = 0; i < numGlyphs; i++) {
			int idx = Math.min(i, numberOfHMetrics - 1);
			advances[i] = u16(hmtx + idx * 4);
		}
		// cmap: pick format 12 (3,10) or (3,1)/(0,x) format 4
		int best12 = -1;
		int best4 = -1;
		int count = u16(cmapOff + 2);
		for (int i = 0; i < count; i++) {
			int rec = cmapOff + 4 + i * 8;
			int platform = u16(rec);
			int encoding = u16(rec + 2);
			int sub = cmapOff + s32(rec + 4);
			int format = u16(sub);
			if (format == 12 && ((platform == 3 && encoding == 10) || platform == 0)) {
				best12 = sub;
			} else if (format == 4 && ((platform == 3 && encoding == 1) || platform == 0)) {
				if (best4 < 0) {
					best4 = sub;
				}
			}
		}
		if (best12 >= 0) {
			this.cmapFormat = 12;
			this.cmap12Offset = best12;
			this.cmapGroupsCount = Math.max(0, s32(best12 + 12));
			this.cmapGroupsOff = best12 + 16;
			this.cmapSegStart = null;
			this.cmapSegEnd = null;
			this.cmapSegDelta = null;
			this.cmapSegRangeOffset = null;
			this.cmapRangeOffsetPos = 0;
			this.cmap = new int[0];
		} else if (best4 >= 0) {
			this.cmapFormat = 4;
			int segCount = u16(best4 + 6) / 2;
			int endOff = best4 + 14;
			int startOff = endOff + segCount * 2 + 2;
			int deltaOff = startOff + segCount * 2;
			int rangeOff = deltaOff + segCount * 2;
			this.cmapSegStart = new int[segCount];
			this.cmapSegEnd = new int[segCount];
			this.cmapSegDelta = new int[segCount];
			this.cmapSegRangeOffset = new int[segCount];
			for (int i = 0; i < segCount; i++) {
				cmapSegEnd[i] = u16(endOff + i * 2);
				cmapSegStart[i] = u16(startOff + i * 2);
				cmapSegDelta[i] = s16(deltaOff + i * 2);
				cmapSegRangeOffset[i] = u16(rangeOff + i * 2);
			}
			this.cmapRangeOffsetPos = rangeOff;
			this.cmap12Offset = 0;
			this.cmapGroupsCount = 0;
			this.cmapGroupsOff = 0;
			this.cmap = new int[0];
		} else {
			throw new IllegalStateException("TTF " + name + " has no usable cmap");
		}
	}

	public static TtfFont load(String name, String resource) {
		try (InputStream in = TtfFont.class.getResourceAsStream(resource)) {
			if (in == null) {
				throw new IllegalStateException("Missing font resource " + resource);
			}
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			int n;
			while ((n = in.read(buf)) > 0) {
				out.write(buf, 0, n);
			}
			return new TtfFont(name, out.toByteArray());
		} catch (IOException e) {
			throw new IllegalStateException("Cannot read font " + resource, e);
		}
	}

	// ---- binary helpers ----
	private int u8(int o) {
		return data[o] & 0xFF;
	}

	private int s8(int o) {
		return data[o];
	}

	private int u16(int o) {
		return ((data[o] & 0xFF) << 8) | (data[o + 1] & 0xFF);
	}

	private int s16(int o) {
		return (short) (((data[o] & 0xFF) << 8) | (data[o + 1] & 0xFF));
	}

	private int s32(int o) {
		return ((data[o] & 0xFF) << 24) | ((data[o + 1] & 0xFF) << 16) | ((data[o + 2] & 0xFF) << 8) | (data[o + 3] & 0xFF);
	}

	private int u32(int o) {
		return s32(o);
	}

	private int glyphId(int codePoint) {
		if (cmapFormat == 12) {
			int lo = 0;
			int hi = cmapGroupsCount - 1;
			while (lo <= hi) {
				int mid = (lo + hi) >>> 1;
				int g = cmapGroupsOff + mid * 12;
				int start = u32(g);
				int end = u32(g + 4);
				if (codePoint < start) {
					hi = mid - 1;
				} else if (codePoint > end) {
					lo = mid + 1;
				} else {
					int id = u32(g + 8) + (codePoint - start);
					return id < numGlyphs ? id : 0;
				}
			}
			return 0;
		}
		int n = cmapSegEnd.length;
		for (int i = 0; i < n; i++) {
			if (codePoint <= cmapSegEnd[i]) {
				if (codePoint < cmapSegStart[i]) {
					return 0;
				}
				int ro = cmapSegRangeOffset[i];
				if (ro == 0) {
					return (codePoint + cmapSegDelta[i]) & 0xFFFF;
				}
				int pos = cmapRangeOffsetPos + i * 2 + ro + (codePoint - cmapSegStart[i]) * 2;
				if (pos < 0 || pos + 1 >= data.length) {
					return 0;
				}
				int gid = u16(pos);
				if (gid == 0) {
					return 0;
				}
				return (gid + cmapSegDelta[i]) & 0xFFFF;
			}
		}
		return 0;
	}

	public boolean canDisplay(int codePoint) {
		return glyphId(codePoint) != 0 && codePoint != ' ';
	}

	private int glyphOffset(int gid) {
		if (gid < 0 || gid >= numGlyphs) {
			return -1;
		}
		if (indexToLocFormat == 0) {
			int off = u16(locaOffset + gid * 2) * 2;
			int next = u16(locaOffset + gid * 2 + 2) * 2;
			return next <= off ? -1 : glyfOffset + off;
		}
		int off = u32(locaOffset + gid * 4);
		int next = u32(locaOffset + gid * 4 + 4);
		return next <= off ? -1 : glyfOffset + off;
	}

	private Size size(float px) {
		int key = Math.max(6, Math.round(px));
		return sizes.computeIfAbsent(key, k -> new Size(k, k / (float) unitsPerEm));
	}

	private Page nextPage() {
		int index = pages.size();
		Identifier id = Identifier.fromNamespaceAndPath("crolclient", atlasPrefix.substring("crolclient/".length()) + "_" + index);
		Page page = new Page(name + index, id);
		pages.add(page);
		return page;
	}

	private synchronized Page allocate(int w, int h) {
		if (pages.isEmpty()) {
			nextPage();
		}
		Page page = pages.get(pages.size() - 1);
		if (page.cursorX + w + 1 > PAGE_SIZE) {
			page.cursorX = 1;
			page.cursorY += page.rowHeight + 1;
			page.rowHeight = 0;
		}
		if (page.cursorY + h + 1 > PAGE_SIZE) {
			page.flush();
			page = nextPage();
		}
		page.cursorX += w + 1;
		page.rowHeight = Math.max(page.rowHeight, h);
		return page;
	}

	public void flush() {
		for (Page p : pages) {
			p.flush();
		}
	}

	public Identifier atlasId(int page) {
		if (pages.isEmpty()) {
			nextPage();
		}
		return pages.get(Math.min(page, pages.size() - 1)).id;
	}

	// ---- outline extraction ----
	private static final class Outline {
		final List<float[]> contours = new ArrayList<>(); // each: [x0,y0,x1,y1,...] flattened polygon (closure implicit)
	}

	private Outline loadOutline(int gid, float scale, float dx, float dy, int depth) {
		Outline out = new Outline();
		if (depth > 6) {
			return out;
		}
		int off = glyphOffset(gid);
		if (off < 0 || off + 10 > data.length) {
			return out;
		}
		int contours = s16(off);
		if (contours >= 0) {
			int p = off + 10;
			int[] endPts = new int[contours];
			for (int i = 0; i < contours; i++) {
				endPts[i] = u16(p);
				p += 2;
			}
			int instrLen = u16(p);
			p += 2 + instrLen;
			int numPoints = contours == 0 ? 0 : endPts[contours - 1] + 1;
			int[] flags = new int[numPoints];
			int i = 0;
			while (i < numPoints) {
				int fl = u8(p++);
				flags[i++] = fl;
				if ((fl & 0x08) != 0) {
					int rep = u8(p++);
					for (int r = 0; r < rep && i < numPoints; r++) {
						flags[i++] = fl;
					}
				}
			}
			int[] xs = new int[numPoints];
			int x = 0;
			for (i = 0; i < numPoints; i++) {
				int fl = flags[i];
				if ((fl & 0x02) != 0) {
					int v = u8(p++);
					x += (fl & 0x10) != 0 ? v : -v;
				} else if ((fl & 0x10) == 0) {
					x += s16(p);
					p += 2;
				}
				xs[i] = x;
			}
			int[] ys = new int[numPoints];
			int y = 0;
			for (i = 0; i < numPoints; i++) {
				int fl = flags[i];
				if ((fl & 0x04) != 0) {
					int v = u8(p++);
					y += (fl & 0x20) != 0 ? v : -v;
				} else if ((fl & 0x20) == 0) {
					y += s16(p);
					p += 2;
				}
				ys[i] = y;
			}
			int start = 0;
			for (int c = 0; c < contours; c++) {
				int end = endPts[c];
				if (end >= start && end < numPoints) {
					flattenContour(flags, xs, ys, start, end, scale, dx, dy, out);
				}
				start = end + 1;
			}
			return out;
		}
		// composite glyph
		int p = off + 10;
		boolean more = true;
		while (more && p + 4 <= data.length) {
			int flags = u16(p);
			int component = u16(p + 2);
			p += 4;
			float cdx;
			float cdy;
			if ((flags & 0x0001) != 0) {
				if ((flags & 0x0002) != 0) {
					cdx = s16(p);
					cdy = s16(p + 2);
				} else {
					cdx = u16(p);
					cdy = u16(p + 2);
				}
				p += 4;
			} else {
				if ((flags & 0x0002) != 0) {
					cdx = s8(p);
					cdy = s8(p + 1);
				} else {
					cdx = u8(p);
					cdy = u8(p + 1);
				}
				p += 2;
			}
			float a = 1f;
			float b = 0f;
			float cc = 0f;
			float d = 1f;
			if ((flags & 0x0008) != 0) {
				a = d = f2dot14(p);
				p += 2;
			} else if ((flags & 0x0040) != 0) {
				a = f2dot14(p);
				d = f2dot14(p + 2);
				p += 4;
			} else if ((flags & 0x0080) != 0) {
				a = f2dot14(p);
				b = f2dot14(p + 2);
				cc = f2dot14(p + 4);
				d = f2dot14(p + 6);
				p += 8;
			}
			boolean scaled = (flags & 0x0008) != 0 || (flags & 0x0040) != 0 || (flags & 0x0080) != 0;
			if ((flags & 0x0002) == 0 || !scaled) {
				Outline child = loadOutline(component, scale, dx + cdx * scale, dy + cdy * scale, depth + 1);
				out.contours.addAll(child.contours);
			} else {
				// Apply 2x2 transform to child outline in font units
				Outline child = loadOutline(component, scale, 0f, 0f, depth + 1);
				float inv = 1f / scale;
				for (float[] c : child.contours) {
					for (int k = 0; k < c.length; k += 2) {
						float ux = c[k] * inv;
						float uy = c[k + 1] * inv;
						float nx = (a * ux + cc * uy + cdx) * scale + dx;
						float ny = (b * ux + d * uy + cdy) * scale + dy;
						c[k] = nx;
						c[k + 1] = ny;
					}
					out.contours.add(c);
				}
			}
			more = (flags & 0x0020) != 0;
		}
		return out;
	}

	private float f2dot14(int o) {
		return s16(o) / 16384f;
	}

	/**
	 * Converts one TrueType contour (on/off curve points) to a closed polygon in raster pixel
	 * coordinates. scale = px/unitsPerEm, dx/dy = offset in pixels (y down).
	 */
	private void flattenContour(int[] flags, int[] xs, int[] ys, int start, int end, float scale, float dx, float dy, Outline out) {
		int n = end - start + 1;
		List<float[]> pts = new ArrayList<>(n);
		List<Boolean> on = new ArrayList<>(n);
		for (int i = start; i <= end; i++) {
			pts.add(new float[]{xs[i] * scale + dx, -ys[i] * scale + dy});
			on.add((flags[i] & 0x01) != 0);
		}
		List<float[]> poly = new ArrayList<>();
		float[] startPt;
		int idx = 0;
		if (on.get(0)) {
			startPt = pts.get(0);
			idx = 1;
		} else if (on.get(n - 1)) {
			startPt = pts.get(n - 1);
		} else {
			startPt = mid(pts.get(n - 1), pts.get(0));
		}
		poly.add(startPt);
		float[] cur = startPt;
		for (int k = 0; k < n; k++) {
			int i = (idx + k) % n;
			float[] p = pts.get(i);
			if (on.get(i)) {
				poly.add(p);
				cur = p;
			} else {
				int ni = (i + 1) % n;
				float[] next = pts.get(ni);
				float[] endPt = on.get(ni) ? next : mid(p, next);
				// quadratic bezier cur -> p(control) -> endPt
				int steps = 6;
				for (int s = 1; s <= steps; s++) {
					float t = s / (float) steps;
					float u = 1f - t;
					float qx = u * u * cur[0] + 2f * u * t * p[0] + t * t * endPt[0];
					float qy = u * u * cur[1] + 2f * u * t * p[1] + t * t * endPt[1];
					poly.add(new float[]{qx, qy});
				}
				cur = endPt;
				if (!on.get(ni)) {
					// skip next point next iteration by advancing k
					k++;
				}
			}
		}
		float[] arr = new float[poly.size() * 2];
		for (int i = 0; i < poly.size(); i++) {
			arr[i * 2] = poly.get(i)[0];
			arr[i * 2 + 1] = poly.get(i)[1];
		}
		out.contours.add(arr);
	}

	private static float[] mid(float[] a, float[] b) {
		return new float[]{(a[0] + b[0]) * 0.5f, (a[1] + b[1]) * 0.5f};
	}

	private Glyph rasterize(Size sz, int codePoint) {
		int gid = glyphId(codePoint);
		float advance = (gid >= 0 && gid < advances.length ? advances[gid] : unitsPerEm * 0.3f) * sz.scale;
		if (gid == 0) {
			return new Glyph(null, 0, 0, 0, 0, 0, 0, advance, false);
		}
		// outline in font pixel space: x right, y up, baseline at 0
		Outline outline = loadOutline(gid, sz.scale, 0f, 0f, 0);
		if (outline.contours.isEmpty()) {
			return new Glyph(null, 0, 0, 0, 0, 0, 0, advance, false);
		}
		float minX = Float.MAX_VALUE;
		float minY = Float.MAX_VALUE;
		float maxX = -Float.MAX_VALUE;
		float maxY = -Float.MAX_VALUE;
		for (float[] c : outline.contours) {
			for (int i = 0; i < c.length; i += 2) {
				minX = Math.min(minX, c[i]);
				maxX = Math.max(maxX, c[i]);
				minY = Math.min(minY, c[i + 1]);
				maxY = Math.max(maxY, c[i + 1]);
			}
		}
		int pad = 1;
		int bx0 = (int) Math.floor(minX) - pad;
		int bx1 = (int) Math.ceil(maxX) + pad;
		int by0 = (int) Math.floor(minY) - pad;
		int by1 = (int) Math.ceil(maxY) + pad;
		int w = Math.max(1, bx1 - bx0);
		int h = Math.max(1, by1 - by0);
		if (w > 240 || h > 240) {
			return new Glyph(null, 0, 0, 0, 0, 0, 0, advance, false);
		}
		// convert contours to bitmap space: x = x - bx0, y = by1 - y (row 0 top)
		float[][] polys = new float[outline.contours.size()][];
		for (int ci = 0; ci < outline.contours.size(); ci++) {
			float[] c = outline.contours.get(ci);
			float[] p = new float[c.length];
			for (int i = 0; i < c.length; i += 2) {
				p[i] = c[i] - bx0;
				p[i + 1] = by1 - c[i + 1];
			}
			polys[ci] = p;
		}
		int ss = 4;
		byte[] alpha = new byte[w * h];
		float[] xs = new float[64];
		int[] dirs = new int[64];
		for (int row = 0; row < h; row++) {
			for (int sub = 0; sub < ss; sub++) {
				float sy = row + (sub + 0.5f) / ss;
				int n = 0;
				for (float[] p : polys) {
					int len = p.length;
					for (int i = 0; i < len; i += 2) {
						float x0 = p[i];
						float y0 = p[i + 1];
						int j = (i + 2) % len;
						float x1 = p[j];
						float y1 = p[j + 1];
						if ((y0 <= sy && y1 > sy) || (y1 <= sy && y0 > sy)) {
							if (n >= xs.length) {
								xs = java.util.Arrays.copyOf(xs, xs.length * 2);
								dirs = java.util.Arrays.copyOf(dirs, dirs.length * 2);
							}
							xs[n] = x0 + (sy - y0) / (y1 - y0) * (x1 - x0);
							dirs[n] = y1 > y0 ? 1 : -1;
							n++;
						}
					}
				}
				if (n == 0) {
					continue;
				}
				// insertion sort by x
				for (int i = 1; i < n; i++) {
					float xv = xs[i];
					int dv = dirs[i];
					int j = i - 1;
					while (j >= 0 && xs[j] > xv) {
						xs[j + 1] = xs[j];
						dirs[j + 1] = dirs[j];
						j--;
					}
					xs[j + 1] = xv;
					dirs[j + 1] = dv;
				}
				int winding = 0;
				int seg = 0;
				for (int col = 0; col < w; col++) {
					int hits = 0;
					for (int subx = 0; subx < ss; subx++) {
						float px = col + (subx + 0.5f) / ss;
						// advance winding to px
						while (seg < n && xs[seg] <= px) {
							winding += dirs[seg];
							seg++;
						}
						if (winding != 0) {
							hits++;
						}
					}
					if (hits > 0) {
						int idx = row * w + col;
						int add = Math.round(hits * 255f / ss);
						int val = (alpha[idx] & 0xFF) + Math.round(add / (float) ss);
						alpha[idx] = (byte) Math.min(255, val);
					}
				}
			}
		}
		// pack into atlas
		Page page;
		int u;
		int v;
		synchronized (this) {
			page = allocate(w, h);
			u = page.cursorX - w - 1;
			v = page.cursorY;
			for (int row = 0; row < h; row++) {
				for (int col = 0; col < w; col++) {
					int a = alpha[row * w + col] & 0xFF;
					if (a > 0) {
						page.image.setPixel(u + col, v + row, (a << 24) | 0xFFFFFF);
					}
				}
			}
			page.dirty = true;
		}
		int xOff = bx0;
		int yOff = -by1;
		return new Glyph(page, u, v, w, h, xOff, yOff, advance, true);
	}

	public Glyph glyph(Size sz, int codePoint) {
		Glyph g = sz.glyphs.get(codePoint);
		if (g == null) {
			g = rasterize(sz, codePoint);
			sz.glyphs.put(codePoint, g);
		}
		return g;
	}

	/** Returns [penX, quads...] layout in GUI units for the given size. */
	public float[] layout(String text, float size, float guiScale) {
		if (text == null || text.isEmpty()) {
			return new float[]{0f};
		}
		float px = Math.max(6f, size * guiScale);
		int pxKey = Math.round(px);
		String key = pxKey + "|" + text;
		float[] cached = layoutCache.get(key);
		if (cached != null) {
			return cached;
		}
		Size sz = size(pxKey);
		float inv = 1f / guiScale;
		float cursor = 0f;
		float[] quads = new float[text.length() * 8 + 8];
		int n = 0;
		float pen = 0f;
		for (int i = 0; i < text.length(); ) {
			int cp = text.codePointAt(i);
			i += Character.charCount(cp);
			Glyph g = glyph(sz, cp);
			if (g.visible()) {
				float qx0 = (cursor + g.xOff()) * inv;
				float qy0 = (g.yOff()) * inv;
				float qx1 = qx0 + g.w() * inv;
				float qy1 = qy0 + g.h() * inv;
				quads[n++] = qx0;
				quads[n++] = qy0;
				quads[n++] = qx1;
				quads[n++] = qy1;
				quads[n++] = g.u() / (float) PAGE_SIZE;
				quads[n++] = g.v() / (float) PAGE_SIZE;
				quads[n++] = (g.u() + g.w()) / (float) PAGE_SIZE;
				quads[n++] = (g.v() + g.h()) / (float) PAGE_SIZE;
			}
			cursor += g.advance();
			pen += g.advance() * inv;
		}
		float[] result = new float[n + 1];
		result[0] = pen;
		System.arraycopy(quads, 0, result, 1, n);
		layoutCache.put(key, result);
		return result;
	}

	public float width(String text, float size, float guiScale) {
		float[] l = layout(text, size, guiScale);
		return l[0];
	}

	public Glyph glyphFor(float size, float guiScale, int codePoint) {
		return glyph(size(Math.max(6f, size * guiScale)), codePoint);
	}

	public float ascentRatio() {
		return ascender / (float) unitsPerEm;
	}

	public float descentRatio() {
		return -descender / (float) unitsPerEm;
	}

	/** Small accessor used by the render state. */
	public Identifier pageId(Glyph g) {
		return g.page() != null ? g.page().id : atlasId(0);
	}

	private static final class LinkedHashMapCache extends java.util.LinkedHashMap<String, float[]> {
		private final int max;

		LinkedHashMapCache(int max) {
			super(128, 0.75f, true);
			this.max = max;
		}

		@Override
		protected boolean removeEldestEntry(Map.Entry<String, float[]> eldest) {
			return size() > max;
		}
	}
}
