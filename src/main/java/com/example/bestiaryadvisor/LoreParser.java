package com.example.bestiaryadvisor;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pulls "mob name" and "total kills" out of a bestiary menu item
 * (item name like "Zombie 5" or "Zombie V", lore containing "Kills: 1,234").
 * Pure logic, no Minecraft classes.
 */
public final class LoreParser {
	public record Entry(String name, long kills) {}

	private static final Pattern TRAILING_TIER = Pattern.compile("^(.*?)(?:\\s+(?:[IVXL]+|\\d+))?$");
	private static final Pattern KILLS = Pattern.compile("(?i)\\bkills\\b\\s*:?\\s*([\\d,]+)");

	private LoreParser() {}

	public static Optional<Entry> parse(String itemName, List<String> lore) {
		if (itemName == null || itemName.isBlank()) return Optional.empty();

		Long kills = null;
		for (String line : lore) {
			Matcher m = KILLS.matcher(line);
			if (m.find()) {
				try {
					kills = Long.parseLong(m.group(1).replace(",", ""));
				} catch (NumberFormatException ignored) {
					// keep looking
				}
				break;
			}
		}
		if (kills == null) return Optional.empty();

		Matcher nameMatch = TRAILING_TIER.matcher(itemName.trim());
		String name = nameMatch.matches() ? nameMatch.group(1).trim() : itemName.trim();
		if (name.isEmpty()) return Optional.empty();
		return Optional.of(new Entry(name, kills));
	}
}
