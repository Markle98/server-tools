package me.server.servertools.teleport;

import java.util.UUID;
import me.server.servertools.config.ServerToolsConfig;
import me.server.servertools.creative.CreativeTravel;
import me.server.servertools.creative.PlayerLocations;
import me.server.servertools.creative.SavedLocation;
import me.server.servertools.creative.WorldKind;
import me.server.servertools.util.PlayerTeleport;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * /ctp: teletransporte entre jugadores que solo se puede usar desde un mundo creativo.
 *
 * <ul>
 *   <li>/ctp yo x y z: te teletransporta al momento, dentro del mundo creativo en el que estás.</li>
 *   <li>/ctp yo Ana: Ana tiene que aceptar que vayas a ella.</li>
 *   <li>/ctp Ana yo: Ana tiene que aceptar que la lleves a ti.</li>
 *   <li>/ctp Ana x y z: Ana tiene que aceptar que la lleves a esas coordenadas de tu mundo creativo.</li>
 * </ul>
 *
 * El destino siempre está en un mundo creativo. Al que se mueve se le puede traer desde survival; en ese caso
 * funciona como /creativo: tiene que estar en el suelo al aceptar, se guarda su posición de survival y empieza la espera.
 */
public final class Ctp {
	private Ctp() {
	}

	// ------------------------------------------------------------------ Envío

	/** /ctp &lt;jugador1&gt; &lt;jugador2&gt; */
	public static int requestToPlayer(CommandSourceStack source, ServerPlayer executor, ServerPlayer mover, ServerPlayer target) {
		if (!isInCreative(executor)) return fail(source, "Solo puedes usar /ctp desde un mundo creativo.");
		if (same(mover, target)) return fail(source, "No puedes teletransportar a un jugador hasta sí mismo.");
		if (!same(executor, mover) && !same(executor, target)) {
			return fail(source, "Solo puedes teletransportarte tú a otro jugador o traer a otro jugador hasta ti.");
		}
		if (!isInCreative(target)) return fail(source, name(target) + " no está en un mundo creativo.");

		CtpRequest.ToPlayer destination = new CtpRequest.ToPlayer(target.getUUID());
		if (same(executor, mover)) {
			// /ctp yo Ana: acepta Ana.
			sendRequest(executor, mover, target, destination,
					Component.literal(name(executor) + " quiere teletransportarse a ti."));
		} else {
			// /ctp Ana yo: acepta Ana.
			sendRequest(executor, mover, mover, destination,
					Component.literal(name(executor) + " quiere teletransportarte a su posición en el "
							+ worldName(executor) + " " + coords(executor.position()) + "."));
		}
		return 1;
	}

	/** /ctp &lt;jugador1&gt; &lt;x y z&gt; */
	public static int requestToPosition(CommandSourceStack source, ServerPlayer executor, ServerPlayer mover, Vec3 position) {
		if (!isInCreative(executor)) return fail(source, "Solo puedes usar /ctp desde un mundo creativo.");

		String dimension = PlayerTeleport.dimensionOf(executor);
		CtpRequest.ToPosition destination = new CtpRequest.ToPosition(dimension, position.x, position.y, position.z);

		if (same(executor, mover)) {
			// /ctp yo x y z: no hace falta confirmación.
			move(mover, executor.level(), new SavedLocation(dimension, position.x, position.y, position.z, mover.getYRot(), mover.getXRot()));
			mover.sendSystemMessage(Component.literal("Te has teletransportado a " + coords(position) + ".").withStyle(ChatFormatting.AQUA));
			return 1;
		}

		sendRequest(executor, mover, mover, destination,
				Component.literal(name(executor) + " quiere teletransportarte al " + worldName(executor) + " " + coords(position) + "."));
		return 1;
	}

	private static void sendRequest(ServerPlayer requester, ServerPlayer mover, ServerPlayer responder,
									CtpRequest.Destination destination, MutableComponent question) {
		int timeout = ServerToolsConfig.get().ctp.requestTimeoutSeconds;
		CtpRequests.add(new CtpRequest(
				requester.getUUID(), name(requester),
				mover.getUUID(),
				responder.getUUID(), name(responder),
				destination,
				requester.level().getServer().getTickCount() + timeout * 20));

		String requesterName = name(requester);
		responder.sendSystemMessage(question.withStyle(ChatFormatting.YELLOW)
				.append(" ")
				.append(button("[Aceptar]", ChatFormatting.GREEN, "/ctpaceptar " + requesterName, "Aceptar la petición de " + requesterName))
				.append(" ")
				.append(button("[Rechazar]", ChatFormatting.RED, "/ctprechazar " + requesterName, "Rechazar la petición de " + requesterName)));

		requester.sendSystemMessage(Component.literal("Petición enviada a " + name(responder) + ". Tiene " + timeout + " segundos para aceptarla.")
				.withStyle(ChatFormatting.GRAY));
	}

