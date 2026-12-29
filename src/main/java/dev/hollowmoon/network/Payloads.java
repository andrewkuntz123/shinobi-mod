package dev.hollowmoon.network;

import dev.hollowmoon.HollowMoon;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class Payloads {
	private Payloads() {
	}

	/** Client asks to cast. The server decides whether it happens. */
	public record Cast(String jutsu) implements CustomPacketPayload {
		public static final Type<Cast> TYPE = new Type<>(HollowMoon.id("cast"));
		static final StreamCodec<RegistryFriendlyByteBuf, Cast> CODEC =
			StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Cast::jutsu, Cast::new);

		@Override
		public Type<Cast> type() {
			return TYPE;
		}
	}

	public record Dash(boolean backward) implements CustomPacketPayload {
		public static final Type<Dash> TYPE = new Type<>(HollowMoon.id("dash"));
		static final StreamCodec<RegistryFriendlyByteBuf, Dash> CODEC =
			StreamCodec.composite(ByteBufCodecs.BOOL, Dash::backward, Dash::new);

		@Override
		public Type<Dash> type() {
			return TYPE;
		}
	}

	/** Guard key pressed or released. */
	public record Guard(boolean held) implements CustomPacketPayload {
		public static final Type<Guard> TYPE = new Type<>(HollowMoon.id("guard"));
		static final StreamCodec<RegistryFriendlyByteBuf, Guard> CODEC =
			StreamCodec.composite(ByteBufCodecs.BOOL, Guard::held, Guard::new);

		@Override
		public Type<Guard> type() {
			return TYPE;
		}
	}

	/** A choice made in the scroll menu: clan, mission, abandon or bloodline. */
	public record Choose(String kind, String id) implements CustomPacketPayload {
		public static final Type<Choose> TYPE = new Type<>(HollowMoon.id("choose"));
		static final StreamCodec<RegistryFriendlyByteBuf, Choose> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(16), Choose::kind, ByteBufCodecs.stringUtf8(64), Choose::id, Choose::new);

		@Override
		public Type<Choose> type() {
			return TYPE;
		}
	}

	/** Opens a conversation on the client. */
	public record Talk(String role, int line) implements CustomPacketPayload {
		public static final Type<Talk> TYPE = new Type<>(HollowMoon.id("talk"));
		static final StreamCodec<RegistryFriendlyByteBuf, Talk> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(32), Talk::role, ByteBufCodecs.VAR_INT, Talk::line, Talk::new);

		@Override
		public Type<Talk> type() {
			return TYPE;
		}
	}

	public record Effect(String effect, Vec3 origin, Vec3 aim, long seed) implements CustomPacketPayload {
		public static final Type<Effect> TYPE = new Type<>(HollowMoon.id("effect"));
		static final StreamCodec<RegistryFriendlyByteBuf, Effect> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64), Effect::effect, Vec3.STREAM_CODEC, Effect::origin,
			Vec3.STREAM_CODEC, Effect::aim, ByteBufCodecs.LONG, Effect::seed, Effect::new);

		@Override
		public Type<Effect> type() {
			return TYPE;
		}
	}

	public record Cooldown(String jutsu, int ticks) implements CustomPacketPayload {
		public static final Type<Cooldown> TYPE = new Type<>(HollowMoon.id("cooldown"));
		static final StreamCodec<RegistryFriendlyByteBuf, Cooldown> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64), Cooldown::jutsu, ByteBufCodecs.VAR_INT, Cooldown::ticks, Cooldown::new);

		@Override
		public Type<Cooldown> type() {
			return TYPE;
		}
	}

	/** Someone nearby starts weaving signs. Zero ticks means they stopped. */
	public record Weave(int entity, String jutsu, int ticks) implements CustomPacketPayload {
		public static final Type<Weave> TYPE = new Type<>(HollowMoon.id("weave"));
		static final StreamCodec<RegistryFriendlyByteBuf, Weave> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Weave::entity, ByteBufCodecs.stringUtf8(64), Weave::jutsu, ByteBufCodecs.VAR_INT, Weave::ticks, Weave::new);

		@Override
		public Type<Weave> type() {
			return TYPE;
		}
	}

	/** Which phase someone's open eyes show, from 1 to 4. Zero means closed. */
	public record Eyes(int entity, int phase) implements CustomPacketPayload {
		public static final Type<Eyes> TYPE = new Type<>(HollowMoon.id("eyes"));
		static final StreamCodec<RegistryFriendlyByteBuf, Eyes> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Eyes::entity, ByteBufCodecs.VAR_INT, Eyes::phase, Eyes::new);

		@Override
		public Type<Eyes> type() {
			return TYPE;
		}
	}

	/** Sent every tick to a player in a clash. Balance is 1 when they are winning; zero ticks means it is over. */
	public record ClashState(float balance, int ticks) implements CustomPacketPayload {
		public static final Type<ClashState> TYPE = new Type<>(HollowMoon.id("clash"));
		static final StreamCodec<RegistryFriendlyByteBuf, ClashState> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, ClashState::balance, ByteBufCodecs.VAR_INT, ClashState::ticks, ClashState::new);

		@Override
		public Type<ClashState> type() {
			return TYPE;
		}
	}

	/** A boss makes its entrance. */
	public record Intro(String title, String line, int color) implements CustomPacketPayload {
		public static final Type<Intro> TYPE = new Type<>(HollowMoon.id("intro"));
		static final StreamCodec<RegistryFriendlyByteBuf, Intro> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64), Intro::title, ByteBufCodecs.stringUtf8(128), Intro::line, ByteBufCodecs.INT, Intro::color, Intro::new);

		@Override
		public Type<Intro> type() {
			return TYPE;
		}
	}

	/** The player's feet found a wall or a branch, or left it. The server checks and takes the chakra. */
	public record Step(int mode) implements CustomPacketPayload {
		public static final Type<Step> TYPE = new Type<>(HollowMoon.id("step"));
		static final StreamCodec<RegistryFriendlyByteBuf, Step> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Step::mode, Step::new);

		@Override
		public Type<Step> type() {
			return TYPE;
		}
	}

	/** Someone nearby is running on a wall. Zero means they let go. */
	public record Striding(int entity, int mode) implements CustomPacketPayload {
		public static final Type<Striding> TYPE = new Type<>(HollowMoon.id("striding"));
		static final StreamCodec<RegistryFriendlyByteBuf, Striding> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Striding::entity, ByteBufCodecs.VAR_INT, Striding::mode, Striding::new);

		@Override
		public Type<Striding> type() {
			return TYPE;
		}
	}

	/** How much of the sealed owl shows in someone. */
	public record Owl(int entity, int stage, float leak, float grip, boolean wild) implements CustomPacketPayload {
		public static final Type<Owl> TYPE = new Type<>(HollowMoon.id("owl"));
		static final StreamCodec<RegistryFriendlyByteBuf, Owl> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Owl::entity, ByteBufCodecs.VAR_INT, Owl::stage, ByteBufCodecs.FLOAT, Owl::leak, ByteBufCodecs.FLOAT, Owl::grip, ByteBufCodecs.BOOL, Owl::wild, Owl::new);

		@Override
		public Type<Owl> type() {
			return TYPE;
		}
	}

	/** How far the rebuilding has come, and the count for each of its two tasks. */
	public record Village(int stage, int first, int second) implements CustomPacketPayload {
		public static final Type<Village> TYPE = new Type<>(HollowMoon.id("village"));
		static final StreamCodec<RegistryFriendlyByteBuf, Village> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Village::stage, ByteBufCodecs.VAR_INT, Village::first, ByteBufCodecs.VAR_INT, Village::second, Village::new);

		@Override
		public Type<Village> type() {
			return TYPE;
		}
	}

	/** Where the cutscene is: -2 to get ready behind a black screen, 0 and up for the tick it is on, -1 when it is over. */
	public record Scene(int tick, Vec3 center) implements CustomPacketPayload {
		public static final Type<Scene> TYPE = new Type<>(HollowMoon.id("scene"));
		static final StreamCodec<RegistryFriendlyByteBuf, Scene> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Scene::tick, Vec3.STREAM_CODEC, Scene::center, Scene::new);

		@Override
		public Type<Scene> type() {
			return TYPE;
		}
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Village.TYPE, Village.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Scene.TYPE, Scene.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Step.TYPE, Step.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Striding.TYPE, Striding.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Owl.TYPE, Owl.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Weave.TYPE, Weave.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Eyes.TYPE, Eyes.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ClashState.TYPE, ClashState.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Intro.TYPE, Intro.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Cast.TYPE, Cast.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Dash.TYPE, Dash.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Guard.TYPE, Guard.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Choose.TYPE, Choose.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Talk.TYPE, Talk.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Effect.TYPE, Effect.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Cooldown.TYPE, Cooldown.CODEC);
	}

	public static void broadcast(ServerLevel level, String effect, Vec3 origin, Vec3 aim) {
		broadcast(level, effect, origin, aim, level.getRandom().nextLong());
	}

	public static void broadcast(ServerLevel level, String effect, Vec3 origin, Vec3 aim, long seed) {
		broadcast(level, effect, origin, aim, seed, 160);
	}

	/** Sends an effect to everyone within a distance of it. */
	public static void broadcast(ServerLevel level, String effect, Vec3 origin, Vec3 aim, long seed, double reach) {
		Effect payload = new Effect(effect, origin, aim, seed);
		PlayerLookup.around(level, origin, reach).forEach(player -> send(player, payload));
	}

	/** Sends to the player and to everyone who can see them. */
	public static void toWatchers(ServerPlayer about, CustomPacketPayload payload) {
		send(about, payload);
		PlayerLookup.tracking(about).stream().filter(player -> player != about).forEach(player -> send(player, payload));
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}
}
