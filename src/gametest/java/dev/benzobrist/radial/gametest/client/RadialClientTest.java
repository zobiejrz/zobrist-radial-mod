package dev.benzobrist.radial.gametest.client;

import dev.benzobrist.radial.client.RadialMenus;
import dev.benzobrist.radial.client.RadialWheel;
import dev.benzobrist.radial.client.ZobristRadialClient;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * The menu key and the wheel in a real client. First with the menus of the mods that are really loaded: only this test
 * mod's, unless more are added with {@code -Dfabric.addMods}. Then with three stand-ins.
 */
public final class RadialClientTest implements FabricClientGameTest {
	private static final String TEST_MOD = "zobrist-radial-gametest";
	private static final int LONGER_THAN_A_TAP = 10;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			context.waitTicks(20);

			opensRealMenus(context);

			context.runOnClient(client -> RadialMenus.set(List.of(
					standIn("a", "Enchant Reroll", "minecraft:enchanting_table"),
					standIn("b", "Librarian Reroll", "minecraft:lectern"),
					standIn("c", "No Such Icon", "minecraft:not_an_item"))));
			hintsWithoutLastMenu(context);
			middlePicksNothing(context);
			for (int slice = 0; slice < 3; slice++) {
				picks(context, slice);
			}
			tapReopensLast(context);
			closesForScreens(context);
			mouseTurnsCameraAgain(context);

