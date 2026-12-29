package pl.bulion.modules.other;

import pl.bulion.Bulion;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.ColorSetting;

/** Własne kolory menu; po wyłączeniu wracają domyślne. */
public final class ThemeModule extends Module {
	private static final int FIRST = 0xFFF0A93E, SECOND = 0xFFE8506A;

	private final ColorSetting first = add(new ColorSetting("first", "Pierwszy kolor", FIRST));
	private final ColorSetting second = add(new ColorSetting("second", "Drugi kolor", SECOND));

	public ThemeModule() {
		super("theme", "Kolory menu", "Własny gradient menu. Po wyłączeniu wracają domyślne kolory.", Category.OTHER);
	}

	public static int first() {
		ThemeModule m = (ThemeModule) Bulion.modules().get("theme");
		return m != null && m.isEnabled() ? m.first.get() | 0xFF000000 : FIRST;
	}

	public static int second() {
		ThemeModule m = (ThemeModule) Bulion.modules().get("theme");
		return m != null && m.isEnabled() ? m.second.get() | 0xFF000000 : SECOND;
	}
}
