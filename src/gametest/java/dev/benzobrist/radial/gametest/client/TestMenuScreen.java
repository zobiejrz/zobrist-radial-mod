package dev.benzobrist.radial.gametest.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** An empty menu that knows its name. {@link #openMenu} opts the test mod in through its {@code fabric.mod.json}. */
public final class TestMenuScreen extends Screen {
	private final String name;

	public TestMenuScreen(String name) {
		super(Component.literal(name));
		this.name = name;
	}

	public String name() {
		return this.name;
	}

	public static void openMenu() {
		open("opted in");
	}

	public static void open(String name) {
		Minecraft.getInstance().gui.setScreen(new TestMenuScreen(name));
	}
}
