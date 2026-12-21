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

### Teletransporte entre jugadores: `/ctp`

Solo se puede usar desde un mundo creativo. El destino siempre está en un mundo creativo.

| Comando | Qué hace | Quién tiene que aceptar |
|---|---|---|
| `/ctp <tú> <x y z>` | Te lleva a esas coordenadas del mundo creativo en el que estás | Nadie |
| `/ctp <tú> <jugador>` | Te lleva a donde está el jugador | El jugador |
| `/ctp <jugador> <tú>` | Trae al jugador a donde estás tú | El jugador |
| `/ctp <jugador> <x y z>` | Lleva al jugador a esas coordenadas de tu mundo creativo | El jugador |

- Las coordenadas admiten `~` (relativas a ti), como en `/tp`.
- No se puede mover a dos jugadores que no seas tú.
- La petición aparece en el chat con los botones **[Aceptar]** y **[Rechazar]**, que ejecutan `/ctpaceptar <jugador>` y `/ctprechazar <jugador>`. Sin nombre, se responde a la petición más reciente.
- Las peticiones caducan a los 60 segundos. Si se envía otra al mismo jugador, sustituye a la anterior.
- Al aceptar se vuelve a comprobar todo, y se va a donde esté el otro jugador en ese momento.
- Se puede traer a alguien que está en survival. En ese caso es como usar `/creativo`: tiene que estar en el suelo al aceptar, se guarda su posición de survival (con `/creativo` vuelve ahí) y empieza la espera de 5 segundos.

## Bloqueo de portales

En las dimensiones de `portal_lock.blocked_dimensions` no funcionan los portales del End ni los End gateways, para ninguna entidad.

## Configuración

`config/server-tools.json` se crea al arrancar el servidor la primera vez. Si al actualizar el mod aparecen opciones nuevas, se añaden solas con su valor por defecto.

```json
{
  "portal_lock": {
    "blocked_dimensions": ["m:creativo", "m:creativo_nether"],
    "message": "Los portales al end están desactivados en esta dimensión"
  },
  "creative": {
    "overworld": "m:creativo",
    "nether": "m:creativo_nether",
    "overworld_name": "creativo",
    "nether_name": "nether creativo",
    "default_creative": { "dimension": "m:creativo", "x": 0.5, "y": 100.0, "z": 0.5, "yaw": 0.0, "pitch": 0.0 },
    "default_creative_nether": { "dimension": "m:creativo_nether", "x": 0.5, "y": 100.0, "z": 0.5, "yaw": 0.0, "pitch": 0.0 },
    "default_survival": { "dimension": "minecraft:overworld", "x": 0.5, "y": 184.0, "z": 0.5, "yaw": 0.0, "pitch": 0.0 },
    "cooldown_ticks": 100
  },
  "ctp": {
    "request_timeout_seconds": 60
  }
}
```

Los cambios se aplican al reiniciar el servidor.

Las posiciones de los jugadores se guardan en `<mundo>/server-tools/player_locations.dat`.
