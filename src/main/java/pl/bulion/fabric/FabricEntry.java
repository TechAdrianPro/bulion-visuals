package pl.bulion.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import pl.bulion.Bulion;

public final class FabricEntry implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Bulion.start(FabricLoader.getInstance().getConfigDir());
	}
}
