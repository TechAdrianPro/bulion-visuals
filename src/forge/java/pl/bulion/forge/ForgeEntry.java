package pl.bulion.forge;

import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import pl.bulion.Bulion;
import pl.bulion.event.ClientHooks;
import pl.bulion.modules.hud.CrosshairModule;

/** Forge ma własny ekran HUD (GuiIngameForge), więc zamiast dwóch mixinów są tu zdarzenia. */
@Mod(modid = "bulion", name = "Bulion Visuals", version = "@VERSION@", clientSideOnly = true,
		acceptedMinecraftVersions = "[1.8.8,1.8.9]", acceptableRemoteVersions = "*")
public final class ForgeEntry {
	@Mod.EventHandler
	public void init(FMLInitializationEvent event) {
		Bulion.start(Loader.instance().getConfigDir().toPath());
		MinecraftForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void crosshair(RenderGameOverlayEvent.Pre event) {
		if (event.type == RenderGameOverlayEvent.ElementType.CROSSHAIRS && CrosshairModule.replaceVanilla()) event.setCanceled(true);
	}

	@SubscribeEvent
	public void hud(RenderGameOverlayEvent.Post event) {
		if (event.type == RenderGameOverlayEvent.ElementType.ALL) ClientHooks.renderHud(event.partialTicks);
	}
}
