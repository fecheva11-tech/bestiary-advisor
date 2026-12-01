package com.example.bestiaryadvisor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure logic (no Minecraft classes): given kill counts, work out which mob
 * finishes its next bestiary tier in the least time.
 */
public final class Recommender {

	/** killsPerHour is a no-Hyperion estimate; hyperionMultiplier scales it when the toggle is on. */
	public record Mob(String name, String location, int bracket, int maxTier,
					  double killsPerHour, double hyperionMultiplier) {}

	public record Pick(Mob mob, int nextTier, long killsLeft, double minutes) {}

	/** brackets[b-1][t-1] = cumulative kills needed for tier t in bracket b. */
	private final int[][] brackets;

	public Recommender(int[][] brackets) {
		this.brackets = brackets;
	}

	/** Current tier for a kill count: how many tier thresholds are already met, capped at the mob's max tier. */
	public int tierFor(Mob mob, long kills) {
		int[] thresholds = thresholds(mob);
		int tier = 0;
		while (tier < mob.maxTier() && tier < thresholds.length && kills >= thresholds[tier]) tier++;
		return tier;
	}

	/** All unfinished mobs, fastest next tier first. Keys of killsByName are lower-case normalised names. */
	public List<Pick> rank(List<Mob> mobs, Map<String, Long> killsByName, boolean hasHyperion) {
		List<Pick> picks = new ArrayList<>();
		for (Mob mob : mobs) {
			int[] thresholds = thresholds(mob);
			long kills = killsByName.getOrDefault(normalise(mob.name()), 0L);
			int tier = tierFor(mob, kills);
			if (tier >= mob.maxTier() || tier >= thresholds.length) continue; // maxed

			long killsLeft = thresholds[tier] - kills;
			double rate = mob.killsPerHour() * (hasHyperion ? mob.hyperionMultiplier() : 1.0);
			if (rate <= 0) continue;
			picks.add(new Pick(mob, tier + 1, killsLeft, killsLeft / rate * 60.0));
		}
		picks.sort(Comparator.comparingDouble(Pick::minutes).thenComparing(p -> p.mob().name()));
		return picks;
	}

	private int[] thresholds(Mob mob) {
		int index = Math.max(1, Math.min(mob.bracket(), brackets.length)) - 1;
		return brackets[index];
	}

	public static String normalise(String name) {
		return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}

	public static String formatTime(double minutes) {
		if (minutes < 1) return "<1 min";
		if (minutes < 90) return Math.round(minutes) + " min";
		return String.format(Locale.ROOT, "%.1f h", minutes / 60.0);
	}
}
