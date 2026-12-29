package pl.bulion.mixin.core;

import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.event.ClientHooks;

@Mixin(InGameHud.class)
public class InGameHudMixin {
	@Inject(method = "render(F)V", at = @At("TAIL"))
	private void bulion$renderHud(float partialTicks, CallbackInfo ci) {
		ClientHooks.renderHud(partialTicks);
	}
}
