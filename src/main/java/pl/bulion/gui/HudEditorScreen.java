package pl.bulion.gui;

import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import pl.bulion.render.Fonts;
import pl.bulion.Bulion;
import pl.bulion.Lang;
import pl.bulion.module.Category;
import pl.bulion.module.HudModule;
import pl.bulion.module.Module;
import pl.bulion.modules.other.ThemeModule;
import pl.bulion.render.Colors;
import pl.bulion.render.Render2D;

import java.util.ArrayList;
import java.util.List;

/** Przesuwanie i skalowanie włączonych elementów HUD. Esc zapisuje i wraca do menu. */
public class HudEditorScreen extends Screen {
	private static final int HANDLE = 6, SNAP = 4;

	private HudModule active;
	private boolean resizing;
	/** Przesunięcie chwytu względem rogu elementu. */
	private int grabX, grabY;
	/** Lewy górny róg i skala z początku zmiany rozmiaru. */
	private int startX, startY;
	private boolean guideX, guideY;

	private static List<HudModule> elements() {
		List<HudModule> out = new ArrayList<HudModule>();
		for (Module m : Bulion.modules().byCategory(Category.HUD)) {
			if (m.isEnabled() && m instanceof HudModule) out.add((HudModule) m);
		}
		return out;
	}

	@Override
	public void render(int mouseX, int mouseY, float partialTicks) {
		int c1 = ThemeModule.first(), c2 = ThemeModule.second();
		fill(0, 0, width, height, 0x60000000);
		if (guideX) Render2D.rect(width / 2F - 0.25F, 0, 0.5F, height, Colors.fade(c1, 0.8F));
		if (guideY) Render2D.rect(0, height / 2F - 0.25F, width, 0.5F, Colors.fade(c1, 0.8F));
		List<HudModule> all = elements();
		HudModule marked = active != null ? active : at(mouseX, mouseY);
		for (HudModule hud : all) {
			int x = hud.getX(width), y = hud.getY(height), w = hud.getScaledWidth(), h = hud.getScaledHeight();
			if (hud == marked) {
				Render2D.roundedGradient(x - 3, y - 3, w + 6, h + 6, 4, c1, c2, true);
				Render2D.roundedRect(x - 2, y - 2, w + 4, h + 4, 3, 0xE0201B17);
			} else {
				Render2D.roundedRect(x - 2, y - 2, w + 4, h + 4, 3, 0x30FFFFFF);
			}
			hud.drawOnScreen(width, height, partialTicks, true);
		}
		if (marked != null) {
			int x = marked.getX(width), y = marked.getY(height), w = marked.getScaledWidth(), h = marked.getScaledHeight();
			Render2D.circle(x + w + 1, y + h + 1, 3.5F, 0xFFFFFFFF);
			Render2D.circle(x + w + 1, y + h + 1, 2.5F, c2);
			String label = marked.getName() + "  " + Math.round(marked.getScale() * 100) + "%";
			int lw = Fonts.width(label) + 8;
			int lx = Math.max(2, Math.min(width - lw - 2, x)), ly = y >= 20 ? y - 18 : Math.min(height - 14, y + h + 7);
			Render2D.roundedRect(lx, ly, lw, 13, 3, 0xF0161311);
			Fonts.draw(label, lx + 4, ly + 3, 0xFFF5EFE7, false);
		}
		if (all.isEmpty()) {
			Fonts.centered(Lang.t("Najpierw włącz moduły w kategorii HUD."), width / 2F, height / 2 - 20, 0xFFFFFFFF, true);
		} else if (active == null) {
			Fonts.centered(Lang.t("Przeciągnij, aby przesunąć. Kółko lub narożnik zmienia rozmiar."), width / 2F, height / 2 - 6, 0xFFFFFFFF, true);
			Fonts.centered(Lang.t("PPM przywraca rozmiar, Shift wyłącza przyciąganie, Esc zapisuje i wraca."), width / 2F, height / 2 + 6, 0xFFB8AFA5, true);
		}
	}

	private boolean onHandle(HudModule hud, int mx, int my) {
		int right = hud.getX(width) + hud.getScaledWidth(), bottom = hud.getY(height) + hud.getScaledHeight();
		return Math.abs(mx - right - 1) <= HANDLE && Math.abs(my - bottom - 1) <= HANDLE;
	}

	/** Element pod myszą; ostatni narysowany jest na wierzchu. */
	private HudModule at(int mx, int my) {
		HudModule out = null;
		for (HudModule hud : elements()) {
			int x = hud.getX(width), y = hud.getY(height);
			if (mx >= x - 2 && my >= y - 2 && mx < x + hud.getScaledWidth() + 2 && my < y + hud.getScaledHeight() + 2) out = hud;
			else if (out == null && onHandle(hud, mx, my)) out = hud;
		}
		return out;
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		HudModule hud = at(mouseX, mouseY);
		if (hud == null || active != null) return;
		if (button == 1) hud.setScale(1);
		if (button != 0) return;
		active = hud;
		startX = hud.getX(width);
		startY = hud.getY(height);
		// Małe elementy: chwyt rogu nie może zająć całej powierzchni.
		resizing = onHandle(hud, mouseX, mouseY)
				&& (mouseX >= startX + hud.getScaledWidth() * 0.7F || mouseY >= startY + hud.getScaledHeight() * 0.7F);
		grabX = mouseX - startX - (resizing ? hud.getScaledWidth() : 0);
		grabY = mouseY - startY - (resizing ? hud.getScaledHeight() : 0);
	}

	@Override
	protected void mouseDragged(int mouseX, int mouseY, int button, long time) {
		if (active == null) return;
		guideX = guideY = false;
		if (resizing) {
			float sx = (mouseX - grabX - startX) / (float) Math.max(1, active.getWidth());
			float sy = (mouseY - grabY - startY) / (float) Math.max(1, active.getHeight());
			active.setScale(Math.max(sx, sy));
			// Lewy górny róg zostaje w miejscu.
			place(startX, startY);
			return;
		}
		int x = mouseX - grabX, y = mouseY - grabY;
		if (!hasShiftDown()) {
			int cx = Math.round((width - active.getScaledWidth()) / 2F), cy = Math.round((height - active.getScaledHeight()) / 2F);
			guideX = Math.abs(x - cx) <= SNAP;
			guideY = Math.abs(y - cy) <= SNAP;
			if (guideX) x = cx;
			if (guideY) y = cy;
		}
		place(x, y);
	}

	private void place(int x, int y) {
		active.setPosition(x / (float) Math.max(1, width - active.getScaledWidth()), y / (float) Math.max(1, height - active.getScaledHeight()));
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int button) {
		active = null;
		resizing = guideX = guideY = false;
	}

	@Override
	public void handleMouse() {
		super.handleMouse();
		int wheel = Mouse.getEventDWheel();
		if (wheel == 0 || active != null) return;
		HudModule hud = at(Mouse.getEventX() * width / client.width, height - Mouse.getEventY() * height / client.height - 1);
		if (hud != null) hud.setScale(Math.round(hud.getScale() * 20 + (wheel > 0 ? 1 : -1)) / 20F);
	}

	@Override
	protected void keyPressed(char character, int key) {
		if (key == Keyboard.KEY_ESCAPE) client.setScreen(new MenuScreen());
	}

	@Override
	public void removed() {
		Bulion.saveConfig();
	}

	@Override
	public boolean shouldPauseGame() {
		return false;
	}
}
