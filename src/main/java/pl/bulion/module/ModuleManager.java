package pl.bulion.module;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import pl.bulion.Bulion;
import pl.bulion.event.GoneReason;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Rejestr modułów i rozsyłanie zdarzeń. Błąd w module wyłącza tylko ten moduł. */
public final class ModuleManager {
	private interface Call {
		void run(Module m);
	}

	private final List<Module> modules = new ArrayList<Module>();

	public void register(Module module) {
		if (get(module.getId()) != null) throw new IllegalArgumentException("powtórzone id modułu: " + module.getId());
		modules.add(module);
	}

	public List<Module> all() {
		return Collections.unmodifiableList(modules);
	}

	public Module get(String id) {
		for (Module m : modules) {
			if (m.getId().equals(id)) return m;
		}
		return null;
	}

	public List<Module> byCategory(Category category) {
		List<Module> out = new ArrayList<Module>();
		for (Module m : modules) {
			if (m.getCategory() == category) out.add(m);
		}
		return out;
	}

	private void each(Call call) {
		for (Module m : modules) {
			if (!m.isEnabled()) continue;
			try {
				call.run(m);
			} catch (RuntimeException e) {
				Bulion.LOG.error("Moduł {} zgłosił błąd i został wyłączony", m.getId(), e);
				m.setEnabled(false);
			}
		}
	}

	public void tick() {
		each(new Call() {
			public void run(Module m) {
				m.onTick();
			}
		});
	}

	public void renderHud(final float partialTicks) {
		each(new Call() {
			public void run(Module m) {
				m.onRenderHud(partialTicks);
			}
		});
	}

	public void renderWorld(final float partialTicks) {
		each(new Call() {
			public void run(Module m) {
				m.onRenderWorld(partialTicks);
			}
		});
	}

	public void attack(final Entity target) {
		each(new Call() {
			public void run(Module m) {
				m.onAttack(target);
			}
		});
	}

	public void targetGone(final LivingEntity target, final GoneReason reason) {
		each(new Call() {
			public void run(Module m) {
				m.onTargetGone(target, reason);
			}
		});
	}

	public void jump() {
		each(new Call() {
			public void run(Module m) {
				m.onJump();
			}
		});
	}

	public void key(final int key) {
		each(new Call() {
			public void run(Module m) {
				m.onKey(key);
			}
		});
		boolean changed = false;
		for (Module m : modules) {
			if (m.getKey() == key) {
				m.toggle();
				changed = true;
			}
		}
		if (changed) Bulion.saveConfig();
	}
}
