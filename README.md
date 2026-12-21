# Server Tools

Mod de Fabric para el servidor (Minecraft 26.3). Sustituye al datapack `dimtp` y al mod Portal Lock.

## Comandos

Los puede usar cualquier jugador.

| Comando | Alias | Desde survival | Desde el creativo | Desde el nether creativo |
|---|---|---|---|---|
| `/creativo` | `/c` | Al último mundo creativo en el que estuviste | A survival | A survival |
| `/creativo nether` | `/c n` | Al nether creativo | Al nether creativo | Al creativo |

- Al salir de un mundo se guarda dónde estabas, y al volver apareces en ese sitio.
- La primera vez se aparece en las posiciones por defecto de la configuración.
- Para salir de survival hay que estar en el suelo (para no usarlo para salvarse de una caída).
- Entre un viaje y el siguiente hay que esperar 5 segundos.

## Bloqueo de portales

En las dimensiones de `portal_lock.blocked_dimensions` no funcionan los portales del Nether, los del End ni los End gateways, para ninguna entidad. En las de `portal_lock.allow_nether_portals` sí funcionan los del Nether.

## Configuración

`config/server-tools.json` se crea al arrancar el servidor la primera vez. Si al actualizar el mod aparecen opciones nuevas, se añaden solas con su valor por defecto.

```json
{
  "portal_lock": {
    "blocked_dimensions": ["m:creativo", "m:creativo_nether"],
    "allow_nether_portals": ["m:creativo", "m:creativo_nether"],
    "message": "Los portales están desactivados en esta dimensión"
  },
  "creative": {
    "overworld": "m:creativo",
    "nether": "m:creativo_nether",
    "default_creative": { "dimension": "m:creativo", "x": 0.5, "y": 100.0, "z": 0.5, "yaw": 0.0, "pitch": 0.0 },
    "default_creative_nether": { "dimension": "m:creativo_nether", "x": 0.5, "y": 100.0, "z": 0.5, "yaw": 0.0, "pitch": 0.0 },
    "default_survival": { "dimension": "minecraft:overworld", "x": 0.5, "y": 184.0, "z": 0.5, "yaw": 0.0, "pitch": 0.0 },
    "cooldown_ticks": 100
  }
}
```

Los cambios se aplican al reiniciar el servidor.

Las posiciones de los jugadores se guardan en `<mundo>/server-tools/player_locations.dat`.

## Compilar

Hace falta el JDK 25.

- **IntelliJ IDEA:** abre la carpeta del proyecto, espera a que Gradle termine de importar y ejecuta la tarea `build` (panel Gradle → Tasks → build → build).
- **Terminal:** `./gradlew build` (en Windows, `gradlew.bat build`).

El jar queda en `build/libs/server-tools-<versión>.jar` (el que acaba en `-sources.jar` es el código fuente, no hace falta).

Cada vez que subas cambios a GitHub, la acción de `.github/workflows/build.yml` compila el mod y deja el jar en la pestaña Actions.

## Instalar en el servidor

1. Quita `portal-lock-*.jar` de `mods/` y borra `config/portal-lock.json`. Server Tools no arranca si Portal Lock sigue instalado.
2. Desinstala el datapack `dimtp`: ejecuta `/function dimtp:uninstall`, luego `/datapack disable "file/dimtp.zip"` y borra el zip de la carpeta `datapacks` del mundo.
3. Copia el jar de Server Tools en `mods/` y reinicia.
4. Revisa `config/server-tools.json` y reinicia otra vez si cambias algo.
