package me.server.servertools.util;

import java.util.Set;
import me.server.servertools.creative.SavedLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Utilidades de teletransporte compartidas por /creativo y /ctp. */
public final class PlayerTeleport {
	private PlayerTeleport() {
	}

	/** Id de la dimensión en la que está el jugador, por ejemplo "m:creativo". */
	public static String dimensionOf(ServerPlayer player) {
		return player.level().dimension().identifier().toString();
	}

	/** El mundo con ese id, o null si no existe o no está cargado. */
	public static ServerLevel findLevel(MinecraftServer server, String dimension) {
		Identifier id = Identifier.tryParse(dimension);
		if (id == null) return null;
		ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
		return server.getLevel(key);
	}

	/** Igual que hace /tp de vanilla. */
	public static void teleport(ServerPlayer player, ServerLevel level, SavedLocation to) {
		player.teleportTo(level, to.x(), to.y(), to.z(), Set.of(), to.yaw(), to.pitch(), true);
		if (!player.isFallFlying()) {
			player.setDeltaMovement(player.getDeltaMovement().multiply(1.0, 0.0, 1.0));
			player.setOnGround(true);
		}
	}

	/** Sonido de teletransporte que solo oye el propio jugador, como "playsound ... @s". */
	public static void playSound(ServerPlayer player) {
		player.connection.send(new ClientboundSoundPacket(
				BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ENDERMAN_TELEPORT), SoundSource.PLAYERS,
				player.getX(), player.getY(), player.getZ(), 1.0f, 1.0f, player.getRandom().nextLong()));
	}
}
