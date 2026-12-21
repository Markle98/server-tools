package me.server.servertools.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.function.Consumer;
import me.server.servertools.creative.CreativeTravel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * /creativo y /creativo nether, con los alias /c y /c n. Los puede usar cualquier jugador.
 */
public final class CreativeCommands {
	private CreativeCommands() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(build("creativo", "nether"));
		dispatcher.register(build("c", "n"));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> build(String name, String netherName) {
		return Commands.literal(name)
				.requires(CommandSourceStack::isPlayer)
				.executes(context -> run(context.getSource(), CreativeTravel::toggleCreative))
				.then(Commands.literal(netherName)
						.executes(context -> run(context.getSource(), CreativeTravel::toggleCreativeNether)));
	}

	private static int run(CommandSourceStack source, Consumer<ServerPlayer> action) {
		ServerPlayer player = source.getPlayer();
		if (player == null) return 0;
		action.accept(player);
		return Command.SINGLE_SUCCESS;
	}
}
