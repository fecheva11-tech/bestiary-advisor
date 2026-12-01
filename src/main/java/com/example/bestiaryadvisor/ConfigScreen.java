package com.example.bestiaryadvisor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Tiny settings screen opened from Mod Menu: a Hyperion toggle, a HUD toggle and Done. */
public class ConfigScreen extends Screen {
	private final Screen parent;
	private Button hyperionButton;
	private Button hudButton;

	public ConfigScreen(Screen parent) {
		super(Component.literal("Bestiary Advisor"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		AdvisorConfig config = BestiaryAdvisor.config;
		Minecraft mc = Minecraft.getInstance();
		int centerX = this.width / 2;
		int top = this.height / 4;

		StringWidget heading = new StringWidget(getTitle(), mc.font);
		heading.setPosition(centerX - heading.getWidth() / 2, top - 20);
		addRenderableWidget(heading);

		hyperionButton = Button.builder(hyperionLabel(config), button -> {
			config.hasHyperion = !config.hasHyperion;
			button.setMessage(hyperionLabel(config));
			config.save();
			BestiaryAdvisor.refreshPicks();
		}).bounds(centerX - 100, top, 200, 20).build();
		addRenderableWidget(hyperionButton);

		hudButton = Button.builder(hudLabel(config), button -> {
			config.hudEnabled = !config.hudEnabled;
			button.setMessage(hudLabel(config));
			config.save();
		}).bounds(centerX - 100, top + 28, 200, 20).build();
		addRenderableWidget(hudButton);

		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(centerX - 100, top + 68, 200, 20).build());
	}

	private static Component hyperionLabel(AdvisorConfig config) {
		return Component.literal("I have a Hyperion: " + (config.hasHyperion ? "YES" : "NO"));
	}

	private static Component hudLabel(AdvisorConfig config) {
		return Component.literal("Show on screen: " + (config.hudEnabled ? "ON" : "OFF"));
	}

	@Override
	public void onClose() {
		BestiaryAdvisor.config.save();
		Minecraft.getInstance().setScreen(parent);
	}
}
