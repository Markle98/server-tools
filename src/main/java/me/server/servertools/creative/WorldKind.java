package me.server.servertools.creative;

import me.server.servertools.config.ServerToolsConfig;

/** A qué grupo pertenece una dimensión, según la configuración. */
public enum WorldKind {
	SURVIVAL("survival"),
	CREATIVE("creative"),
	CREATIVE_NETHER("creative_nether");

	/** Nombre con el que se guarda en el archivo de posiciones. */
	private final String key;

	WorldKind(String key) {
		this.key = key;
	}

	public String key() {
		return key;
	}

	public static WorldKind of(String dimension) {
		ServerToolsConfig.Creative config = ServerToolsConfig.get().creative;
		if (dimension.equals(config.overworld)) return CREATIVE;
		if (dimension.equals(config.nether)) return CREATIVE_NETHER;
		return SURVIVAL;
	}

	public static WorldKind fromKey(String key) {
		for (WorldKind kind : values()) {
			if (kind.key.equals(key)) return kind;
		}
		return null;
	}

	public boolean isCreative() {
		return this != SURVIVAL;
	}

	/** Nombre para los mensajes: "creativo", "nether creativo" o "survival". */
	public String displayName() {
		ServerToolsConfig.Creative config = ServerToolsConfig.get().creative;
		return switch (this) {
			case SURVIVAL -> "survival";
			case CREATIVE -> config.overworldName;
			case CREATIVE_NETHER -> config.netherName;
		};
	}

	/** Posición a la que se va la primera vez, cuando no hay ninguna guardada. */
	public SavedLocation defaultLocation() {
		ServerToolsConfig.Creative config = ServerToolsConfig.get().creative;
		return switch (this) {
			case SURVIVAL -> config.defaultSurvival.toSavedLocation();
			case CREATIVE -> config.defaultCreative.toSavedLocation();
			case CREATIVE_NETHER -> config.defaultCreativeNether.toSavedLocation();
		};
	}
}
