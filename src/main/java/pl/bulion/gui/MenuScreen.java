package pl.bulion.gui;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.Window;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import pl.bulion.render.Fonts;
import pl.bulion.Bulion;
import pl.bulion.Lang;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.module.setting.PixelSetting;
import pl.bulion.module.setting.Setting;
import pl.bulion.modules.hud.CrosshairModule;
import pl.bulion.modules.other.ThemeModule;
import pl.bulion.render.Colors;
import pl.bulion.render.Render2D;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Menu pod prawym Shiftem: kategorie | moduły | ustawienia. Ma własną skalę, niezależną od skali GUI gry,
 * więc wszystkie współrzędne są w pikselach menu, a nie w pikselach GUI.
 */
public class MenuScreen extends Screen {
	private static final int TEXT = 0xFFF5EFE7, DIM = 0xFF9A9188, FAINT = 0xFF6B645D;
	private static final int BACK = 0xF5161311, SIDE = 0xFF1C1815, CARD = 0xFF231E1A, HOVER = 0xFF2E2722, TRACK = 0xFF3A332D;
	private static final int PAD = 10, HEADER = 34, SIDE_W = 108, LIST_W = 216, CARD_H = 32, CARD_STEP = 36, CAT_STEP = 24;

	/** Wybór pamiętany między otwarciami menu. */
	private static Category category = Category.HUD;
	private static Module selected;

	/** Klikalny obszar; budowany na nowo przy każdej klatce. */
	private abstract static class Zone {
		float x, y, w, h;

		abstract void click(float mx, float my, int button);

		void drag(float mx, float my) {
		}
	}

	private final List<Zone> zones = new ArrayList<Zone>();
	/** Bieżące wartości animacji, dążące płynnie do celu. */
	private final Map<String, Float> anims = new HashMap<String, Float>();
	private Zone dragging;
	private boolean binding;
	private String search = "";
	private ColorSetting openColor;
	/** Odcień i nasycenie edytowanego koloru (z samego RGB giną przy szarości i czerni). */
	private final float[] hsv = new float[3];
	private int lastRgb;

	private float left, top, panelW, panelH, mx, my, scale = 1;
	private float moduleScroll, settingScroll, moduleTarget, settingTarget, moduleMax, settingMax;
	private long openedAt, listAt, settingsAt, lastFrame;
	private float dt, alpha = 1, open;
	private int c1, c2;

	@Override
	public void init() {
		Keyboard.enableRepeatEvents(true);
		if (openedAt == 0) openedAt = listAt = settingsAt = lastFrame = System.nanoTime();
		scale = Math.max(1, Math.round(client.height / 540F));
		while (scale > 1 && client.width / scale < 480) scale--;
		float vw = client.width / scale, vh = client.height / scale;
		panelW = Math.min(620, vw - 12);
		panelH = Math.min(372, vh - 12);
		left = Math.round((vw - panelW) / 2);
		top = Math.round((vh - panelH) / 2);
	}

	// --- Rysowanie

	@Override
	public void render(int ignoredX, int ignoredY, float partialTicks) {
		long now = System.nanoTime();
		dt = Math.min(0.1F, (now - lastFrame) / 1e9F);
		lastFrame = now;
		mx = Mouse.getX() / scale;
		my = (client.height - 1 - Mouse.getY()) / scale;
		c1 = ThemeModule.first();
		c2 = ThemeModule.second();
		zones.clear();
		open = ease(since(openedAt) / 0.28F);
		alpha = open;

		GlStateManager.pushMatrix();
		try {
			float k = scale / new Window(client).getScaleFactor();
			GlStateManager.scale(k, k, 1);
			Render2D.gradient(0, 0, client.width / scale, client.height / scale, c(0x70000000), c(0xC0000000), false);
			// Okno wyrasta ze środka ekranu.
			float cx = left + panelW / 2, cy = top + panelH / 2, grow = 0.92F + 0.08F * open;
			GlStateManager.translate(cx, cy, 0);
			GlStateManager.scale(grow, grow, 1);
			GlStateManager.translate(-cx, -cy, 0);

			for (int i = 4; i > 0; i--) box(left - i * 2, top - i * 2, panelW + i * 4, panelH + i * 4, 10 + i * 2, 0x14000000);
			box(left, top, panelW, panelH, 10, BACK);
			box(left + 4, top + 4, SIDE_W - 4, panelH - 8, 8, SIDE);
			renderSide();
			renderHeader();
			renderModules();
			renderSettings();
		} finally {
			GL11.glDisable(GL11.GL_SCISSOR_TEST);
			GlStateManager.popMatrix();
			alpha = 1;
		}
	}

