package me.server.servertools;

import me.server.servertools.command.CreativeCommands;
import me.server.servertools.command.CtpCommands;
import me.server.servertools.config.ServerToolsConfig;
import me.server.servertools.creative.CreativeTravel;
import me.server.servertools.creative.PlayerLocations;
import me.server.servertools.teleport.Ctp;
import me.server.servertools.teleport.CtpRequests;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ServerTools implements ModInitializer {
	public static final String MOD_ID = "server-tools";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ServerToolsConfig.load();

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			CreativeCommands.register(dispatcher);
			CtpCommands.register(dispatcher);
		});

		// Caducidad de las peticiones de /ctp.
		ServerTickEvents.END_SERVER_TICK.register(Ctp::tick);

		ServerLifecycleEvents.SERVER_STARTED.register(PlayerLocations::load);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PlayerLocations.unload();
			CreativeTravel.reset();
			CtpRequests.clear();
		});
	}
}
