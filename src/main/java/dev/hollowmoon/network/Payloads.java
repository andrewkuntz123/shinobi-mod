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

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(Cast.TYPE, Cast.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Dash.TYPE, Dash.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Guard.TYPE, Guard.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Choose.TYPE, Choose.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Talk.TYPE, Talk.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Effect.TYPE, Effect.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Cooldown.TYPE, Cooldown.CODEC);
	}

	public static void broadcast(ServerLevel level, String effect, Vec3 origin, Vec3 aim) {
		Effect payload = new Effect(effect, origin, aim, level.getRandom().nextLong());
		for (ServerPlayer player : PlayerLookup.around(level, origin, 160)) {
			if (ServerPlayNetworking.canSend(player, Effect.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
