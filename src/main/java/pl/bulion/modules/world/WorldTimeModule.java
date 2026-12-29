package pl.bulion.modules.world;

import pl.bulion.Bulion;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.NumberSetting;

/**
 * Pora dnia tylko na ekranie: podmieniamy odczyt czasu wyłącznie w trakcie rysowania świata,
 * sam czas świata i logika gry pozostają bez zmian.
 */
public class WorldTimeModule extends Module {
	private static boolean rendering;

	private final NumberSetting hour = add(new NumberSetting("hour", "Godzina", 18, 0, 23.5, 0.5));

	public WorldTimeModule() {
		super("worldtime", "Pora dnia", "Zmienia porę dnia tylko na Twoim ekranie.", Category.WORLD);
	}

	public static void setRendering(boolean value) {
		rendering = value;
	}

	public static long visualTime(boolean clientWorld, long real) {
		if (!clientWorld || !rendering) return real;
		Module m = Bulion.modules().get("worldtime");
		if (m == null || !m.isEnabled()) return real;
		// Tick 0 to godzina 6:00.
		return Math.round((((WorldTimeModule) m).hour.get() + 18) % 24 * 1000);
	}
}
