package pl.bulion.modules.world;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import pl.bulion.module.Category;
import pl.bulion.module.Module;
import pl.bulion.module.setting.BooleanSetting;
import pl.bulion.module.setting.ColorSetting;
import pl.bulion.module.setting.NumberSetting;
import pl.bulion.render.GlState;
import pl.bulion.render.Render3D;

public class HitboxesModule extends Module {
	private static final int MAX_BOXES = 200;

	private final ColorSetting color = add(new ColorSetting("color", "Kolor", 0xFFFFFFFF));
	private final NumberSetting width = add(new NumberSetting("width", "Grubość", 2, 1, 6, 0.5));
	private final NumberSetting range = add(new NumberSetting("range", "Zasięg (bloki)", 32, 8, 64, 4));
	private final BooleanSetting livingOnly = add(new BooleanSetting("livingOnly", "Tylko żywe istoty", true));

	public HitboxesModule() {
		super("hitboxes", "Hitboxy", "Ramki encji w ich faktycznym rozmiarze.", Category.COMBAT);
	}

	@Override
	public void onRenderWorld(float pt) {
		Entity view = mc().getCameraEntity();
		if (mc().world == null || view == null) return;
		EntityRenderDispatcher cam = WorldDraw.camera();
		double limit = Math.min(range.get(), WorldDraw.sightLimit(pt));
		double maxSq = limit * limit;
		int count = 0;
		GlState state = WorldDraw.begin();
		try {
			BufferBuilder b = WorldDraw.thickLines();
			for (Entity e : mc().world.loadedEntities) {
				if (e == null || e.removed || e.isInvisible()) continue;
				if (e == view && mc().options.perspective == 0) continue;
				if (livingOnly.get() && !(e instanceof LivingEntity)) continue;
				double dx = e.x - view.x, dy = e.y - view.y, dz = e.z - view.z;
				if (dx * dx + dy * dy + dz * dz > maxSq) continue;
				Box box = e.getBoundingBox();
				if (box == null) continue;
				double[] at = Render3D.position(e, pt);
				WorldDraw.boxThick(b, box.offset(at[0] - e.x - cam.cameraX, at[1] - e.y - cam.cameraY,
						at[2] - e.z - cam.cameraZ), color.get(), width.get());
				if (++count >= MAX_BOXES) break;
			}
			WorldDraw.draw();
		} finally {
			state.restore();
		}
	}
}
