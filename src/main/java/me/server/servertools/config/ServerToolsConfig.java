package me.server.servertools.config;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import me.server.servertools.ServerTools;
import me.server.servertools.creative.SavedLocation;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Configuración del mod, en config/server-tools.json.
 * Si el archivo no existe se crea con los valores por defecto. Si le faltan opciones
 * (por ejemplo tras actualizar el mod) se añaden con su valor por defecto.
 */
public final class ServerToolsConfig {
	private static final String FILE_NAME = "server-tools.json";
	private static final Gson GSON = new GsonBuilder()
			.setPrettyPrinting()
			.disableHtmlEscaping()
			.setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
			.create();

	private static volatile ServerToolsConfig instance = new ServerToolsConfig().normalize();

	public PortalLock portalLock = new PortalLock();
	public Creative creative = new Creative();
	public Ctp ctp = new Ctp();

	public static ServerToolsConfig get() {
		return instance;
	}

	public static synchronized void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		ServerToolsConfig config = null;

		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				config = GSON.fromJson(reader, ServerToolsConfig.class);
			} catch (Exception e) {
				ServerTools.LOGGER.error("No se pudo leer {}, se usan los valores por defecto", path, e);
				instance = new ServerToolsConfig().normalize();
				return; // No se sobrescribe un archivo con errores: así no se pierden los cambios del usuario.
			}
		}

		instance = (config != null ? config : new ServerToolsConfig()).normalize();

		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(instance, writer);
			}
		} catch (Exception e) {
			ServerTools.LOGGER.error("No se pudo guardar {}", path, e);
		}

		ServerTools.LOGGER.info("Portales del End bloqueados en: {}", instance.portalLock.blockedDimensions);
	}

	/** Rellena lo que falte con los valores por defecto y prepara los datos derivados. */
	private ServerToolsConfig normalize() {
		if (portalLock == null) portalLock = new PortalLock();
		if (creative == null) creative = new Creative();
		if (ctp == null) ctp = new Ctp();
		portalLock.normalize();
		creative.normalize();
		ctp.normalize();
		return this;
	}

	public static final class PortalLock {
		/** Dimensiones donde no funcionan los portales del End ni los End gateways. */
		public List<String> blockedDimensions = new ArrayList<>(List.of("m:creativo", "m:creativo_nether"));
		/** Aviso que ve el jugador al entrar en un portal bloqueado. Vacío para no mostrar nada. */
		public String message = "Los portales están desactivados en esta dimensión";

		private transient Set<String> blockedSet = Set.of();

		public boolean isBlocked(String dimension) {
			return blockedSet.contains(dimension);
		}

		private void normalize() {
			if (blockedDimensions == null) blockedDimensions = new ArrayList<>();
			blockedSet = Set.copyOf(new HashSet<>(blockedDimensions));
		}
	}

	public static final class Creative {
		/** Dimensión creativa principal (la que imita al overworld). */
		public String overworld = "m:creativo";
		/** Dimensión creativa del Nether. */
		public String nether = "m:creativo_nether";
		/** Nombres de los dos mundos en los mensajes ("al creativo", "en el nether creativo"...). */
		public String overworldName = "creativo";
		public String netherName = "nether creativo";
		/** Dónde aparece un jugador la primera vez que va a cada mundo. */
		public Location defaultCreative = new Location("m:creativo", 0.5, 100.0, 0.5);
		public Location defaultCreativeNether = new Location("m:creativo_nether", 0.5, 100.0, 0.5);
		/** Respaldo por si alguien vuelve a survival sin posición guardada (pon el spawn del mundo). */
		public Location defaultSurvival = new Location("minecraft:overworld", 0.5, 184.0, 0.5);
		/** Espera entre usos, en ticks (20 ticks = 1 segundo). */
		public int cooldownTicks = 100;

		private void normalize() {
			if (overworld == null) overworld = "m:creativo";
			if (nether == null) nether = "m:creativo_nether";
			if (overworldName == null) overworldName = "creativo";
			if (netherName == null) netherName = "nether creativo";
			if (defaultCreative == null) defaultCreative = new Location(overworld, 0.5, 100.0, 0.5);
			if (defaultCreativeNether == null) defaultCreativeNether = new Location(nether, 0.5, 100.0, 0.5);
			if (defaultSurvival == null) defaultSurvival = new Location("minecraft:overworld", 0.5, 184.0, 0.5);
			if (cooldownTicks < 0) cooldownTicks = 0;
		}
	}

	public static final class Ctp {
		/** Segundos que tiene un jugador para aceptar una petición de /ctp. */
		public int requestTimeoutSeconds = 60;

		private void normalize() {
			if (requestTimeoutSeconds <= 0) requestTimeoutSeconds = 60;
		}
	}

	public static final class Location {
		public String dimension;
		public double x;
		public double y;
		public double z;
		public float yaw;
		public float pitch;

		public Location() {
		}

		public Location(String dimension, double x, double y, double z) {
			this.dimension = dimension;
			this.x = x;
			this.y = y;
			this.z = z;
		}

		public SavedLocation toSavedLocation() {
			return new SavedLocation(dimension, x, y, z, yaw, pitch);
		}
	}
}
