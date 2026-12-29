package pl.bulion.mixin.world;

import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.modules.world.WorldTimeModule;

/** Zaznacza czas rysowania świata (mapa światła, niebo, mgła, chmury). */
@Mixin(GameRenderer.class)
public class WorldRenderPhaseMixin {
	@Inject(method = "renderWorld(FJ)V", at = @At("HEAD"))
	private void bulion$begin(float partialTicks, long limit, CallbackInfo ci) {
		WorldTimeModule.setRendering(true);
	}

	@Inject(method = "renderWorld(FJ)V", at = @At("RETURN"))
	private void bulion$end(float partialTicks, long limit, CallbackInfo ci) {
		WorldTimeModule.setRendering(false);
	}
}
