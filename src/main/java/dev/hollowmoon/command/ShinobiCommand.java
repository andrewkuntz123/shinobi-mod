package dev.hollowmoon.command;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.jutsu.JutsuCaster;
import dev.hollowmoon.jutsu.JutsuRegistry;
import dev.hollowmoon.progression.Progression;
import dev.hollowmoon.progression.Rank;
import dev.hollowmoon.seal.Vessel;
import dev.hollowmoon.squad.Squad;
import dev.hollowmoon.tutorial.Lesson;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /shinobi: everything about a character that an operator may want to set. Each branch takes players at the end; without them it means you. */
public final class ShinobiCommand {
	private interface Change {
		/** Does it, and says what happened; null means nothing did. */
		String on(ServerPlayer player, CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
	}

	private ShinobiCommand() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("shinobi")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("learn").then(run(word("jutsu", JutsuNames.ALL), (player, c) -> learn(player, name(c, "jutsu"), true))))
			.then(Commands.literal("forget").then(run(word("jutsu", JutsuNames.ALL), (player, c) -> learn(player, name(c, "jutsu"), false))))
			.then(Commands.literal("mastery").then(word("jutsu", JutsuNames.ALL).then(run(Commands.argument("amount", IntegerArgument.integer(0, 100)),
				(player, c) -> master(player, name(c, "jutsu"), IntegerArgument.getInteger(c, "amount"))))))
			.then(Commands.literal("rank")
				.then(run(Commands.literal("up"), (player, c) -> rank(player, Rank.values()[Math.min(Rank.values().length - 1, ShinobiData.of(player).rank().ordinal() + 1)])))
				.then(run(Commands.literal("down"), (player, c) -> rank(player, Rank.values()[Math.max(0, ShinobiData.of(player).rank().ordinal() - 1)])))
				.then(Commands.literal("set").then(run(word("rank", names(Rank.values())), (player, c) -> {
					Rank wanted = find(Rank.values(), name(c, "rank"));
					return wanted == null ? null : rank(player, wanted);
				}))))
			.then(Commands.literal("renown").then(run(Commands.argument("amount", IntegerArgument.integer(1, 100000)), (player, c) -> {
				Progression.award(player, IntegerArgument.getInteger(c, "amount"));
				return "now has " + ShinobiData.of(player).xp() + " renown";
			})))
			.then(run(Commands.literal("chakra"), (player, c) -> {
				ShinobiData data = ShinobiData.of(player);
				data.withChakra(data.maxChakra()).save(player);
				JutsuCaster.clearCooldowns(player);
				return "has full chakra, and every technique is ready";
			}))
			.then(Commands.literal("clan").then(run(word("clan", Stream.of(Clan.values()).map(clan -> clan.name().toLowerCase(Locale.ROOT)).toList()), (player, c) -> {
				Clan clan = find(Clan.values(), name(c, "clan"));
				if (clan == null) {
					return null;
				}
				ShinobiData.of(player).withClan(clan).save(player);
				return clan == Clan.NONE ? "has no clan, and can choose one again" : "now belongs to the " + clan.title;
			})))
			.then(Commands.literal("beast").then(run(word("beast", List.of("gate_pangolin", "lantern_moth", "none")), (player, c) -> {
				String beast = name(c, "beast");
				if (!List.of("gate_pangolin", "lantern_moth", "none").contains(beast)) {
					return null;
				}
				ShinobiData.of(player).withContract(beast.equals("none") ? "" : beast).save(player);
				return beast.equals("none") ? "has no contract" : "has signed with the " + beast.replace('_', ' ');
			})))
			.then(Commands.literal("owl")
				.then(run(Commands.literal("seal"), (player, c) -> Vessel.bind(player) ? "carries Nagihane now" : null))
				.then(run(Commands.literal("crack"), (player, c) -> {
					Vessel.press(player, 100);
					return Vessel.bound(player) ? "has a cracked seal, ready to open" : null;
				}))
				.then(run(Commands.literal("remove"), (player, c) -> {
					Vessel.fold(player);
					ShinobiData.of(player).with(Vessel.KEY, 0).save(player);
					return "is free of the owl";
				})))
			.then(Commands.literal("squad")
				.then(run(Commands.literal("join"), (player, c) -> {
					ShinobiData.of(player).with(Squad.KEY, 1).save(player);
					return "leads Suzu and Jiro";
				}))
				.then(run(Commands.literal("leave"), (player, c) -> {
					Squad.disband(player);
					return "has no squad";
				})))
			.then(Commands.literal("lessons")
				.then(run(Commands.literal("restart"), (player, c) -> lessons(player, 0)))
				.then(run(Commands.literal("finish"), (player, c) -> lessons(player, 1))))
			.then(run(Commands.literal("show"), (player, c) -> {
				ShinobiData data = ShinobiData.of(player);
				long known = JutsuRegistry.all().stream().filter(data::knows).count();
				return "is a " + data.rank().title + " with " + data.xp() + " renown, clan " + data.clan().title + ", " + known + " of " + JutsuRegistry.all().size() + " techniques";
			}))));
	}

	/** Techniques by id, plus "all". Read when asked, because they are registered after commands are described. */
	private enum JutsuNames {
		ALL;

		List<String> list() {
			return Stream.concat(Stream.of("all"), JutsuRegistry.all().stream().map(Jutsu::id)).toList();
		}
	}

	private static List<String> names(Enum<?>[] values) {
		return Arrays.stream(values).map(value -> value.name().toLowerCase(Locale.ROOT)).toList();
	}

	private static <E extends Enum<E>> E find(E[] values, String name) {
		return Arrays.stream(values).filter(value -> value.name().equalsIgnoreCase(name)).findFirst().orElse(null);
	}

	private static ArgumentBuilder<CommandSourceStack, ?> word(String argument, JutsuNames names) {
		return suggest(argument, (server, context, builder) -> {
			names.list().stream().filter(name -> name.startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
			return builder.buildFuture();
		});
	}

	private static ArgumentBuilder<CommandSourceStack, ?> word(String argument, List<String> names) {
		return suggest(argument, (server, context, builder) -> {
			names.stream().filter(name -> name.startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
			return builder.buildFuture();
		});
	}

	private static ArgumentBuilder<CommandSourceStack, ?> suggest(String argument, ServerOnlyCustomSuggestion suggestions) {
		return Commands.argument(argument, StringArgument.word()).suggests(suggestions.toBrigadier());
	}

	private static String name(CommandContext<CommandSourceStack> context, String argument) {
		return StringArgument.getString(context, argument).toLowerCase(Locale.ROOT);
	}

	/** Ends a branch: runs for the one who typed it, or for the players named after it. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static ArgumentBuilder<CommandSourceStack, ?> run(ArgumentBuilder<CommandSourceStack, ?> node, Change change) {
		ArgumentBuilder raw = node;
		raw.executes(context -> apply((CommandContext<CommandSourceStack>) context, List.of(((CommandContext<CommandSourceStack>) context).getSource().getPlayerOrException()), change));
		raw.then(Commands.argument("players", EntityArgument.players()).executes(context -> apply(context, EntityArgument.getPlayers(context, "players"), change)));
		return raw;
	}

	private static int apply(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players, Change change) throws CommandSyntaxException {
		int done = 0;
		for (ServerPlayer player : players) {
			String result = change.on(player, context);
			if (result == null) {
				context.getSource().sendFailure(Component.literal("Nothing changed for " + player.getName().getString() + ". Check the name you typed."));
			} else {
				context.getSource().sendSuccess(() -> Component.literal(player.getName().getString() + " " + result + "."), true);
				done++;
			}
		}
		return done;
	}

	private static String learn(ServerPlayer player, String id, boolean learn) {
		if (id.equals("all")) {
			ShinobiData data = ShinobiData.of(player);
			for (Jutsu jutsu : JutsuRegistry.all()) {
				data = data.with(ShinobiData.taught(jutsu), learn ? 1 : 0);
			}
			data.save(player);
			return learn ? "knows every technique" : "knows only the techniques of their rank";
		}
		Jutsu jutsu = JutsuRegistry.all().stream().filter(each -> each.id().equals(id)).findFirst().orElse(null);
		if (jutsu == null) {
			return null;
		}
		ShinobiData.of(player).with(ShinobiData.taught(jutsu), learn ? 1 : 0).save(player);
		if (learn) {
			return "has learned " + jutsu.title();
		}
		return ShinobiData.of(player).knows(jutsu) ? "still knows " + jutsu.title() + " from their rank" : "has forgotten " + jutsu.title();
	}

	private static String master(ServerPlayer player, String id, int amount) {
		ShinobiData data = ShinobiData.of(player);
		List<Jutsu> wanted = JutsuRegistry.all().stream().filter(jutsu -> id.equals("all") || jutsu.id().equals(id)).toList();
		if (wanted.isEmpty()) {
			return null;
		}
		for (Jutsu jutsu : wanted) {
			data = data.with(jutsu.id(), amount);
		}
		data.save(player);
		return "has " + amount + " mastery in " + (id.equals("all") ? "every technique" : wanted.getFirst().title());
	}

	private static String rank(ServerPlayer player, Rank rank) {
		ShinobiData data = ShinobiData.of(player).withXp(rank.xpNeeded);
		data.withChakra(data.maxChakra()).save(player);
		return "is now a " + rank.title;
	}

	private static String lessons(ServerPlayer player, int learned) {
		ShinobiData data = ShinobiData.of(player);
		for (Lesson lesson : Lesson.values()) {
			data = data.with(lesson.key(), learned);
		}
		data.save(player);
		return learned == 0 ? "starts the lessons again" : "has finished every lesson";
	}
}
