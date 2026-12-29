package pl.bulion.mixin.core;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bulion.event.ClientHooks;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Inject(method = "jump()V", at = @At("TAIL"))
	private void bulion$jump(CallbackInfo ci) {
		ClientHooks.jump((LivingEntity) (Object) this);
	}
}
