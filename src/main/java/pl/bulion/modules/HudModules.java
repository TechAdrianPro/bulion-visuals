package pl.bulion.modules;

import pl.bulion.module.ModuleManager;
import pl.bulion.modules.hud.ArmorHudModule;
import pl.bulion.modules.hud.CoordsModule;
import pl.bulion.modules.hud.CpsModule;
import pl.bulion.modules.hud.CrosshairModule;
import pl.bulion.modules.hud.ScoreboardModule;
import pl.bulion.modules.hud.KeystrokesModule;
import pl.bulion.modules.hud.ModuleListModule;
import pl.bulion.modules.hud.PotionHudModule;
import pl.bulion.modules.hud.TargetHudModule;

/** Rejestracja grupy HUD. Ten plik należy do agenta HUD. */
public final class HudModules {
	private HudModules() {
	}

	public static void register(ModuleManager manager) {
		manager.register(new FpsModule());
		manager.register(new TargetHudModule());
		manager.register(new ArmorHudModule());
		manager.register(new PotionHudModule());
		manager.register(new ModuleListModule());
		manager.register(new KeystrokesModule());
		manager.register(new CpsModule());
		manager.register(new CoordsModule());
		manager.register(new ScoreboardModule());
		manager.register(new CrosshairModule());
	}
}