	// ------------------------------------------------------------------ Respuesta

	/** /ctpaceptar [jugador]. {@code requester} es null si no se ha indicado. */
	public static int accept(CommandSourceStack source, ServerPlayer responder, ServerPlayer requester) {
		CtpRequest request = findRequest(source, responder, requester);
		if (request == null) return 0;

		MinecraftServer server = responder.level().getServer();
		ServerPlayer requesterPlayer = server.getPlayerList().getPlayer(request.requester());
		ServerPlayer mover = server.getPlayerList().getPlayer(request.mover());

		if (requesterPlayer == null || mover == null) {
			return cancel(request, server, request.requesterName() + " se ha desconectado.");
		}
		if (!isInCreative(requesterPlayer)) {
			return cancel(request, server, request.requesterName() + " ya no está en un mundo creativo.");
		}

		// Adónde se va, con la situación de ahora (no la de cuando se envió la petición).
		ServerLevel level;
		SavedLocation location;
		if (request.destination() instanceof CtpRequest.ToPlayer toPlayer) {
			ServerPlayer target = server.getPlayerList().getPlayer(toPlayer.player());
			if (target == null) return cancel(request, server, "El jugador de destino se ha desconectado.");
			if (!isInCreative(target)) return cancel(request, server, name(target) + " ya no está en un mundo creativo.");
			level = target.level();
			// Como en /tp vanilla: se llega mirando hacia donde mira el otro jugador.
			location = SavedLocation.of(target);
		} else {
			CtpRequest.ToPosition toPosition = (CtpRequest.ToPosition) request.destination();
			level = PlayerTeleport.findLevel(server, toPosition.dimension());
			if (level == null) return cancel(request, server, "No se encuentra la dimensión " + toPosition.dimension() + ".");
			location = new SavedLocation(toPosition.dimension(), toPosition.x(), toPosition.y(), toPosition.z(), mover.getYRot(), mover.getXRot());
		}

		// Si viene desde survival, mismas condiciones que /creativo. La petición sigue pendiente para que pueda volver a intentarlo.
		if (WorldKind.of(PlayerTeleport.dimensionOf(mover)) == WorldKind.SURVIVAL) {
			if (!mover.onGround()) {
				mover.sendSystemMessage(Component.literal("Tienes que estar en el suelo para aceptar.").withStyle(ChatFormatting.RED));
				return 0;
			}
			if (CreativeTravel.isOnCooldown(mover)) return 0;
		}

		CtpRequests.remove(request);
		move(mover, level, location);

		responder.sendSystemMessage(Component.literal("Has aceptado la petición de " + request.requesterName() + ".").withStyle(ChatFormatting.GREEN));
		requesterPlayer.sendSystemMessage(Component.literal(request.responderName() + " ha aceptado tu petición de teletransporte.").withStyle(ChatFormatting.GREEN));
		return 1;
	}

	/** /ctprechazar [jugador]. {@code requester} es null si no se ha indicado. */
	public static int deny(CommandSourceStack source, ServerPlayer responder, ServerPlayer requester) {
		CtpRequest request = findRequest(source, responder, requester);
		if (request == null) return 0;

		CtpRequests.remove(request);
		responder.sendSystemMessage(Component.literal("Has rechazado la petición de " + request.requesterName() + ".").withStyle(ChatFormatting.GRAY));
		ServerPlayer requesterPlayer = responder.level().getServer().getPlayerList().getPlayer(request.requester());
		if (requesterPlayer != null) {
			requesterPlayer.sendSystemMessage(Component.literal(request.responderName() + " ha rechazado tu petición de teletransporte.").withStyle(ChatFormatting.RED));
		}
		return 1;
	}

	private static CtpRequest findRequest(CommandSourceStack source, ServerPlayer responder, ServerPlayer requester) {
		CtpRequest request = requester != null
				? CtpRequests.get(responder.getUUID(), requester.getUUID())
				: CtpRequests.latest(responder.getUUID());
		if (request == null) {
			fail(source, requester != null
					? "No tienes ninguna petición de teletransporte de " + name(requester) + "."
					: "No tienes peticiones de teletransporte pendientes.");
		}
		return request;
	}

