package pl.bulion.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Kolor ARGB (0xAARRGGBB), w JSON jako "#AARRGGBB". */
public class ColorSetting extends Setting {
	private int argb;

	public ColorSetting(String id, String name, int argb) {
		super(id, name);
		this.argb = argb;
	}

	public int get() {
		return argb;
	}

	public void set(int argb) {
		this.argb = argb;
	}

	/** Kanał: 0 = R, 1 = G, 2 = B, 3 = A; wartość 0..255. */
	public int getChannel(int channel) {
		return argb >>> shift(channel) & 255;
	}

	public void setChannel(int channel, int value) {
		int v = Math.max(0, Math.min(255, value));
		argb = argb & ~(255 << shift(channel)) | v << shift(channel);
	}

	private static int shift(int channel) {
		return channel == 3 ? 24 : 16 - channel * 8;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(String.format("#%08X", argb));
	}

	@Override
	public void fromJson(JsonElement json) {
		String s = json.getAsString();
		if (s.matches("#[0-9a-fA-F]{8}")) argb = (int) Long.parseLong(s.substring(1), 16);
	}
}
