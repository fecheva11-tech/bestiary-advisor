package com.example.bestiaryadvisor;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses one line of the SkyBlock tab list "Bestiary" widget, e.g.
 * "Ghost 14: 7,500/10,000 (75%)" -> mob "Ghost", kills 7500.
 * Pure logic, no Minecraft classes.
 *
 * Deliberately strict about numbers: abbreviated counts like "7.5k" are skipped because they
 * are approximate, and "MAX" lines are skipped because maxed mobs are never recommended.
 */
public final class TabParser {
	public record Entry(String name, long kills, long nextTarget) {}

	// [leading symbols] Name [tier]: kills/next   (tier is an integer or roman numeral, optional)
	private static final Pattern LINE = Pattern.compile(
			"^[^A-Za-z0-9]*(.+?)(?:\\s+(?:[IVXL]+|\\d+))?\\s*:\\s*"
					+ "([\\d,]+)(?![.\\w])\\s*/\\s*([\\d,]+)(?![.\\w])");

	private TabParser() {}

	public static Optional<Entry> parse(String line) {
		if (line == null) return Optional.empty();
		Matcher m = LINE.matcher(line.trim());
		if (!m.find()) return Optional.empty();
		try {
			String name = m.group(1).trim();
			if (name.isEmpty()) return Optional.empty();
			long kills = Long.parseLong(m.group(2).replace(",", ""));
			long next = Long.parseLong(m.group(3).replace(",", ""));
			return Optional.of(new Entry(name, kills, next));
		} catch (NumberFormatException e) {
			return Optional.empty();
		}
	}
}
