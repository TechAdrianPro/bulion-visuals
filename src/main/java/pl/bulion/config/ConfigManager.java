package pl.bulion.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import pl.bulion.Bulion;
import pl.bulion.Lang;
import pl.bulion.module.HudModule;
import pl.bulion.module.Module;
import pl.bulion.module.ModuleManager;
import pl.bulion.module.setting.Setting;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Zapis i odczyt config/bulion.json. Uszkodzony plik trafia do bulion.json.broken. */
public final class ConfigManager {
	private static final Charset UTF8 = Charset.forName("UTF-8");

	private final Path file;
	/** Wpisy modułów, których teraz nie ma, są zachowywane przy zapisie. */
	private JsonObject modulesJson = new JsonObject();

	public ConfigManager(Path file) {
		this.file = file;
	}

	public void load(ModuleManager manager) {
		if (!Files.exists(file)) return;
		try {
			Reader reader = Files.newBufferedReader(file, UTF8);
			try {
				JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
				if (root.has("language")) Lang.setEnglish("en".equals(root.get("language").getAsString()));
				modulesJson = root.getAsJsonObject("modules");
				if (modulesJson == null) modulesJson = new JsonObject();
			} finally {
				reader.close();
			}
		} catch (Exception e) {
			Bulion.LOG.error("Uszkodzona konfiguracja, używam ustawień domyślnych", e);
			modulesJson = new JsonObject();
			backup();
			return;
		}
		for (Module m : manager.all()) {
			JsonElement entry = modulesJson.get(m.getId());
			if (entry != null && entry.isJsonObject()) read(m, entry.getAsJsonObject());
		}
	}

	private void backup() {
		try {
			Files.move(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			Bulion.LOG.warn("Nie udało się zachować uszkodzonego pliku", e);
		}
	}

	private void read(Module m, JsonObject o) {
		if (m instanceof HudModule && o.has("x") && o.has("y")) {
			try {
				((HudModule) m).setPosition(o.get("x").getAsFloat(), o.get("y").getAsFloat());
			} catch (RuntimeException e) {
				warn(m, "pozycja");
			}
		}
		if (m instanceof HudModule && o.has("scale")) {
			try {
				((HudModule) m).setScale(o.get("scale").getAsFloat());
			} catch (RuntimeException e) {
				warn(m, "scale");
			}
		}
		if (o.has("key")) {
			try {
				m.setKey(o.get("key").getAsInt());
			} catch (RuntimeException e) {
				warn(m, "klawisz");
			}
		}
		if (o.has("settings") && o.get("settings").isJsonObject()) {
			JsonObject values = o.getAsJsonObject("settings");
			for (Setting s : m.getSettings()) {
				if (!values.has(s.getId())) continue;
				try {
					s.fromJson(values.get(s.getId()));
				} catch (RuntimeException e) {
					warn(m, s.getId());
				}
			}
		}
		if (o.has("enabled")) {
			try {
				m.setEnabled(o.get("enabled").getAsBoolean());
			} catch (RuntimeException e) {
				warn(m, "enabled");
			}
		}
	}

	private void warn(Module m, String what) {
		Bulion.LOG.warn("Błędna wartość w konfiguracji: {}.{}", m.getId(), what);
	}

	public void save(ModuleManager manager) {
		for (Module m : manager.all()) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", m.isEnabled());
			o.addProperty("key", m.getKey());
			if (m instanceof HudModule) {
				o.addProperty("x", ((HudModule) m).getPosX());
				o.addProperty("y", ((HudModule) m).getPosY());
				o.addProperty("scale", ((HudModule) m).getScale());
			}
			JsonObject values = new JsonObject();
			for (Setting s : m.getSettings()) values.add(s.getId(), s.toJson());
			o.add("settings", values);
			modulesJson.add(m.getId(), o);
		}
		JsonObject root = new JsonObject();
		root.addProperty("version", 1);
		root.addProperty("language", Lang.isEnglish() ? "en" : "pl");
		root.add("modules", modulesJson);
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Writer writer = Files.newBufferedWriter(tmp, UTF8);
			try {
				writer.write(new GsonBuilder().setPrettyPrinting().create().toJson(root));
			} finally {
				writer.close();
			}
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			Bulion.LOG.error("Nie udało się zapisać konfiguracji", e);
		}
	}
}