	private void renderSide() {
		float x = left + 14, y = top + 14;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0);
		GlStateManager.scale(2, 2, 1);
		gradientText("Bulion", 0, 0);
		GlStateManager.popMatrix();
		text("Visuals 1.1", x, y + 19, FAINT);

		float first = top + 56;
		// Podświetlenie przesuwa się między kategoriami.
		float slide = anim("category", category.ordinal(), 14);
		float shown = anim("searching", search.isEmpty() ? 1 : 0, 14);
		float ry = first + slide * CAT_STEP;
		Render2D.roundedGradient(left + 10, ry, SIDE_W - 16, 20, 6, c(Colors.fade(c1, 0.9F * shown)), c(Colors.fade(c2, 0.9F * shown)), true);
		for (final Category cat : Category.values()) {
			float cy = first + cat.ordinal() * CAT_STEP;
			boolean active = cat == category && search.isEmpty();
			float hover = anim("cat" + cat, !active && over(left + 10, cy, SIDE_W - 16, 20) ? 1 : 0, 14);
			box(left + 10, cy, SIDE_W - 16, 20, 6, Colors.fade(HOVER, hover));
			int on = 0;
			List<Module> all = Bulion.modules().byCategory(cat);
			for (Module m : all) if (m.isEnabled()) on++;
			text(Lang.t(cat.title), left + 18 + 2 * hover, cy + 6, active ? 0xFFFFFFFF : Colors.mix(DIM, TEXT, hover));
			String count = String.valueOf(on);
			if (on > 0) text(count, left + SIDE_W - 14 - width(count), cy + 6, active ? 0xFFFFFFFF : FAINT);
			zone(left + 10, cy, SIDE_W - 16, 20, new Zone() {
				void click(float x, float y, int button) {
					if (category == cat && search.isEmpty()) return;
					category = cat;
					search = "";
					select(null);
					resetList();
				}
			});
		}

		float ly = top + panelH - 56, half = (SIDE_W - 20) / 2F;
		float english = anim("lang", Lang.isEnglish() ? 1 : 0, 14);
		box(left + 10, ly, SIDE_W - 16, 20, 6, CARD);
		Render2D.roundedGradient(left + 12 + half * english, ly + 2, half, 16, 5, c(c1), c(c2), true);
		centered("Polski", left + 12 + half / 2, ly + 6, Colors.mix(0xFFFFFFFF, DIM, english));
		centered("English", left + 12 + half * 1.5F, ly + 6, Colors.mix(DIM, 0xFFFFFFFF, english));
		for (int i = 0; i < 2; i++) {
			final boolean en = i == 1;
			zone(left + 10 + i * (half + 2), ly, half + 2, 20, new Zone() {
				void click(float x, float y, int button) {
					Lang.setEnglish(en);
				}
			});
		}

