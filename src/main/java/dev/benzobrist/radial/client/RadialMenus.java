package dev.benzobrist.radial.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The menus of the mods that opted in. A mod does that in its {@code fabric.mod.json} alone, with a static method that
 * opens its menu and an item to show on the wheel:
 * <pre>{@code
 * "entrypoints": { "zobrist-radial": [ "com.example.MyModClient::openMenu" ] },
 * "custom": { "zobrist-radial": { "icon": "minecraft:lectern" } }
 * }</pre>
 */
public final class RadialMenus {
	private static final Logger LOGGER = LoggerFactory.getLogger(ZobristRadialClient.MOD_ID);

	/** One mod's menu. Without an icon, or with one that isn't an item, it shows a book. */
	public record Menu(String modId, Component name, @Nullable Identifier iconId, Runnable open) {
		/** Only once a world is loaded: item stacks can't be made before that. */
		public ItemStack icon() {
			return new ItemStack(this.iconId == null ? Items.BOOK : BuiltInRegistries.ITEM.getOptional(this.iconId).orElse(Items.BOOK));
		}
	}

	private static List<Menu> menus = List.of();

	private RadialMenus() {
	}

	/** In mod ID order, so every menu keeps its place on the wheel. */
	public static List<Menu> all() {
		return menus;
	}

	public static @Nullable Menu get(@Nullable String modId) {
		for (Menu menu : menus) {
			if (menu.modId().equals(modId)) {
				return menu;
			}
		}
		return null;
	}

	/** Replaces the menus. {@link #discover} and the tests use this. */
	public static void set(List<Menu> replacement) {
		menus = replacement.stream().sorted(Comparator.comparing(Menu::modId)).toList();
	}

	static void discover() {
		List<Menu> found = new ArrayList<>();
		for (EntrypointContainer<Runnable> container : FabricLoader.getInstance().getEntrypointContainers(ZobristRadialClient.MOD_ID, Runnable.class)) {
			ModMetadata mod = container.getProvider().getMetadata();
			if (found.stream().anyMatch(menu -> menu.modId().equals(mod.getId()))) {
				LOGGER.warn("{} has more than one zobrist-radial entrypoint, using the first", mod.getId());
				continue;
			}
			Runnable open;
			try {
				open = container.getEntrypoint();
			} catch (RuntimeException | LinkageError e) {
				LOGGER.error("Couldn't load the menu of {}, leaving it out", mod.getId(), e);
				continue;
			}
			found.add(new Menu(mod.getId(), Component.literal(mod.getName()), iconId(mod), open));
		}
		set(found);
		LOGGER.info("Menus on the wheel: {}", menus.stream().map(Menu::modId).toList());
	}

	private static @Nullable Identifier iconId(ModMetadata mod) {
		CustomValue settings = mod.getCustomValue(ZobristRadialClient.MOD_ID);
		if (settings == null || settings.getType() != CustomValue.CvType.OBJECT) {
			return null;
		}
		CustomValue icon = settings.getAsObject().get("icon");
		return icon == null || icon.getType() != CustomValue.CvType.STRING ? null : Identifier.tryParse(icon.getAsString());
	}
}
