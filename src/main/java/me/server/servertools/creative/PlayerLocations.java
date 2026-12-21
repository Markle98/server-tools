package me.server.servertools.creative;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import me.server.servertools.ServerTools;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Últimas posiciones de cada jugador en survival, creativo y nether creativo, y el último mundo
 * creativo en el que estuvo. Se guardan en &lt;mundo&gt;/server-tools/player_locations.dat.
 */
public final class PlayerLocations {
	private static final int DATA_VERSION = 1;
	private static final Map<UUID, PlayerData> PLAYERS = new HashMap<>();
	private static Path file;

	private PlayerLocations() {
	}

	public static final class PlayerData {
		private final Map<WorldKind, SavedLocation> locations = new EnumMap<>(WorldKind.class);
		private WorldKind lastCreative = WorldKind.CREATIVE;

		public Optional<SavedLocation> get(WorldKind kind) {
			return Optional.ofNullable(locations.get(kind));
		}

		public void set(WorldKind kind, SavedLocation location) {
			locations.put(kind, location);
		}

		public WorldKind lastCreative() {
			return lastCreative;
		}

		public void setLastCreative(WorldKind kind) {
			if (kind.isCreative()) lastCreative = kind;
		}
	}

	public static PlayerData get(UUID player) {
		return PLAYERS.computeIfAbsent(player, uuid -> new PlayerData());
	}

	public static void load(MinecraftServer server) {
		load(server.getWorldPath(LevelResource.ROOT).resolve("server-tools").resolve("player_locations.dat").normalize());
	}

	static void load(Path path) {
		PLAYERS.clear();
		file = path;
		if (!Files.exists(file)) return;

		try {
			CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
			CompoundTag players = root.getCompoundOrEmpty("players");
			for (String key : players.keySet()) {
				UUID uuid;
				try {
					uuid = UUID.fromString(key);
				} catch (IllegalArgumentException e) {
					continue;
				}
				CompoundTag tag = players.getCompoundOrEmpty(key);
				PlayerData data = new PlayerData();
				for (WorldKind kind : WorldKind.values()) {
					tag.getCompound(kind.key()).flatMap(SavedLocation::fromNbt).ifPresent(location -> data.set(kind, location));
				}
				tag.getString("last_creative").map(WorldKind::fromKey).ifPresent(data::setLastCreative);
				PLAYERS.put(uuid, data);
			}
			ServerTools.LOGGER.info("Cargadas las posiciones de {} jugadores", PLAYERS.size());
		} catch (Exception e) {
			ServerTools.LOGGER.error("No se pudo leer {}", file, e);
		}
	}

	public static void save() {
		if (file == null) return;

		CompoundTag players = new CompoundTag();
		PLAYERS.forEach((uuid, data) -> {
			CompoundTag tag = new CompoundTag();
			data.locations.forEach((kind, location) -> tag.put(kind.key(), location.toNbt()));
			tag.putString("last_creative", data.lastCreative.key());
			players.put(uuid.toString(), tag);
		});

		CompoundTag root = new CompoundTag();
		root.putInt("data_version", DATA_VERSION);
		root.put("players", players);

		try {
			Files.createDirectories(file.getParent());
			// Se escribe en un archivo temporal y luego se reemplaza, para no dejar el archivo a medias si algo falla.
			Path temp = file.resolveSibling(file.getFileName() + ".tmp");
			NbtIo.writeCompressed(root, temp);
			try {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			ServerTools.LOGGER.error("No se pudo guardar {}", file, e);
		}
	}

	public static void unload() {
		PLAYERS.clear();
		file = null;
	}
}
