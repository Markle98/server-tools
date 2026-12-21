package me.server.servertools.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.server.servertools.teleport.Ctp;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;

/**
 * /ctp &lt;jugador&gt; &lt;destino&gt;, /ctp &lt;jugador&gt; &lt;x y z&gt;, /ctpaceptar [jugador] y /ctprechazar [jugador].
 * Los puede usar cualquier jugador; las comprobaciones (estar en creativo, etc.) están en {@link Ctp}.
 */
public final class CtpCommands {
	private CtpCommands() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("ctp")
				.requires(CommandSourceStack::isPlayer)
				.then(Commands.argument("jugador", EntityArgument.player())
						.then(Commands.argument("destino", EntityArgument.player())
								.executes(context -> Ctp.requestToPlayer(
										context.getSource(),
										context.getSource().getPlayerOrException(),
										EntityArgument.getPlayer(context, "jugador"),
										EntityArgument.getPlayer(context, "destino"))))
						.then(Commands.argument("posicion", Vec3Argument.vec3())
								.executes(context -> Ctp.requestToPosition(
										context.getSource(),
										context.getSource().getPlayerOrException(),
										EntityArgument.getPlayer(context, "jugador"),
										Vec3Argument.getVec3(context, "posicion"))))));

		dispatcher.register(response("ctpaceptar", true));
		dispatcher.register(response("ctprechazar", false));
	}

	/** /ctpaceptar y /ctprechazar, con o sin el nombre de quien envió la petición. */
	private static LiteralArgumentBuilder<CommandSourceStack> response(String name, boolean accept) {
		return Commands.literal(name)
				.requires(CommandSourceStack::isPlayer)
				.executes(context -> accept
						? Ctp.accept(context.getSource(), context.getSource().getPlayerOrException(), null)
						: Ctp.deny(context.getSource(), context.getSource().getPlayerOrException(), null))
				.then(Commands.argument("jugador", EntityArgument.player())
						.executes(context -> accept
								? Ctp.accept(context.getSource(), context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "jugador"))
								: Ctp.deny(context.getSource(), context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "jugador"))));
	}
}
