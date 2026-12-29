package pl.bulion.modules;

import pl.bulion.module.ModuleManager;
import pl.bulion.modules.particles.AmbientParticlesModule;
import pl.bulion.modules.particles.HitBubbleModule;
import pl.bulion.modules.particles.HitParticlesModule;
import pl.bulion.modules.particles.HitSoundModule;
import pl.bulion.modules.particles.KillEffectModule;

/** Rejestracja grupy Cząsteczki i efekty trafień. */
public final class ParticleModules {
	private ParticleModules() {
	}

	public static void register(ModuleManager manager) {
		manager.register(new HitParticlesModule());
		manager.register(new HitBubbleModule());
		manager.register(new AmbientParticlesModule());
		manager.register(new KillEffectModule());
		manager.register(new HitSoundModule());
	}
}
