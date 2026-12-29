package pl.bulion.modules;

import pl.bulion.module.ModuleManager;
import pl.bulion.modules.world.BlockOverlayModule;
import pl.bulion.modules.world.ChinaHatModule;
import pl.bulion.modules.world.CustomFogModule;
import pl.bulion.modules.world.HeadHealthModule;
import pl.bulion.modules.world.HitboxesModule;
import pl.bulion.modules.world.JumpRingsModule;
import pl.bulion.modules.world.TargetMarkerModule;
import pl.bulion.modules.world.TrailModule;
import pl.bulion.modules.world.WorldTimeModule;

/** Rejestracja grupy Świat. */
public final class WorldModules {
	private WorldModules() {
	}

	public static void register(ModuleManager manager) {
		manager.register(new TrailModule());
		manager.register(new JumpRingsModule());
		manager.register(new ChinaHatModule());
		manager.register(new TargetMarkerModule());
		manager.register(new HeadHealthModule());
		manager.register(new HitboxesModule());
		manager.register(new BlockOverlayModule());
		manager.register(new WorldTimeModule());
		manager.register(new CustomFogModule());
	}
}
