package pl.bulion.mixin.hud;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.Window;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.modules.hud.ScoreboardModule;

@Mixin(InGameHud.class)
public class ScoreboardMixin {
	/** Oryginalnej tabeli nie rysujemy nigdy: pokazuje ją (albo ukrywa) ScoreboardModule. */
	@Inject(method = "renderScoreboardObjective(Lnet/minecraft/scoreboard/ScoreboardObjective;Lnet/minecraft/client/util/Window;)V",
			at = @At("HEAD"), cancellable = true)
	private void bulion$scoreboard(ScoreboardObjective objective, Window window, CallbackInfo ci) {
		ScoreboardModule.capture(objective);
		ci.cancel();
	}
}
