package ru.nern.playerladder;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class PlayerLadder implements ModInitializer {
	public static final String MOD_ID = "playerladder";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json");
	private static Config config = new Config();

	@Override
	public void onInitialize() {
		loadConfig();

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				SharedHandler.onLogOut(handler.player));

		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> switch (PlayerLadder.config().server.mode) {
            case RIDE -> SharedHandler.rideEntity(player, entity, level, hand);
            case PICK_UP -> SharedHandler.pickUpEntity(player, entity, level, hand);
            case DO_NOTHING -> InteractionResult.PASS;
        });
	}

	public static Config config() {
		return config;
	}

	private static void loadConfig() {
		if (Files.exists(CONFIG_PATH)) {
			try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
				Config loadedConfig = GSON.fromJson(reader, Config.class);
				if (loadedConfig != null) {
					config = loadedConfig;
				}
			} catch (IOException | RuntimeException exception) {
				LOGGER.warn("Failed to read config {}, using defaults", CONFIG_PATH, exception);
				config = new Config();
			}
		} else {
			saveConfig();
		}

		if (config.server == null) {
			config.server = new Config.Server();
		}
		if (config.client == null) {
			config.client = new Config.Client();
		}
		if (config.server.excludedLivingEntities == null) {
			config.server.excludedLivingEntities = Config.Server.DEFAULT_EXCLUDED_LIVING_ENTITIES;
		}

		SharedHandler.setExcludedEntries(config.server.excludedLivingEntities);
	}

	public static void saveConfig() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException exception) {
			LOGGER.warn("Failed to save config {}", CONFIG_PATH, exception);
		}
	}

	public static class Config {
		public Server server = new Server();
		public Client client = new Client();

		public static class Server {
			private static final List<String> DEFAULT_EXCLUDED_LIVING_ENTITIES = List.of("minecraft:wither", "minecraft:ender_dragon", "minecraft:warden", "minecraft:minecart", "#minecraft:boat", "#minecraft:dismounts_underwater");

			public ClickMode mode = ClickMode.RIDE;
			public int pickUpLimit = 16;
			public int stepUpLimit = 16;
			public boolean interactWithAnyLiving = false;
			public boolean allowPlayers = true;
			public boolean dismountOnGameModeChange = false;

			public List<String> excludedLivingEntities = DEFAULT_EXCLUDED_LIVING_ENTITIES;

			public boolean rideExtension = true;
		}

		public static class Client {
			public boolean allowInteractions = true;
		}
	}

	public enum ClickMode {
		RIDE,
		PICK_UP,
		DO_NOTHING
	}
}
