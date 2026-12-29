package pl.bulion.modules.hud;

import pl.bulion.Bulion;
import pl.bulion.Lang;
import pl.bulion.module.Module;
import pl.bulion.module.setting.ModeSetting;
import pl.bulion.render.Render2D;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ModuleListModule extends BaseHud {
	private static final java.text.Collator COLLATOR = java.text.Collator.getInstance(new java.util.Locale("pl", "PL"));

	private final ModeSetting align = add(new ModeSetting("align", "Wyrównanie", "Do prawej", "Do lewej"));
	private final ModeSetting sort = add(new ModeSetting("sort", "Sortowanie", "Długość", "Alfabet"));

	public ModuleListModule() {
		super("modulelist", "Lista modułów", "Nazwy włączonych modułów.", 0.99F, 0.01F);
	}

	private List<String> names() {
		List<String> out = new ArrayList<String>();
		if (preview()) {
			out.addAll(Arrays.asList(Lang.t("Licznik FPS"), Lang.t("HUD celu"), Lang.t("Zbroja")));
		} else {
			for (Module m : Bulion.modules().all()) {
				if (m.isEnabled() && m != this) out.add(m.getName());
			}
		}
		if (sort.getIndex() == 0) {
			Collections.sort(out, new Comparator<String>() {
				public int compare(String a, String b) {
					int d = width(b) - width(a);
					return d != 0 ? d : a.compareTo(b);
				}
			});
		} else {
			Collections.sort(out, COLLATOR);
		}
		return out;
	}

	@Override
	public int getWidth() {
		int w = 0;
		for (String s : names()) w = Math.max(w, width(s) + 9);
		return w;
	}

	@Override
	public int getHeight() {
		return names().size() * 11;
	}

	@Override
	protected void render(int x, int y, boolean editing) {
		List<String> list = names();
		int total = getWidth();
		boolean right = align.getIndex() == 0;
		int row = y;
		for (String s : list) {
			int w = width(s) + 9;
			int left = right ? x + total - w : x;
			panel(left, row, w, 11, 1);
			Render2D.rect(right ? left + w - 2 : left, row, 2, 11, accent.get());
			text(s, left + (right ? 3 : 6), row + 2, textColor.get());
			row += 11;
		}
	}
}
