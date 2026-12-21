package me.server.servertools.portal;

import me.server.servertools.config.ServerToolsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.Portal;

/**
 * Bloquea los portales (Nether, End y End gateways) en las dimensiones de portal_lock.blocked_dimensions.
 * En las de portal_lock.allow_nether_portals se dejan pasar los del Nether.
 */
public final class PortalLock {
	private PortalLock() {
	}

	public static boolean isBlocked(Entity entity, Portal portal) {
		ServerToolsConfig.PortalLock config = ServerToolsConfig.get().portalLock;
		String dimension = entity.level().dimension().identifier().toString();

		if (!config.isBlocked(dimension)) return false;
		if (portal instanceof NetherPortalBlock && config.isNetherPortalAllowed(dimension)) return false;

		// El aviso se manda como mucho una vez por segundo mientras el jugador está dentro del portal.
		if (entity instanceof ServerPlayer player && config.message != null && !config.message.isEmpty() && entity.tickCount % 20 == 0) {
			player.sendOverlayMessage(Component.literal(config.message).withStyle(ChatFormatting.RED));
		}
		return true;
	}
}
