package pl.bulion;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import pl.bulion.config.ConfigManager;
import pl.bulion.module.ModuleManager;
import pl.bulion.modules.HudModules;
import pl.bulion.modules.OtherModules;
import pl.bulion.modules.ParticleModules;
import pl.bulion.modules.WorldModules;

import java.nio.file.Path;

/** Część wspólna; uruchamia ją FabricEntry albo ForgeEntry. */
public final class Bulion {
	public static final String MOD_ID = "bulion";
	public static final Logger LOG = LogManager.getLogger("Bulion");
	private static final ModuleManager MODULES = new ModuleManager();
	private static ConfigManager config;

	public static ModuleManager modules() {
		return MODULES;
	}

	public static void saveConfig() {
		if (config != null) config.save(MODULES);
	}

	public static void start(Path configDir) {
		HudModules.register(MODULES);
		ParticleModules.register(MODULES);
		WorldModules.register(MODULES);
		OtherModules.register(MODULES);
		config = new ConfigManager(configDir.resolve("bulion.json"));
		config.load(MODULES);
		LOG.info("Bulion Visuals: {} modułów", MODULES.all().size());
	}
}
