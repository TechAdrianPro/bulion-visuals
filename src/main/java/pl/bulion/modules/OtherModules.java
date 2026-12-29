package pl.bulion.modules;

import pl.bulion.module.ModuleManager;
import pl.bulion.modules.other.FakePlayerModule;
import pl.bulion.modules.other.FontModule;
import pl.bulion.modules.other.ThemeModule;

/** Rejestracja kategorii Inne (część rdzenia). */
public final class OtherModules {
	private OtherModules() {
	}

	public static void register(ModuleManager manager) {
		manager.register(new FullBrightModule());
		manager.register(new FakePlayerModule());
		manager.register(new ThemeModule());
		manager.register(new FontModule());
	}
}