		float by = top + panelH - 32;
		float hover = anim("hud", over(left + 10, by, SIDE_W - 16, 20) ? 1 : 0, 14);
		box(left + 10, by, SIDE_W - 16, 20, 6, Colors.mix(CARD, TRACK, hover));
		centered(Lang.t("Przesuń HUD"), left + 10 + (SIDE_W - 16) / 2F, by + 6, TEXT);
		zone(left + 10, by, SIDE_W - 16, 20, new Zone() {
			void click(float x, float y, int button) {
				client.setScreen(new HudEditorScreen());
			}
		});
	}

	private void renderHeader() {
		float x = left + SIDE_W + PAD, w = LIST_W, y = top + 10;
		box(x, y, w, 18, 6, CARD);
		float typing = anim("typing", search.isEmpty() ? 0 : 1, 14);
		gradientLine(x + 6, y + 17, (w - 12) * typing, 1);
		boolean blink = System.nanoTime() / 500000000L % 2 == 0;
		if (search.isEmpty()) text(Lang.t("Pisz, aby wyszukać moduł"), x + 8, y + 5, FAINT);
		else text(trimStart(search, w - 24) + (blink ? "_" : ""), x + 8, y + 5, TEXT);
	}

	private List<Module> visibleModules() {
		if (search.isEmpty()) return Bulion.modules().byCategory(category);
		String wanted = search.toLowerCase(Locale.ROOT);
		List<Module> out = new ArrayList<Module>();
		for (Module m : Bulion.modules().all()) {
			if ((m.getName() + " " + m.getDescription()).toLowerCase(Locale.ROOT).contains(wanted)) out.add(m);
		}
		return out;
	}

	private void renderModules() {
		float x = left + SIDE_W + PAD, y0 = top + HEADER, h = panelH - HEADER - 8, w = LIST_W;
		List<Module> modules = visibleModules();
		if ((selected == null || !modules.contains(selected)) && !modules.isEmpty()) select(modules.get(0));
		moduleMax = Math.max(0, modules.size() * CARD_STEP - 4 - h);
		moduleTarget = Math.max(0, Math.min(moduleMax, moduleTarget));
		moduleScroll += (moduleTarget - moduleScroll) * smooth(16);
		if (modules.isEmpty()) {
			centered(Lang.t("Nic nie znaleziono"), x + w / 2, y0 + 30, DIM);
			return;
		}
		scissor(x - 2, y0 - 2, w + 4, h + 4);
		for (int i = 0; i < modules.size(); i++) {
			final Module m = modules.get(i);
			float y = y0 + i * CARD_STEP - moduleScroll;
			if (y + CARD_H < y0 || y > y0 + h) continue;
			// Karty wjeżdżają jedna po drugiej.
			float in = ease((since(listAt) - Math.min(i, 9) * 0.03F) / 0.25F);
			alpha = open * in;
			float cx = x + (1 - in) * 14;
			boolean over = inside(y0, h) && over(x, y, w, CARD_H);
			float hover = anim("mod" + m.getId(), over ? 1 : 0, 14);
			float pick = anim("sel" + m.getId(), m == selected ? 1 : 0, 12);
			float on = anim("on" + m.getId(), m.isEnabled() ? 1 : 0, 12);
			if (pick > 0.01F) {
				Render2D.roundedGradient(cx - 1, y - 1, w + 2, CARD_H + 2, 8, c(Colors.fade(c1, pick * 0.8F)), c(Colors.fade(c2, pick * 0.8F)), true);
			}
			box(cx, y, w, CARD_H, 7, Colors.mix(CARD, HOVER, Math.max(hover, pick * 0.6F)));
			if (on > 0.01F) {
				Render2D.roundedGradient(cx, y, w, CARD_H, 7, c(Colors.fade(c1, on * 0.16F)), c(c2 & 0xFFFFFF), true);
				Render2D.roundedGradient(cx + 4, y + CARD_H / 2F - 9 * on, 2, 18 * on, 1, c(c1), c(c2), false);
			}
			text(trim(m.getName(), w - 50), cx + 11, y + 6, Colors.mix(DIM, TEXT, Math.max(on, hover)));
			text(trim(m.getDescription(), w - 50), cx + 11, y + 18, FAINT);
			toggle(cx + w - 32, y + 10, on);
			clipped(x, y, w - 38, CARD_H, y0, h, new Zone() {
				void click(float px, float py, int button) {
					select(m);
					if (button == 1) m.toggle();
				}
			});
			clipped(x + w - 38, y, 38, CARD_H, y0, h, new Zone() {
				void click(float px, float py, int button) {
					m.toggle();
				}
			});
		}
		alpha = open;
		endScissor();
		scrollbar(x + w + 3, y0, h, moduleScroll, moduleMax);
	}

	private void renderSettings() {
		final Module m = selected;
		float in = ease(since(settingsAt) / 0.25F);
		float x = left + SIDE_W + PAD * 2 + LIST_W + 2, w = left + panelW - 12 - x;
		if (m == null || w < 60) return;
		alpha = open * in;
		text(trim(m.getName(), w - 36), x, top + 15, 0xFFFFFFFF);
		toggle(x + w - 24, top + 13, anim("head" + m.getId(), m.isEnabled() ? 1 : 0, 12));
		zone(x + w - 30, top + 9, 34, 18, new Zone() {
			void click(float px, float py, int button) {
				m.toggle();
			}
		});
		gradientLine(x, top + 29, w * in, 1);

		float y0 = top + HEADER, h = panelH - HEADER - 8;
		settingScroll += (settingTarget - settingScroll) * smooth(16);
		scissor(x - 2, y0, w + 6, h);
		float y = y0 + 4 - settingScroll + (1 - in) * 10;
		for (String line : Fonts.wrap(m.getDescription(), w)) {
			text(line, x, y, DIM);
			y += 11;
		}
		y += 5;

		String key = binding ? Lang.t("naciśnij klawisz…") : m.getKey() == Keyboard.KEY_NONE ? Lang.t("brak") : Keyboard.getKeyName(m.getKey());
		text(Lang.t("Klawisz"), x, y + 5, TEXT);
		float kw = width(key) + 14;
		float bind = anim("bind", binding ? 1 : 0, 14);
		Render2D.roundedGradient(x + w - kw, y, kw, 18, 5, c(Colors.mix(CARD, c1, bind)), c(Colors.mix(CARD, c2, bind)), true);
		text(key, x + w - kw + 7, y + 5, TEXT);
		clipped(x, y, w, 18, y0, h, new Zone() {
			void click(float px, float py, int button) {
				binding = true;
			}
		});
		y += 25;

		for (Setting s : m.getSettings()) {
			if (s instanceof BooleanSetting) y = renderBoolean(m, (BooleanSetting) s, x, y, w, y0, h);
			else if (s instanceof NumberSetting) y = renderNumber(m, (NumberSetting) s, x, y, w, y0, h);
			else if (s instanceof ModeSetting) y = renderMode(m, (ModeSetting) s, x, y, w, y0, h);
			else if (s instanceof PixelSetting && m instanceof CrosshairModule) y = renderDrawing((CrosshairModule) m, s, x, y, w, y0, h);
			else if (s instanceof ColorSetting) y = renderColor(m, (ColorSetting) s, x, y, w, y0, h);
		}
		alpha = open;
		endScissor();
		settingMax = Math.max(0, y + settingScroll - (1 - in) * 10 - y0 - h);
		settingTarget = Math.max(0, Math.min(settingMax, settingTarget));
		scrollbar(x + w + 4, y0, h, settingScroll, settingMax);
	}

	private float renderBoolean(Module m, final BooleanSetting b, float x, float y, float w, float y0, float h) {
		text(trim(b.getName(), w - 32), x, y + 5, TEXT);
		toggle(x + w - 24, y + 3, anim(m.getId() + "." + b.getId(), b.get() ? 1 : 0, 12));
		clipped(x, y, w, 18, y0, h, new Zone() {
			void click(float px, float py, int button) {
				b.set(!b.get());
			}
		});
		return y + 23;
	}

	private float renderNumber(Module m, final NumberSetting n, final float x, float y, final float w, float y0, float h) {
		String value = n.get() == Math.rint(n.get()) ? String.valueOf((long) n.get()) : String.format(Locale.ROOT, "%.2f", n.get());
		text(trim(n.getName(), w - width(value) - 8), x, y + 2, TEXT);
		text(value, x + w - width(value), y + 2, c1);
		float f = anim(m.getId() + "." + n.getId(), (float) ((n.get() - n.getMin()) / (n.getMax() - n.getMin())), 20);
		float bar = y + 16;
		box(x, bar, w, 4, 2, TRACK);
		// Gradient rozciąga się na cały suwak, a wypełnienie odsłania jego część.
		if (f > 0.01F) Render2D.roundedGradient(x, bar, w * f, 4, 2, c(c1), c(Colors.mix(c1, c2, f)), true);
		float grab = anim(m.getId() + "." + n.getId() + ".h", inside(y0, h) && over(x - 4, y, w + 8, 24) ? 1 : 0, 14);
		Render2D.circle(x + w * f, bar + 2, 4 + grab, c(0xFFFFFFFF));
		clipped(x - 4, y, w + 8, 24, y0, h, new Zone() {
			void click(float px, float py, int button) {
				drag(px, py);
			}

			void drag(float px, float py) {
				n.set(n.getMin() + clamp((px - x) / w) * (n.getMax() - n.getMin()));
			}
		});
		return y + 28;
	}

	/** Wszystkie opcje widoczne naraz jako przyciski, z zawijaniem wierszy. */
	private float renderMode(Module m, final ModeSetting mode, float x, float y, float w, float y0, float h) {
		text(mode.getName(), x, y + 2, TEXT);
		y += 14;
		float cx = x;
		List<String> modes = mode.getModes();
		for (int i = 0; i < modes.size(); i++) {
			final int index = i;
			String label = trim(Lang.t(modes.get(i)), w - 14);
			float bw = width(label) + 14;
			if (cx > x && cx + bw > x + w) {
				cx = x;
				y += 21;
			}
			String id = m.getId() + "." + mode.getId() + i;
			float on = anim(id, mode.getIndex() == i ? 1 : 0, 14);
			float hover = anim(id + "h", inside(y0, h) && over(cx, y, bw, 18) ? 1 : 0, 14);
			int base = Colors.mix(CARD, TRACK, hover);
			Render2D.roundedGradient(cx, y, bw, 18, 5, c(Colors.mix(base, c1, on)), c(Colors.mix(base, c2, on)), true);
			text(label, cx + 7, y + 5, Colors.mix(DIM, 0xFFFFFFFF, Math.max(on, hover)));
			clipped(cx, y, bw, 18, y0, h, new Zone() {
				void click(float px, float py, int button) {
					mode.setIndex(index);
				}
			});
			cx += bw + 4;
		}
		return y + 26;
	}

	private float renderColor(Module m, final ColorSetting color, final float x, float y, final float w, float y0, float h) {
		text(trim(color.getName(), w - 84), x, y + 5, TEXT);
		String hex = String.format("#%06X", color.get() & 0xFFFFFF);
		text(hex, x + w - 34 - width(hex), y + 5, DIM);
		box(x + w - 28, y + 1, 28, 16, 5, 0xFF5A524B);
		box(x + w - 27, y + 2, 26, 14, 4, color.get());
		clipped(x, y, w, 18, y0, h, new Zone() {
			void click(float px, float py, int button) {
				openColor = openColor == color ? null : color;
				readHsv(color);
			}
		});
		y += 23;
		float shown = anim(m.getId() + "." + color.getId() + ".open", openColor == color ? 1 : 0, 14);
		if (shown < 0.02F) return y;
		float before = alpha;
		alpha *= shown;
		if (openColor == color) {
			if ((color.get() & 0xFFFFFF) != lastRgb) readHsv(color);
			final float sy = y, sh = 64;
			int hue = Color.HSBtoRGB(hsv[0], 1, 1) | 0xFF000000;
			// Pole: w prawo rośnie nasycenie, w górę jasność.
			Render2D.gradient(x, sy, w, sh, c(0xFFFFFFFF), c(hue), true);
			Render2D.gradient(x, sy, w, sh, 0, c(0xFF000000), false);
			knob(x + hsv[1] * w, sy + (1 - hsv[2]) * sh, color.get() | 0xFF000000);
			clipped(x, sy, w, sh, y0, h, new Zone() {
				void click(float px, float py, int button) {
					drag(px, py);
				}

				void drag(float px, float py) {
					hsv[1] = clamp((px - x) / w);
					hsv[2] = 1 - clamp((py - sy) / sh);
					writeHsv(color);
				}
			});
			float hy = sy + sh + 7;
			for (int i = 0; i < 6; i++) {
				Render2D.gradient(x + w * i / 6, hy, w / 6, 7, c(Color.HSBtoRGB(i / 6F, 1, 1)), c(Color.HSBtoRGB((i + 1) / 6F, 1, 1)), true);
			}
			knob(x + hsv[0] * w, hy + 3.5F, hue);
			clipped(x - 3, hy - 3, w + 6, 13, y0, h, new Zone() {
				void click(float px, float py, int button) {
					drag(px, py);
				}

				void drag(float px, float py) {
					hsv[0] = Math.min(0.999F, clamp((px - x) / w));
					writeHsv(color);
				}
			});
			float ay = hy + 14;
			int solid = color.get() | 0xFF000000;
			Render2D.rect(x, ay, w, 7, c(TRACK));
			Render2D.gradient(x, ay, w, 7, solid & 0xFFFFFF, c(solid), true);
			knob(x + color.getChannel(3) / 255F * w, ay + 3.5F, 0xFFFFFFFF);
			clipped(x - 3, ay - 3, w + 6, 13, y0, h, new Zone() {
				void click(float px, float py, int button) {
					drag(px, py);
				}

				void drag(float px, float py) {
					color.setChannel(3, Math.round(clamp((px - x) / w) * 255));
				}
			});
		}
		alpha = before;
		return y + 102 * shown;
	}

	/** Podgląd rysunku z przyciskiem otwierającym edytor. */
	private float renderDrawing(final CrosshairModule m, Setting s, float x, float y, float w, float y0, float h) {
		float hover = anim("drawing", inside(y0, h) && over(x, y, w, 46) ? 1 : 0, 14);
		box(x, y, w, 46, 6, Colors.mix(CARD, HOVER, hover));
		box(x + 4, y + 4, 38, 38, 4, 0xFF6F8F5F);
		m.drawCustom(x + 23, y + 23, 2, alpha);
		text(trim(s.getName(), w - 54), x + 50, y + 9, TEXT);
		float bw = Math.min(w - 54, width(Lang.t("Otwórz edytor")) + 14);
		Render2D.roundedGradient(x + 50, y + 22, bw, 18, 5, c(c1), c(c2), true);
		text(trim(Lang.t("Otwórz edytor"), bw - 8), x + 57, y + 27, 0xFFFFFFFF);
		clipped(x, y, w, 46, y0, h, new Zone() {
			void click(float px, float py, int button) {
				client.setScreen(new CrosshairEditorScreen(m));
			}
		});
		return y + 53;
	}

	private void readHsv(ColorSetting color) {
		int rgb = color.get();
		Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, hsv);
		lastRgb = rgb & 0xFFFFFF;
	}

	private void writeHsv(ColorSetting color) {
		lastRgb = Color.HSBtoRGB(hsv[0], hsv[1], hsv[2]) & 0xFFFFFF;
		color.set(color.get() & 0xFF000000 | lastRgb);
	}

	// --- Pomocnicze rysowanie

	private int c(int argb) {
		return Colors.fade(argb, alpha);
	}

	private void box(float x, float y, float w, float h, float r, int color) {
		if (color >>> 24 != 0) Render2D.roundedRect(x, y, w, h, r, c(color));
	}

	private void knob(float x, float y, int color) {
		Render2D.circle(x, y, 5, c(0xFF000000));
		Render2D.circle(x, y, 4.4F, c(0xFFFFFFFF));
		Render2D.circle(x, y, 3, c(color));
	}

	/** Przełącznik 24x12; {@code on} to stan animacji 0..1. */
	private void toggle(float x, float y, float on) {
		Render2D.roundedGradient(x, y, 24, 12, 6, c(Colors.mix(TRACK, c1, on)), c(Colors.mix(TRACK, c2, on)), true);
		Render2D.circle(x + 6 + 12 * on, y + 6, 4, c(Colors.mix(DIM, 0xFFFFFFFF, on)));
	}

	/** Linia z gradientem płynącym w czasie. */
	private void gradientLine(float x, float y, float w, float h) {
		if (w <= 0) return;
		int parts = 12;
		for (int i = 0; i < parts; i++) {
			Render2D.gradient(x + w * i / parts, y, w / parts, h, c(flow(i / (float) parts)), c(flow((i + 1) / (float) parts)), true);
		}
	}

	private int flow(float at) {
		return Colors.cycle(c1, c2, at * 0.8 - since(openedAt) * 0.25);
	}

	private void gradientText(String s, float x, float y) {
		for (int i = 0; i < s.length(); i++) {
			String letter = s.substring(i, i + 1);
			text(letter, x, y, flow(i / (float) s.length()));
			x += width(letter);
		}
	}

	private void text(String s, float x, float y, int color) {
		int faded = c(color);
		// TextRenderer traktuje alfę < 4 jako pełną.
		if (faded >>> 24 < 4) return;
		GlStateManager.enableBlend();
		GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		Fonts.draw(s, x, y, faded, false);
	}

	private void centered(String s, float x, float y, int color) {
		text(s, Math.round(x - width(s) / 2F), y, color);
	}

	private int width(String s) {
		return Fonts.width(s);
	}

	private String trim(String s, float w) {
		if (width(s) <= w) return s;
		return Fonts.trim(s, Math.max(0, w - width("..."))) + "...";
	}

	private String trimStart(String s, float w) {
		while (s.length() > 1 && width(s) > w) s = s.substring(1);
		return s;
	}

	private void scrollbar(float x, float y, float h, float scroll, float max) {
		if (max <= 0) return;
		float size = Math.max(20, h * h / (h + max));
		Render2D.roundedGradient(x, y + (h - size) * Math.min(1, scroll / max), 2, size, 1, c(c1), c(c2), false);
	}

	private void scissor(float x, float y, float w, float h) {
		// Uwzględnia powiększanie okna przy otwieraniu.
		float cx = left + panelW / 2, cy = top + panelH / 2, grow = 0.92F + 0.08F * open;
		x = (cx + (x - cx) * grow) * scale;
		y = (cy + (y - cy) * grow) * scale;
		w *= grow * scale;
		h *= grow * scale;
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(Math.max(0, (int) x), Math.max(0, (int) (client.height - y - h)), Math.max(0, (int) Math.ceil(w)), Math.max(0, (int) Math.ceil(h)));
	}

	private static void endScissor() {
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}

	// --- Animacje

	private static float since(long start) {
		return (System.nanoTime() - start) / 1e9F;
	}

	private static float clamp(float v) {
		return Math.max(0, Math.min(1, v));
	}

	/** Szybki start, łagodne wyhamowanie. */
	private static float ease(float t) {
		float r = 1 - clamp(t);
		return 1 - r * r * r;
	}

	private float smooth(float speed) {
		return 1 - (float) Math.exp(-dt * speed);
	}

	/** Płynnie zbliża wartość do celu; pierwszy odczyt od razu daje cel. */
	private float anim(String id, float target, float speed) {
		Float current = anims.get(id);
		float v = current == null ? target : current + (target - current) * smooth(speed);
		if (Math.abs(target - v) < 0.002F) v = target;
		anims.put(id, v);
		return v;
	}

	// --- Wejście

	private boolean over(float x, float y, float w, float h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	/** Czy mysz jest w widocznej części przewijanej listy. */
	private boolean inside(float y0, float h) {
		return my >= y0 && my < y0 + h;
	}

	private void zone(float x, float y, float w, float h, Zone zone) {
		zone.x = x;
		zone.y = y;
		zone.w = w;
		zone.h = h;
		zones.add(zone);
	}

	private void clipped(float x, float y, float w, float h, float clipY, float clipH, Zone zone) {
		float from = Math.max(y, clipY), to = Math.min(y + h, clipY + clipH);
		if (to > from) zone(x, from, w, to - from, zone);
	}

	private void select(Module m) {
		if (m == selected) return;
		selected = m;
		settingScroll = settingTarget = 0;
		settingsAt = System.nanoTime();
		binding = false;
		openColor = null;
	}

	private void resetList() {
		moduleScroll = moduleTarget = 0;
		listAt = System.nanoTime();
	}

	private float eventX() {
		return Mouse.getEventX() / scale;
	}

	private float eventY() {
		return (client.height - 1 - Mouse.getEventY()) / scale;
	}

	@Override
	protected void mouseClicked(int ignoredX, int ignoredY, int button) {
		if (button > 1) return;
		float x = eventX(), y = eventY();
		binding = false;
		for (Zone z : zones) {
			if (x >= z.x && y >= z.y && x < z.x + z.w && y < z.y + z.h) {
				dragging = z;
				z.click(x, y, button);
				return;
			}
		}
	}

	@Override
	protected void mouseDragged(int ignoredX, int ignoredY, int button, long time) {
		if (dragging != null) dragging.drag(eventX(), eventY());
	}

	@Override
	protected void mouseReleased(int ignoredX, int ignoredY, int button) {
		dragging = null;
	}

	@Override
	public void handleMouse() {
		super.handleMouse();
		int wheel = Mouse.getEventDWheel();
		if (wheel == 0) return;
		float delta = wheel > 0 ? -CARD_STEP : CARD_STEP;
		if (eventX() >= left + SIDE_W + PAD * 1.5F + LIST_W) settingTarget = Math.max(0, Math.min(settingMax, settingTarget + delta));
		else moduleTarget = Math.max(0, Math.min(moduleMax, moduleTarget + delta));
	}

	@Override
	protected void keyPressed(char character, int key) {
		if (binding && selected != null) {
			// Esc anuluje, Delete/Backspace usuwa przypisanie; prawy Shift jest zajęty przez menu.
			if (key == Keyboard.KEY_DELETE || key == Keyboard.KEY_BACK) selected.setKey(Keyboard.KEY_NONE);
			else if (key != Keyboard.KEY_ESCAPE && key != Keyboard.KEY_RSHIFT) selected.setKey(key);
			binding = false;
			return;
		}
		if (key == Keyboard.KEY_RSHIFT || key == Keyboard.KEY_ESCAPE && search.isEmpty()) {
			client.setScreen(null);
		} else if (key == Keyboard.KEY_ESCAPE) {
			search = "";
			resetList();
		} else if (key == Keyboard.KEY_BACK) {
			if (!search.isEmpty()) {
				search = search.substring(0, search.length() - 1);
				resetList();
			}
		} else if (character >= ' ' && character != 127 && search.length() < 40) {
			search += character;
			resetList();
		}
	}

	@Override
	public void removed() {
		Keyboard.enableRepeatEvents(false);
		Bulion.saveConfig();
	}

	@Override
	public boolean shouldPauseGame() {
		return false;
	}
}
