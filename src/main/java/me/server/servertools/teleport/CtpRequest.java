package me.server.servertools.teleport;

import java.util.UUID;

/**
 * Una petición de /ctp que espera respuesta.
 *
 * @param requester    quien ejecutó /ctp
 * @param requesterName su nombre, para los mensajes aunque se haya desconectado
 * @param mover        quien se va a teletransportar
 * @param responder    quien tiene que aceptar (el que se mueve, o el jugador al que se va)
 * @param responderName su nombre, para los mensajes aunque se haya desconectado
 * @param destination  adónde se va
 * @param expiresAtTick tick del servidor en el que caduca
 */
public record CtpRequest(
		UUID requester,
		String requesterName,
		UUID mover,
		UUID responder,
		String responderName,
		Destination destination,
		int expiresAtTick) {

	/** Adónde lleva la petición. */
	public sealed interface Destination {
	}

	/** A donde esté ese jugador en el momento de aceptar. */
	public record ToPlayer(UUID player) implements Destination {
	}

	/** A unas coordenadas de una dimensión. Se mantiene hacia dónde mira el jugador, como en /tp vanilla. */
	public record ToPosition(String dimension, double x, double y, double z) implements Destination {
	}
}