			context.runOnClient(client -> RadialMenus.set(List.of()));
			context.getInput().pressKey(ZobristRadialClient.OPEN);
			context.waitTicks(3);
			context.takeScreenshot("radial_hint_none");
			expectScreen(context, null, "no menus");
		}
	}

	private static RadialMenus.Menu standIn(String id, String name, String icon) {
		return new RadialMenus.Menu(id, Component.literal(name), Identifier.parse(icon), () -> TestMenuScreen.open(id));
	}

	private static void opensRealMenus(ClientGameTestContext context) {
		List<String> ids = context.computeOnClient(client -> RadialMenus.all().stream().map(RadialMenus.Menu::modId).toList());
		check(ids.contains(TEST_MOD), "this mod's fabric.mod.json entry wasn't found, only " + ids);
		if (ids.size() == 1) {
			context.getInput().holdKey(ZobristRadialClient.OPEN);
			context.waitTicks(1);
			expectScreen(context, "opted in", "a press with one menu");
			context.waitTicks(LONGER_THAN_A_TAP);
			check(!wheelOpen(context), "the wheel opened with one menu");
			context.getInput().releaseKey(ZobristRadialClient.OPEN);
			context.setScreen(() -> null);
			context.waitTicks(2);
			return;
		}
		for (int slice = 0; slice < ids.size(); slice++) {
			holdOver(context, slice);
			context.takeScreenshot("radial_real_" + ids.get(slice));
			context.getInput().releaseKey(ZobristRadialClient.OPEN);
			context.waitTicks(3);
			String screen = context.computeOnClient(client -> client.gui.screen() == null ? null : client.gui.screen().getClass().getName());
			check(screen != null, ids.get(slice) + " opened no screen");
			String modPackage = context.computeOnClient(client -> client.gui.screen().getClass().getPackageName());
			check(modPackage.startsWith("dev.benzobrist."), ids.get(slice) + " opened " + screen);
			context.takeScreenshot("radial_real_" + ids.get(slice) + "_opened");
			context.setScreen(() -> null);
			context.waitTicks(2);
		}
	}

	/** The last menu is the test mod's by now, and it isn't on the wheel any more. */
	private static void hintsWithoutLastMenu(ClientGameTestContext context) {
		context.getInput().pressKey(ZobristRadialClient.OPEN);
		context.waitTicks(3);
		context.takeScreenshot("radial_hint_hold");
		expectScreen(context, null, "a tap with no last menu");
		check(!wheelOpen(context), "a tap left the wheel open");
	}

	private static void middlePicksNothing(ClientGameTestContext context) {
		context.getInput().holdKey(ZobristRadialClient.OPEN);
		context.waitTicks(LONGER_THAN_A_TAP);
		check(wheelOpen(context), "holding the key didn't open the wheel");
		context.takeScreenshot("radial_wheel_middle");
		context.getInput().releaseKey(ZobristRadialClient.OPEN);
		context.waitTicks(3);
		check(!wheelOpen(context), "letting go didn't close the wheel");
		expectScreen(context, null, "letting go in the middle");
	}

	private static void picks(ClientGameTestContext context, int slice) {
		String id = context.computeOnClient(client -> RadialMenus.all().get(slice).modId());
		holdOver(context, slice);
		context.takeScreenshot("radial_wheel_" + id);
		context.getInput().releaseKey(ZobristRadialClient.OPEN);
		context.waitTicks(3);
		expectScreen(context, id, "letting go over slice " + slice);
		context.setScreen(() -> null);
		context.waitTicks(2);
	}

	private static void tapReopensLast(ClientGameTestContext context) {
		context.getInput().pressKey(ZobristRadialClient.OPEN);
		context.waitTicks(3);
		expectScreen(context, "c", "a tap");
		context.setScreen(() -> null);
		context.waitTicks(2);
	}

	private static void closesForScreens(ClientGameTestContext context) {
		holdOver(context, 0);
		context.setScreen(() -> new TestMenuScreen("other"));
		context.waitTicks(2);
		check(!wheelOpen(context), "the wheel stayed open behind a screen");
		context.getInput().releaseKey(ZobristRadialClient.OPEN);
		context.waitTicks(2);
		expectScreen(context, "other", "letting go behind a screen");
		context.setScreen(() -> null);
		context.waitTicks(3);
		expectScreen(context, null, "closing that screen");
	}

	/** Also shows that the camera checks in {@link #holdOver} mean something: this movement does reach the camera. */
	private static void mouseTurnsCameraAgain(ClientGameTestContext context) {
		float before = context.computeOnClient(client -> client.player.getYRot());
		moveMouse(context, 100, 0);
		context.waitTicks(2);
		check(before != context.computeOnClient(client -> client.player.getYRot()), "the mouse doesn't turn the camera with the wheel closed");
	}

	/** Holds the key and moves the mouse over a slice, checking that the camera doesn't follow. */
	private static void holdOver(ClientGameTestContext context, int slice) {
		context.getInput().holdKey(ZobristRadialClient.OPEN);
		context.waitTicks(LONGER_THAN_A_TAP);
		check(wheelOpen(context), "holding the key didn't open the wheel");
		String look = look(context);
		double[] move = context.computeOnClient(client -> {
			double angle = Math.toRadians(slice * 360.0 / RadialMenus.all().size());
			double pixels = 30.0 * client.getWindow().getGuiScale();
			return new double[]{Math.sin(angle) * pixels, -Math.cos(angle) * pixels};
		});
		moveMouse(context, move[0], move[1]);
		context.waitTicks(2);
		String expected = context.computeOnClient(client -> RadialMenus.all().get(slice).modId());
		String hovered = context.computeOnClient(client -> RadialWheel.hovered() == null ? null : RadialWheel.hovered().modId());
		check(expected.equals(hovered), "the cursor is over " + hovered + ", expected " + expected);
		check(look.equals(look(context)), "the camera turned with the wheel open: " + look + " to " + look(context));
	}

	/** Minecraft ignores the first movement after it grabs the mouse, so that one goes nowhere. */
	private static void moveMouse(ClientGameTestContext context, double dx, double dy) {
		context.getInput().moveCursor(0, 0);
		context.getInput().moveCursor(dx, dy);
	}

	private static String look(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.player.getYRot() + " " + client.player.getXRot());
	}

	private static boolean wheelOpen(ClientGameTestContext context) {
		return context.computeOnClient(client -> RadialWheel.isOpen());
	}

	private static void expectScreen(ClientGameTestContext context, @Nullable String name, String after) {
		String actual = context.computeOnClient(client -> client.gui.screen() == null ? null
				: client.gui.screen() instanceof TestMenuScreen menu ? menu.name() : client.gui.screen().getClass().getName());
		check(Objects.equals(name, actual), "after " + after + " the screen is " + actual + ", expected " + name);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
