package me.server.servertools.teleport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Peticiones de /ctp pendientes, en memoria (al reiniciar el servidor se pierden).
 * Para cada jugador que tiene que responder se guarda como mucho una petición por cada jugador que se la ha enviado.
 */
public final class CtpRequests {
	/** Quien tiene que responder → (quien la envió → petición), en orden de llegada. */
	private static final Map<UUID, LinkedHashMap<UUID, CtpRequest>> PENDING = new HashMap<>();

	private CtpRequests() {
	}

	/** Añade la petición. Si ya había una del mismo jugador, la sustituye y pasa a ser la más reciente. */
	public static void add(CtpRequest request) {
		LinkedHashMap<UUID, CtpRequest> requests = PENDING.computeIfAbsent(request.responder(), uuid -> new LinkedHashMap<>());
		requests.remove(request.requester());
		requests.put(request.requester(), request);
	}

	/** La petición que {@code requester} ha enviado a {@code responder}, o null. */
	public static CtpRequest get(UUID responder, UUID requester) {
		LinkedHashMap<UUID, CtpRequest> requests = PENDING.get(responder);
		return requests == null ? null : requests.get(requester);
	}

	/** La petición más reciente que ha recibido {@code responder}, o null. */
	public static CtpRequest latest(UUID responder) {
		LinkedHashMap<UUID, CtpRequest> requests = PENDING.get(responder);
		if (requests == null || requests.isEmpty()) return null;
		CtpRequest latest = null;
		for (CtpRequest request : requests.values()) latest = request;
		return latest;
	}

	public static void remove(CtpRequest request) {
		LinkedHashMap<UUID, CtpRequest> requests = PENDING.get(request.responder());
		if (requests == null) return;
		requests.remove(request.requester());
		if (requests.isEmpty()) PENDING.remove(request.responder());
	}

	/** Quita y devuelve las peticiones caducadas en el tick {@code now}. */
	public static List<CtpRequest> removeExpired(int now) {
		List<CtpRequest> expired = new ArrayList<>();
		Iterator<LinkedHashMap<UUID, CtpRequest>> outer = PENDING.values().iterator();
		while (outer.hasNext()) {
			LinkedHashMap<UUID, CtpRequest> requests = outer.next();
			requests.values().removeIf(request -> {
				if (now >= request.expiresAtTick()) {
					expired.add(request);
					return true;
				}
				return false;
			});
			if (requests.isEmpty()) outer.remove();
		}
		return expired;
	}

	/** Todas las peticiones pendientes (copia). */
	public static List<CtpRequest> all() {
		List<CtpRequest> all = new ArrayList<>();
		PENDING.values().forEach(requests -> all.addAll(requests.values()));
		return all;
	}

	public static void clear() {
		PENDING.clear();
	}
}
