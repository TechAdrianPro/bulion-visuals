package pl.bulion.mixin.hud;

import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import pl.bulion.modules.hud.CrosshairModule;

@Mixin(InGameHud.class)
public abstract class CrosshairMixin {
	@Shadow
	protected abstract boolean showCrosshair();

	/** Gdy moduł jest wyłączony, zachowanie gry się nie zmienia. */
	@Redirect(method = "render(F)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/hud/InGameHud;showCrosshair()Z"))
	private boolean bulion$crosshair(InGameHud hud) {
		return showCrosshair() && !CrosshairModule.replaceVanilla();
	}
}
