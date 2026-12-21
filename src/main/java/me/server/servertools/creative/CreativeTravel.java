package me.server.servertools.creative;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.server.servertools.config.ServerToolsConfig;
import me.server.servertools.util.PlayerTeleport;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Viajes entre survival y los mundos creativos.
 *
 * <ul>
 *   <li>/creativo: desde survival va al último mundo creativo en el que estuviste; desde un mundo creativo vuelve a survival.</li>
 *   <li>/creativo nether: desde survival o desde el creativo va al nether creativo; desde el nether creativo va al creativo.</li>
 * </ul>
 *
 * Cada vez que sales de un mundo se guarda dónde estabas, y al volver apareces en ese sitio.
 */
public final class CreativeTravel {
	/** Tick del servidor en el que cada jugador podrá volver a viajar. */
	private static final Map<UUID, Integer> COOLDOWNS = new HashMap<>();

	private CreativeTravel() {
	}

	/** /creativo */
	public static void toggleCreative(ServerPlayer player) {
		if (isOnCooldown(player)) return;

		WorldKind current = WorldKind.of(PlayerTeleport.dimensionOf(player));
		PlayerLocations.PlayerData data = PlayerLocations.get(player.getUUID());

		if (current == WorldKind.SURVIVAL) {
			WorldKind target = data.lastCreative();
			leaveSurvival(player, data, target, enterMessage(target));
		} else {
			if (!travel(player, data, current, WorldKind.SURVIVAL)) return;
			data.setLastCreative(current);
			finish(player, Component.literal("Has vuelto a survival.").withStyle(ChatFormatting.GREEN));
		}
	}

	/** /creativo nether */
	public static void toggleCreativeNether(ServerPlayer player) {
		if (isOnCooldown(player)) return;

		WorldKind current = WorldKind.of(PlayerTeleport.dimensionOf(player));
		PlayerLocations.PlayerData data = PlayerLocations.get(player.getUUID());

		switch (current) {
			case SURVIVAL -> leaveSurvival(player, data, WorldKind.CREATIVE_NETHER, enterMessage(WorldKind.CREATIVE_NETHER));
			case CREATIVE -> {
				if (travel(player, data, WorldKind.CREATIVE, WorldKind.CREATIVE_NETHER)) {
					finish(player, enterMessage(WorldKind.CREATIVE_NETHER));
				}
			}
			case CREATIVE_NETHER -> {
				if (travel(player, data, WorldKind.CREATIVE_NETHER, WorldKind.CREATIVE)) {
					finish(player, Component.literal("Has vuelto al creativo. Usa /creativo (o /c) para volver a survival.").withStyle(ChatFormatting.AQUA));
				}
			}
		}
	}

	private static void leaveSurvival(ServerPlayer player, PlayerLocations.PlayerData data, WorldKind target, Component message) {
		// Evita usarlo para salvarse de una caída o en mitad de un salto.
		if (!player.onGround()) {
			player.sendSystemMessage(Component.literal("Tienes que estar en el suelo para ir a creativo.").withStyle(ChatFormatting.RED));
			return;
		}
		if (travel(player, data, WorldKind.SURVIVAL, target)) {
			finish(player, message);
		}
	}

	private static Component enterMessage(WorldKind target) {
		String text = target == WorldKind.CREATIVE_NETHER
				? "Has entrado en el nether creativo. Usa /creativo (o /c) para volver a survival."
				: "Has entrado en creativo. Usa /creativo (o /c) para volver a survival.";
		return Component.literal(text).withStyle(ChatFormatting.AQUA);
	}

	/**
	 * Guarda la posición actual en la ranura de {@code from} y lleva al jugador a la posición guardada
	 * de {@code to} (o a la posición por defecto si no hay ninguna). Devuelve false si no se ha podido.
	 */
	private static boolean travel(ServerPlayer player, PlayerLocations.PlayerData data, WorldKind from, WorldKind to) {
		SavedLocation destination = data.get(to).orElseGet(to::defaultLocation);
		ServerLevel level = PlayerTeleport.findLevel(player.level().getServer(), destination.dimension());

		if (level == null && data.get(to).isPresent()) {
			// La dimensión guardada ya no existe: se usa la posición por defecto.
			destination = to.defaultLocation();
			level = PlayerTeleport.findLevel(player.level().getServer(), destination.dimension());
		}
		if (level == null) {
			player.sendSystemMessage(Component.literal("No se encuentra la dimensión " + destination.dimension() + ". Avisa a un admin.").withStyle(ChatFormatting.RED));
			return false;
		}

		data.set(from, SavedLocation.of(player));
		PlayerTeleport.teleport(player, level, destination);
		PlayerLocations.save();
		return true;
	}

	private static void finish(ServerPlayer player, Component message) {
		startCooldown(player);
		PlayerTeleport.playSound(player);
		player.sendSystemMessage(message);
	}

	/** Empieza la espera entre viajes. También la usa /ctp cuando trae a alguien desde survival. */
	public static void startCooldown(ServerPlayer player) {
		COOLDOWNS.put(player.getUUID(), player.level().getServer().getTickCount() + ServerToolsConfig.get().creative.cooldownTicks);
	}

	/** Al parar el servidor el contador de ticks vuelve a empezar, así que se olvidan las esperas. */
	public static void reset() {
		COOLDOWNS.clear();
	}

	/** Si el jugador todavía tiene que esperar, se lo dice y devuelve true. */
	public static boolean isOnCooldown(ServerPlayer player) {
		Integer until = COOLDOWNS.get(player.getUUID());
		if (until != null && player.level().getServer().getTickCount() < until) {
			player.sendSystemMessage(Component.literal("Espera unos segundos antes de volver a usarlo.").withStyle(ChatFormatting.RED));
			return true;
		}
		return false;
	}
}
