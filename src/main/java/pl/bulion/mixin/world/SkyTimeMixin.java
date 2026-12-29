package pl.bulion.mixin.world;

import net.minecraft.world.World;
import net.minecraft.world.level.LevelProperties;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import pl.bulion.modules.world.WorldTimeModule;

@Mixin(World.class)
public class SkyTimeMixin {
	@Shadow @Final public boolean isClient;

	@Redirect(method = "getSkyAngle(F)F", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/LevelProperties;getTimeOfDay()J"))
	private long bulion$time(LevelProperties properties) {
		return WorldTimeModule.visualTime(isClient, properties.getTimeOfDay());
	}
}
