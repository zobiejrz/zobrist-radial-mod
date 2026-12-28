package dev.benzobrist.radial.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** {@code config/zobrist-radial.json}: which menu a tap reopens. */
public final class RadialConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger(ZobristRadialClient.MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("zobrist-radial.json");

	/** The mod ID of the menu opened last. Kept if that mod is removed, in case it comes back. */
	public @Nullable String lastMenu;

	private static @Nullable RadialConfig instance;

	public static RadialConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static RadialConfig load() {
		if (Files.exists(PATH)) {
			try (Reader reader = Files.newBufferedReader(PATH)) {
				RadialConfig config = GSON.fromJson(reader, RadialConfig.class);
				if (config != null) {
					return config;
				}
			} catch (IOException | JsonParseException e) {
				LOGGER.warn("Couldn't read {}, using defaults", PATH, e);
			}
		}
		return new RadialConfig();
	}

	public void setLastMenu(String modId) {
		if (modId.equals(this.lastMenu)) {
			return;
		}
		this.lastMenu = modId;
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			LOGGER.warn("Couldn't write {}", PATH, e);
		}
	}
}
