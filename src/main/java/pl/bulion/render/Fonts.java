package pl.bulion.render;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import pl.bulion.Bulion;
import pl.bulion.module.Module;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Napisy moda: wygładzona czcionka Inter (SIL OFL 1.1) albo czcionka gry, gdy moduł „Nowa czcionka” jest wyłączony.
 * Litery są rasteryzowane w docelowej wielkości w pikselach ekranu, więc są ostre przy każdej skali.
 * Wymiary odpowiadają czcionce gry (wiersz 9 jednostek), obsługiwane są kody § kolorów i pogrubienia.
 */
public final class Fonts {
	private static final float EM = 9, BASELINE = 7.25F;
	private static final int WORLD_PIXELS = 36, MIN_PIXELS = 8, MAX_PIXELS = 72, MAX_ATLASES = 10;
	private static final String EXTRA = "„”‚’‘“–—…•€™«»×÷·";
	private static final int[] CODES = new int[16];
	/** Znak -> numer w atlasie i szerokość; te same dla każdej wielkości. */
	private static final Map<Character, Integer> INDEX = new LinkedHashMap<Character, Integer>();
	private static float[] advances;
	private static Font font;
	private static boolean failed;

	private static final FloatBuffer MODEL = BufferUtils.createFloatBuffer(16), PROJECTION = BufferUtils.createFloatBuffer(16);
	private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);

	static {
		for (int i = 0; i < 16; i++) {
			int bright = (i >> 3 & 1) * 85;
			int r = (i >> 2 & 1) * 170 + bright, g = (i >> 1 & 1) * 170 + bright, b = (i & 1) * 170 + bright;
			if (i == 6) r += 85;
			CODES[i] = r << 16 | g << 8 | b;
		}
	}

	private static final class Atlas {
		int texture, cellW, cellH, columns, width, height, pad, ascent;
	}

	private static final Map<Integer, Atlas> ATLASES = new LinkedHashMap<Integer, Atlas>(16, 0.75F, true);

	private Fonts() {
	}

	private static TextRenderer vanilla() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc == null ? null : mc.textRenderer;
	}

	private static boolean modern() {
		Module m = Bulion.modules().get("font");
		return m != null && m.isEnabled() && load();
	}

	private static boolean load() {
		if (font != null) return true;
		if (failed) return false;
		try {
			InputStream in = Fonts.class.getResourceAsStream("/assets/bulion/font/inter-medium.ttf");
			if (in == null) throw new IllegalStateException("brak pliku czcionki");
			Font loaded;
			try {
				loaded = Font.createFont(Font.TRUETYPE_FONT, in);
			} finally {
				in.close();
			}
			StringBuilder chars = new StringBuilder();
			for (char c = 32; c < 127; c++) chars.append(c);
			for (char c = 0xA1; c < 0x180; c++) chars.append(c);
			chars.append(EXTRA);
			FontRenderContext context = new FontRenderContext(null, true, true);
			Font big = loaded.deriveFont(100F);
			List<Float> widths = new ArrayList<Float>();
			for (int i = 0; i < chars.length(); i++) {
				char c = chars.charAt(i);
				if (INDEX.containsKey(c) || !loaded.canDisplay(c)) continue;
				INDEX.put(c, INDEX.size());
				widths.add((float) big.getStringBounds(String.valueOf(c), context).getWidth() / 100 * EM);
			}
			advances = new float[widths.size()];
			for (int i = 0; i < advances.length; i++) advances[i] = widths.get(i);
			font = loaded;
			return true;
		} catch (Exception e) {
			fail(e);
		} catch (LinkageError e) {
			fail(e);
		} catch (InternalError e) {
			fail(e);
		}
		return false;
	}

	private static void fail(Throwable e) {
		failed = true;
		Bulion.LOG.error("Nie udało się wczytać czcionki, używam czcionki gry", e);
	}

	private static Atlas atlas(int pixels) {
		Atlas a = ATLASES.get(pixels);
		if (a != null) return a;
		a = new Atlas();
		Font sized = font.deriveFont((float) pixels);
		a.pad = 2;
		a.ascent = (int) Math.ceil(pixels * 1.05F);
		a.cellW = (int) Math.ceil(pixels * 1.25F) + 2 * a.pad;
		a.cellH = a.ascent + (int) Math.ceil(pixels * 0.35F) + 2 * a.pad;
		a.width = 256;
		while (a.width / a.cellW * (long) a.width < (long) INDEX.size() * a.cellH) a.width *= 2;
		a.columns = a.width / a.cellW;
		a.height = 256;
		while (a.height < (INDEX.size() + a.columns - 1) / a.columns * a.cellH) a.height *= 2;

		BufferedImage image = new BufferedImage(a.width, a.height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setFont(sized);
		g.setColor(Color.WHITE);
		for (Map.Entry<Character, Integer> e : INDEX.entrySet()) {
			int i = e.getValue();
			g.drawString(e.getKey().toString(), i % a.columns * a.cellW + a.pad, i / a.columns * a.cellH + a.pad + a.ascent);
		}
		g.dispose();
		int[] argb = image.getRGB(0, 0, a.width, a.height, null, 0, a.width);
		ByteBuffer data = BufferUtils.createByteBuffer(argb.length * 4);
		// Biały kolor wszędzie, sama alfa niesie kształt: brak ciemnych obwódek przy filtrowaniu.
		for (int p : argb) data.put((byte) 255).put((byte) 255).put((byte) 255).put((byte) (p >>> 24));
		data.flip();

		a.texture = GL11.glGenTextures();
		GlStateManager.bindTexture(a.texture);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
		GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
		GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, a.width, a.height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
		ATLASES.put(pixels, a);
		if (ATLASES.size() > MAX_ATLASES) {
			Iterator<Atlas> oldest = ATLASES.values().iterator();
			GlStateManager.deleteTexture(oldest.next().texture);
			oldest.remove();
		}
		return a;
	}

	// --- Wymiary

	private static float advance(char c) {
		Integer i = INDEX.get(c);
		if (i != null) return advances[i];
		TextRenderer t = vanilla();
		return t == null ? 6 : t.getStringWidth(String.valueOf(c));
	}

	private static float exactWidth(String s) {
		float w = 0;
		boolean bold = false;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '§' && i + 1 < s.length()) {
				int code = code(s.charAt(++i));
				if (code == 17) bold = true;
				else if (code <= 15 && code >= 0 || code == 21) bold = false;
				continue;
			}
			w += advance(c) + (bold ? 0.4F : 0);
		}
		return w;
	}

	/** 0-15 kolory, 16-20 style (17 = pogrubienie), 21 reset, -1 nieznany. */
	private static int code(char c) {
		return "0123456789abcdefklmnor".indexOf(Character.toLowerCase(c));
	}

	public static int width(String s) {
		return modern() ? (int) Math.ceil(exactWidth(s)) : vanilla().getStringWidth(s);
	}

	/** Najdłuższy początek napisu mieszczący się w szerokości. */
	public static String trim(String s, float w) {
		if (!modern()) return vanilla().trimToWidth(s, (int) w);
		if (exactWidth(s) <= w) return s;
		int end = s.length();
		while (end > 0 && exactWidth(s.substring(0, end)) > w) end--;
		// Nie zostawiaj urwanego kodu koloru.
		if (end > 0 && s.charAt(end - 1) == '§') end--;
		return s.substring(0, end);
	}

	/** Zawijanie po słowach. */
	public static List<String> wrap(String s, float w) {
		List<String> out = new ArrayList<String>();
		StringBuilder line = new StringBuilder();
		for (String word : s.split(" ")) {
			String longer = line.length() == 0 ? word : line + " " + word;
			if (line.length() > 0 && width(longer) > w) {
				out.add(line.toString());
				line.setLength(0);
				line.append(word);
			} else {
				line.setLength(0);
				line.append(longer);
			}
		}
		out.add(line.toString());
		return out;
	}

	// --- Rysowanie

	public static void centered(String s, float x, float y, int color, boolean shadow) {
		draw(s, x - width(s) / 2F, y, color, shadow);
	}

	/** {@code y} to górna krawędź liter, jak w czcionce gry. */
	public static void draw(String s, float x, float y, int color, boolean shadow) {
		if (color >>> 24 < 4 || s.isEmpty()) return;
		GlStateManager.enableTexture();
		GlStateManager.enableBlend();
		GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		if (!modern()) {
			vanilla().draw(s, x, y, color, shadow);
			return;
		}

		GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODEL);
		GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
		// W GUI rzut jest równoległy; w świecie (perspektywa) nie ma jednej wielkości w pikselach.
		boolean flat = PROJECTION.get(15) == 1 && MODEL.get(1) == 0 && MODEL.get(4) == 0;
		int pixels = WORLD_PIXELS;
		float unit = 0, originX = 0, originY = 0;
		if (flat) {
			GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
			float halfW = VIEWPORT.get(2) / 2F, halfH = VIEWPORT.get(3) / 2F;
			unit = Math.abs(MODEL.get(0) * PROJECTION.get(0) * halfW);
			originX = (MODEL.get(12) * PROJECTION.get(0) + PROJECTION.get(12) + 1) * halfW;
			originY = (1 - MODEL.get(13) * PROJECTION.get(5) - PROJECTION.get(13)) * halfH;
			pixels = Math.max(MIN_PIXELS, Math.min(MAX_PIXELS, (int) Math.ceil(EM * unit - 0.05F)));
		}
		Atlas a = atlas(pixels);
		GlStateManager.disableAlphaTest();
		GlStateManager.bindTexture(a.texture);
		if (shadow) {
			float offset = flat ? Math.max(1, Math.round(unit * 0.5F)) / unit : 0.5F;
			run(s, x + offset, y + offset, color, true, a, pixels, unit, originX, originY);
		}
		List<Object[]> missing = run(s, x, y, color, false, a, pixels, unit, originX, originY);
		GlStateManager.enableAlphaTest();
		GlStateManager.color(1, 1, 1, 1);
		if (missing != null && vanilla() != null) {
			for (Object[] m : missing) vanilla().draw((String) m[0], (Float) m[1], y, (Integer) m[2], shadow);
		}
	}

	/** Jeden przebieg liter; zwraca znaki, których nie ma w czcionce (dorysuje je czcionka gry). */
	private static List<Object[]> run(String s, float x, float y, int color, boolean shadow, Atlas a, int pixels,
			float unit, float originX, float originY) {
		List<Object[]> missing = null;
		float k = EM / pixels, base = y + BASELINE;
		// Linia pisma na granicy piksela, inaczej litery byłyby rozmyte.
		if (unit > 0) base = (Math.round(originY + base * unit) - originY) / unit;
		int current = color;
		boolean bold = false;
		BufferBuilder b = Tessellator.getInstance().getBuffer();
		b.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '§' && i + 1 < s.length()) {
				int code = code(s.charAt(++i));
				if (code >= 0 && code <= 15) {
					current = color & 0xFF000000 | CODES[code];
					bold = false;
				} else if (code == 17) {
					bold = true;
				} else if (code == 21) {
					current = color;
					bold = false;
				}
				continue;
			}
			Integer index = INDEX.get(c);
			if (index == null) {
				if (!shadow) {
					if (missing == null) missing = new ArrayList<Object[]>();
					missing.add(new Object[]{String.valueOf(c), x, current});
				}
			} else if (c != ' ') {
				int ink = shadow ? Colors.fade(0xFF000000, (current >>> 24) / 255F * 0.45F) : current;
				float left = unit > 0 ? (Math.round(originX + x * unit) - originX) / unit : x;
				glyph(b, a, index, left, base, k, ink);
				if (bold) glyph(b, a, index, left + 0.4F, base, k, ink);
			}
			x += advance(c) + (bold ? 0.4F : 0);
		}
		Tessellator.getInstance().draw();
		return missing;
	}

	private static void glyph(BufferBuilder b, Atlas a, int index, float x, float base, float k, int color) {
		int px = index % a.columns * a.cellW, py = index / a.columns * a.cellH;
		float x0 = x - a.pad * k, y0 = base - (a.ascent + a.pad) * k, x1 = x0 + a.cellW * k, y1 = y0 + a.cellH * k;
		double u0 = px / (double) a.width, u1 = (px + a.cellW) / (double) a.width;
		double v0 = py / (double) a.height, v1 = (py + a.cellH) / (double) a.height;
		int r = color >> 16 & 255, g = color >> 8 & 255, bl = color & 255, al = color >>> 24;
		b.vertex(x0, y1, 0).texture(u0, v1).color(r, g, bl, al).next();
		b.vertex(x1, y1, 0).texture(u1, v1).color(r, g, bl, al).next();
		b.vertex(x1, y0, 0).texture(u1, v0).color(r, g, bl, al).next();
		b.vertex(x0, y0, 0).texture(u0, v0).color(r, g, bl, al).next();
	}
}