	/** Anula la petición y avisa a los dos jugadores (a los que sigan conectados). */
	private static int cancel(CtpRequest request, MinecraftServer server, String reason) {
		CtpRequests.remove(request);
		Component message = Component.literal("Se ha cancelado el teletransporte: " + reason).withStyle(ChatFormatting.RED);
		ServerPlayer requester = server.getPlayerList().getPlayer(request.requester());
		ServerPlayer responder = server.getPlayerList().getPlayer(request.responder());
		if (requester != null) requester.sendSystemMessage(message);
		if (responder != null) responder.sendSystemMessage(message);
		return 0;
	}

	// ------------------------------------------------------------------ Caducidad

	/** Se llama en cada tick del servidor; una vez por segundo revisa las peticiones. */
	public static void tick(MinecraftServer server) {
		int now = server.getTickCount();
		if (now % 20 != 0) return;

		for (CtpRequest request : CtpRequests.removeExpired(now)) {
			ServerPlayer requester = server.getPlayerList().getPlayer(request.requester());
			ServerPlayer responder = server.getPlayerList().getPlayer(request.responder());
			if (requester != null) {
				requester.sendSystemMessage(Component.literal("Tu petición de teletransporte a " + request.responderName() + " ha caducado.").withStyle(ChatFormatting.GRAY));
			}
			if (responder != null) {
				responder.sendSystemMessage(Component.literal("La petición de teletransporte de " + request.requesterName() + " ha caducado.").withStyle(ChatFormatting.GRAY));
			}
		}

		// Si uno de los dos se ha ido, no tiene sentido esperar a que caduque.
		for (CtpRequest request : CtpRequests.all()) {
			UUID gone = null;
			String goneName = null;
			if (server.getPlayerList().getPlayer(request.requester()) == null) {
				gone = request.requester();
				goneName = request.requesterName();
			} else if (server.getPlayerList().getPlayer(request.responder()) == null) {
				gone = request.responder();
				goneName = request.responderName();
			}
			if (gone != null) cancel(request, server, goneName + " se ha desconectado.");
		}
	}

	// ------------------------------------------------------------------ Utilidades

	/**
	 * Mueve al jugador. Si cambia de mundo, guarda dónde estaba (como /creativo), para que al volver con
	 * /creativo aparezca ahí. Si venía de survival, empieza la espera entre viajes.
	 */
	private static void move(ServerPlayer player, ServerLevel level, SavedLocation location) {
		String fromDimension = PlayerTeleport.dimensionOf(player);
		WorldKind from = WorldKind.of(fromDimension);
		boolean changesWorld = !fromDimension.equals(location.dimension());

		if (changesWorld) {
			PlayerLocations.get(player.getUUID()).set(from, SavedLocation.of(player));
		}
		PlayerTeleport.teleport(player, level, location);
		if (changesWorld) PlayerLocations.save();
		if (from == WorldKind.SURVIVAL) CreativeTravel.startCooldown(player);
		PlayerTeleport.playSound(player);
	}

	private static boolean isInCreative(ServerPlayer player) {
		return WorldKind.of(PlayerTeleport.dimensionOf(player)).isCreative();
	}

	private static String worldName(ServerPlayer player) {
		return WorldKind.of(PlayerTeleport.dimensionOf(player)).displayName();
	}

	private static boolean same(ServerPlayer a, ServerPlayer b) {
		return a.getUUID().equals(b.getUUID());
	}

	private static String name(ServerPlayer player) {
		return player.getScoreboardName();
	}

	private static String coords(Vec3 position) {
		return "(" + (int) Math.floor(position.x) + ", " + (int) Math.floor(position.y) + ", " + (int) Math.floor(position.z) + ")";
	}

	private static MutableComponent button(String text, ChatFormatting color, String command, String hover) {
		return Component.literal(text).withStyle(style -> style
				.withColor(color)
				.withBold(true)
				.withClickEvent(new ClickEvent.RunCommand(command))
				.withHoverEvent(new HoverEvent.ShowText(Component.literal(hover))));
	}

	private static int fail(CommandSourceStack source, String message) {
		source.sendFailure(Component.literal(message));
		return 0;
	}
}
