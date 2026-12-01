package com.example.bestiaryadvisor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads the bracket table and mob list, and remembers the kill counts seen in your bestiary menu. */
public final class DataStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir();
	private static final Path MOBS_FILE = CONFIG_DIR.resolve("bestiaryadvisor_mobs.json");
	private static final Path PROGRESS_FILE = CONFIG_DIR.resolve("bestiaryadvisor_progress.json");

	public final Recommender recommender;
	public final List<Recommender.Mob> mobs;
	/** normalised mob name -> total kills */
	public final Map<String, Long> kills;

	private DataStore(Recommender recommender, List<Recommender.Mob> mobs, Map<String, Long> kills) {
		this.recommender = recommender;
		this.mobs = mobs;
		this.kills = kills;
	}

	public static DataStore load() {
		try {
			JsonObject bracketJson = readBundled("brackets.json");
			JsonArray rows = bracketJson.getAsJsonArray("brackets");
			int[][] brackets = new int[rows.size()][];
			for (int b = 0; b < rows.size(); b++) {
				JsonArray row = rows.get(b).getAsJsonArray();
				brackets[b] = new int[row.size()];
				for (int t = 0; t < row.size(); t++) brackets[b][t] = row.get(t).getAsInt();
			}

			// Users can edit this copy to tune kill speeds; it is created from the bundled defaults on first run.
			JsonObject mobJson;
			if (Files.exists(MOBS_FILE)) {
				try (Reader r = Files.newBufferedReader(MOBS_FILE)) {
					mobJson = GSON.fromJson(r, JsonObject.class);
				}
			} else {
				mobJson = readBundled("mobs.json");
				Files.createDirectories(CONFIG_DIR);
				try (Writer w = Files.newBufferedWriter(MOBS_FILE)) {
					GSON.toJson(mobJson, w);
				}
			}

			List<Recommender.Mob> mobs = new ArrayList<>();
			for (JsonElement el : mobJson.getAsJsonArray("mobs")) {
				JsonObject o = el.getAsJsonObject();
				mobs.add(new Recommender.Mob(
						o.get("name").getAsString(),
						o.get("location").getAsString(),
						o.get("bracket").getAsInt(),
						o.get("maxTier").getAsInt(),
						o.get("killsPerHour").getAsDouble(),
						o.get("hyperionMultiplier").getAsDouble()));
			}

			Map<String, Long> kills = new HashMap<>();
			if (Files.exists(PROGRESS_FILE)) {
				try (Reader r = Files.newBufferedReader(PROGRESS_FILE)) {
					Map<String, Long> saved = GSON.fromJson(r, new TypeToken<Map<String, Long>>() {}.getType());
					if (saved != null) kills.putAll(saved);
				} catch (Exception e) {
					BestiaryAdvisor.LOGGER.warn("Could not read saved progress", e);
				}
			}
			return new DataStore(new Recommender(brackets), mobs, kills);
		} catch (Exception e) {
			throw new IllegalStateException("Bestiary Advisor could not load its data files", e);
		}
	}

	private boolean dirty = false;

	/** Record kills seen in the menu or tab list. Returns true if anything changed. */
	public boolean update(String mobName, long totalKills) {
		String key = Recommender.normalise(mobName);
		Long old = kills.put(key, totalKills);
		boolean changed = old == null || old != totalKills;
		if (changed) dirty = true;
		return changed;
	}

	/** True if the name is one of the mobs in the list (used to ignore unrelated tab list lines). */
	public boolean isKnown(String mobName) {
		String key = Recommender.normalise(mobName);
		for (Recommender.Mob mob : mobs) {
			if (Recommender.normalise(mob.name()).equals(key)) return true;
		}
		return false;
	}

	/** Writes progress to disk only if something changed since the last save. */
	public void saveIfDirty() {
		if (dirty) save();
	}

	public void save() {
		try {
			Files.createDirectories(CONFIG_DIR);
			try (Writer w = Files.newBufferedWriter(PROGRESS_FILE)) {
				GSON.toJson(kills, w);
			}
			dirty = false;
		} catch (Exception e) {
			BestiaryAdvisor.LOGGER.warn("Could not save progress", e);
		}
	}

	private static JsonObject readBundled(String file) throws Exception {
		String path = "/data/bestiaryadvisor/" + file;
		try (InputStream in = DataStore.class.getResourceAsStream(path)) {
			if (in == null) throw new IllegalStateException("Missing bundled resource " + path);
			return GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
		}
	}
}
