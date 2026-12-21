package me.server.servertools.creative;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Una posición guardada: dimensión, coordenadas y hacia dónde miraba el jugador. */
public record SavedLocation(String dimension, double x, double y, double z, float yaw, float pitch) {

	public static SavedLocation of(ServerPlayer player) {
		return new SavedLocation(
				player.level().dimension().identifier().toString(),
				player.getX(), player.getY(), player.getZ(),
				player.getYRot(), player.getXRot());
	}

	public CompoundTag toNbt() {
		CompoundTag tag = new CompoundTag();
		tag.putString("dimension", dimension);
		tag.putDouble("x", x);
		tag.putDouble("y", y);
		tag.putDouble("z", z);
		tag.putFloat("yaw", yaw);
		tag.putFloat("pitch", pitch);
		return tag;
	}

	public static Optional<SavedLocation> fromNbt(CompoundTag tag) {
		return tag.getString("dimension").map(dimension -> new SavedLocation(
				dimension,
				tag.getDoubleOr("x", 0.0),
				tag.getDoubleOr("y", 0.0),
				tag.getDoubleOr("z", 0.0),
				tag.getFloatOr("yaw", 0.0f),
				tag.getFloatOr("pitch", 0.0f)));
	}
}
