package dev.benzobrist.radial.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The one menu key. With a single opted-in menu ({@link RadialMenus}) it opens that menu. With more, holding it opens
 * {@link RadialWheel} and letting go chooses, and a tap reopens the menu used last.
 */
public final class ZobristRadialClient implements ClientModInitializer {
	public static final String MOD_ID = "zobrist-radial";
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, MOD_ID));
	/** Opted-in mods name this key in their own texts, so its name has to stay the same. */
	public static final KeyMapping OPEN = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.zobrist-radial.open",
			InputConstants.KEY_J,
			CATEGORY
	));
	/** Holding the key this many ticks opens the wheel. Shorter is a tap. */
	private static final int HOLD_TICKS = 5;
	private static final int NOT_PRESSED = -1;

	/** Ticks the current press has lasted, or {@link #NOT_PRESSED}. */
	private static int heldTicks = NOT_PRESSED;

	@Override
	public void onInitializeClient() {
		ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> RadialMenus.discover());
		ClientTickEvents.END_CLIENT_TICK.register(ZobristRadialClient::tick);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "wheel"), RadialWheel::extract);
	}

	private static void tick(Minecraft minecraft) {
		// A tap can start and end between two ticks, so presses are taken from the clicks and not from isDown.
		while (OPEN.consumeClick()) {
			if (heldTicks == NOT_PRESSED) {
				heldTicks = 0;
			}
		}
		if (minecraft.player == null || minecraft.gui.screen() != null) {
			RadialWheel.close();
			heldTicks = NOT_PRESSED;
			return;
		}
		if (heldTicks == NOT_PRESSED) {
			return;
		}

		List<RadialMenus.Menu> menus = RadialMenus.all();
		if (menus.size() < 2) {
			heldTicks = NOT_PRESSED;
			if (menus.isEmpty()) {
				minecraft.player.sendOverlayMessage(Component.translatable("zobrist-radial.hint.none"));
			} else {
				open(menus.getFirst());
			}
			return;
		}

		if (OPEN.isDown()) {
			if (!RadialWheel.isOpen() && ++heldTicks >= HOLD_TICKS) {
				RadialWheel.open();
				// Clear a message above the hotbar, such as our own hint: in a small window the menu names go there.
				minecraft.player.sendOverlayMessage(Component.empty());
			}
			return;
		}
		heldTicks = NOT_PRESSED;
		if (RadialWheel.isOpen()) {
			RadialMenus.Menu picked = RadialWheel.hovered();
			RadialWheel.close();
			if (picked != null) {
				open(picked);
			}
			return;
		}
		RadialMenus.Menu last = RadialMenus.get(RadialConfig.get().lastMenu);
		if (last != null) {
			open(last);
		} else {
			minecraft.player.sendOverlayMessage(Component.translatable("zobrist-radial.hint.hold", OPEN.getTranslatedKeyMessage()));
		}
	}

	private static void open(RadialMenus.Menu menu) {
		RadialConfig.get().setLastMenu(menu.modId());
		menu.open().run();
	}
}
