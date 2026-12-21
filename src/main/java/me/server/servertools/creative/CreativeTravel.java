package me.server.servertools.creative;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.server.servertools.config.ServerToolsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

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

		WorldKind current = WorldKind.of(currentDimension(player));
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

		WorldKind current = WorldKind.of(currentDimension(player));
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
		ServerLevel level = findLevel(player, destination.dimension());

		if (level == null && data.get(to).isPresent()) {
			// La dimensión guardada ya no existe: se usa la posición por defecto.
			destination = to.defaultLocation();
			level = findLevel(player, destination.dimension());
		}
		if (level == null) {
			player.sendSystemMessage(Component.literal("No se encuentra la dimensión " + destination.dimension() + ". Avisa a un admin.").withStyle(ChatFormatting.RED));
			return false;
		}

		data.set(from, SavedLocation.of(player));
		teleport(player, level, destination);
		PlayerLocations.save();
		return true;
	}

	/** Igual que hace /tp de vanilla. */
	private static void teleport(ServerPlayer player, ServerLevel level, SavedLocation to) {
		player.teleportTo(level, to.x(), to.y(), to.z(), Set.of(), to.yaw(), to.pitch(), true);
		if (!player.isFallFlying()) {
			player.setDeltaMovement(player.getDeltaMovement().multiply(1.0, 0.0, 1.0));
			player.setOnGround(true);
		}
	}

	private static void finish(ServerPlayer player, Component message) {
		COOLDOWNS.put(player.getUUID(), player.level().getServer().getTickCount() + ServerToolsConfig.get().creative.cooldownTicks);
		// Solo lo oye el jugador, como el "playsound ... @s" del datapack.
		player.connection.send(new ClientboundSoundPacket(
				BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ENDERMAN_TELEPORT), SoundSource.PLAYERS,
				player.getX(), player.getY(), player.getZ(), 1.0f, 1.0f, player.getRandom().nextLong()));
		player.sendSystemMessage(message);
	}

	/** Al parar el servidor el contador de ticks vuelve a empezar, así que se olvidan las esperas. */
	public static void reset() {
		COOLDOWNS.clear();
	}

	private static boolean isOnCooldown(ServerPlayer player) {
		Integer until = COOLDOWNS.get(player.getUUID());
		if (until != null && player.level().getServer().getTickCount() < until) {
			player.sendSystemMessage(Component.literal("Espera unos segundos antes de volver a usarlo.").withStyle(ChatFormatting.RED));
			return true;
		}
		return false;
	}

	private static String currentDimension(ServerPlayer player) {
		return player.level().dimension().identifier().toString();
	}

	private static ServerLevel findLevel(ServerPlayer player, String dimension) {
		Identifier id = Identifier.tryParse(dimension);
		if (id == null) return null;
		ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
		return player.level().getServer().getLevel(key);
	}
}
