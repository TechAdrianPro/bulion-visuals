package pl.bulion.event;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import pl.bulion.Bulion;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pamięta zaatakowane cele i zgłasza ich śmierć lub zniknięcie (tylko raz). */
final class TargetTracker {
	private static final int TIMEOUT_TICKS = 200;

	private static final class Tracked {
		LivingEntity entity;
		int age;
	}

	private final Map<Integer, Tracked> targets = new LinkedHashMap<Integer, Tracked>();
	private World world;

	void attacked(LivingEntity entity) {
		if (entity.getHealth() <= 0) return;
		checkWorld();
		Tracked t = new Tracked();
		t.entity = entity;
		targets.put(entity.getEntityId(), t);
	}

	private void checkWorld() {
		World current = MinecraftClient.getInstance().world;
		if (current != world) {
			world = current;
			targets.clear();
		}
	}

	void tick() {
		checkWorld();
		if (world == null || targets.isEmpty()) return;
		List<LivingEntity> gone = new ArrayList<LivingEntity>();
		List<GoneReason> reasons = new ArrayList<GoneReason>();
		for (Iterator<Tracked> it = targets.values().iterator(); it.hasNext(); ) {
			Tracked t = it.next();
			LivingEntity e = t.entity;
			GoneReason reason = null;
			if (e.getHealth() <= 0) reason = GoneReason.DEATH;
			else if (e.removed || world.getEntityById(e.getEntityId()) != e) reason = GoneReason.DESPAWN;
			if (reason != null) {
				gone.add(e);
				reasons.add(reason);
				it.remove();
			} else if (++t.age > TIMEOUT_TICKS) {
				it.remove();
			}
		}
		for (int i = 0; i < gone.size(); i++) Bulion.modules().targetGone(gone.get(i), reasons.get(i));
	}
}
