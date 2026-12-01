package com.example.bestiaryadvisor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Settings, stored at config/bestiaryadvisor.json. Changed through Mod Menu. */
public final class AdvisorConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("bestiaryadvisor.json");

	/** True if you own a Hyperion: recommendations assume rapid large-area splash damage. */
	public boolean hasHyperion = false;
	public boolean hudEnabled = true;
	public int hudX = 6;
	public int hudY = 6;

	public static AdvisorConfig load() {
		if (Files.exists(PATH)) {
			try (Reader reader = Files.newBufferedReader(PATH)) {
				AdvisorConfig loaded = GSON.fromJson(reader, AdvisorConfig.class);
				if (loaded != null) return loaded;
			} catch (Exception e) {
				BestiaryAdvisor.LOGGER.warn("Could not read config, using defaults", e);
			}
		}
		AdvisorConfig fresh = new AdvisorConfig();
		fresh.save();
		return fresh;
	}

	public void save() {
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH)) {
				GSON.toJson(this, writer);
			}
		} catch (Exception e) {
			BestiaryAdvisor.LOGGER.warn("Could not save config", e);
		}
	}
}
