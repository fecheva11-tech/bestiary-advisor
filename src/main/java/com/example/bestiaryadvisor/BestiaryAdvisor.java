package com.example.bestiaryadvisor;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Minimal bestiary helper.
 * Open your bestiary menu once so the mod can read your kill counts, then it shows
 * the mob that will finish its next tier fastest. Display-only: it never sends
 * packets or automates anything.
 */
public class BestiaryAdvisor implements ClientModInitializer {
	public static final String MOD_ID = "bestiaryadvisor";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static AdvisorConfig config;
	private static DataStore data;

	private static volatile List<Recommender.Pick> picks = List.of();
	private int ticks = 0;
	private int saveTicks = 0;

	@Override
	public void onInitializeClient() {
		config = AdvisorConfig.load();
		data = DataStore.load();
		refreshPicks();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (++ticks < 10) return;
			ticks = 0;

			boolean changed = readBestiaryMenu(client);
			changed |= readTabList(client);
			if (changed) refreshPicks();

			// Kills can change every few seconds from the tab list, so batch the disk writes.
			saveTicks += 10;
			if (saveTicks >= 600) {
				saveTicks = 0;
				data.saveIfDirty();
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> data.saveIfDirty());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> data.saveIfDirty());

		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath(MOD_ID, "next_mob"),
				BestiaryAdvisor::renderHud
		);
	}

	/** Called by the settings screen after the Hyperion toggle changes. */
	public static void refreshPicks() {
		picks = data.recommender.rank(data.mobs, data.kills, config.hasHyperion);
	}

	// --- Reading the in-game bestiary menu ---------------------------------------------------

	/** Returns true if any kill count changed. */
	private static boolean readBestiaryMenu(Minecraft mc) {
		if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return false;
		String title = screen.getTitle().getString();
		if (!title.toLowerCase(Locale.ROOT).contains("bestiary")) return false;

		boolean changed = false;
		for (Slot slot : screen.getMenu().slots) {
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) continue;

			ItemLore lore = stack.get(DataComponents.LORE);
			if (lore == null) continue;

			List<String> lines = new ArrayList<>();
			for (Component line : lore.lines()) lines.add(line.getString());

			Optional<LoreParser.Entry> entry = LoreParser.parse(stack.getHoverName().getString(), lines);
			if (entry.isPresent() && data.update(entry.get().name(), entry.get().kills())) changed = true;
		}

		return changed;
	}

	// --- Reading the tab list "Bestiary" widget ----------------------------------------------

	/**
	 * The server keeps the tab list up to date whether or not the tab overlay is open, so with the
	 * Bestiary widget enabled (/widgets) kills refresh on their own; no key press is needed.
	 * Returns true if any kill count changed.
	 */
	private static boolean readTabList(Minecraft mc) {
		ClientPacketListener connection = mc.getConnection();
		if (connection == null) return false;

		boolean changed = false;
		for (PlayerInfo info : connection.getOnlinePlayers()) {
			Component display = info.getTabListDisplayName();
			if (display == null) continue;

			Optional<TabParser.Entry> entry = TabParser.parse(display.getString());
			if (entry.isEmpty() || !data.isKnown(entry.get().name())) continue;
			if (data.update(entry.get().name(), entry.get().kills())) changed = true;
		}
		return changed;
	}

	// --- HUD ---------------------------------------------------------------------------------

	private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker tickCounter) {
		if (!config.hudEnabled) return;

		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null) return;
		if (mc.getCurrentServer() == null || !mc.getCurrentServer().ip.toLowerCase(Locale.ROOT).contains("hypixel")) return;

		List<Recommender.Pick> current = picks;
		List<String> lines = new ArrayList<>();
		if (current.isEmpty()) {
			lines.add("Bestiary: enable the tab Bestiary widget or open /be");
		} else {
			Recommender.Pick best = current.get(0);
			lines.add("Next: " + best.mob().name() + " (" + best.mob().location() + ")");
			lines.add("Tier " + best.nextTier() + " - " + String.format(Locale.ROOT, "%,d", best.killsLeft())
					+ " kills - ~" + Recommender.formatTime(best.minutes()) + (config.hasHyperion ? " [Hyperion]" : ""));
		}

		int x = config.hudX;
		int y = config.hudY;
		int lineHeight = mc.font.lineHeight + 2;
		int width = 0;
		for (String line : lines) width = Math.max(width, mc.font.width(line));

		graphics.fill(x - 3, y - 3, x + width + 3, y + lines.size() * lineHeight + 1, 0x90000000);
		for (int i = 0; i < lines.size(); i++) {
			int color = (i == 0 && !current.isEmpty()) ? 0xFFFFD75E : 0xFFFFFFFF;
			graphics.text(mc.font, lines.get(i), x, y + i * lineHeight, color, true);
		}
	}
}
