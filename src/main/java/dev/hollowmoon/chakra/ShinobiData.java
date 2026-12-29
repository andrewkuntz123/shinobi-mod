package dev.hollowmoon.chakra;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hollowmoon.HollowMoon;
import dev.hollowmoon.clan.Clan;
import dev.hollowmoon.jutsu.Jutsu;
import dev.hollowmoon.progression.Rank;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;

/** Everything the mod remembers about a player. Immutable: change it by storing a new copy. */
public record ShinobiData(float chakra, int xp, Clan clan, Map<String, Integer> mastery, String contract) {
	public static final ShinobiData NEW = new ShinobiData(100, 0, Clan.NONE, Map.of(), "");
	public static final Codec<ShinobiData> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.FLOAT.optionalFieldOf("chakra", 100.0F).forGetter(ShinobiData::chakra),
		Codec.INT.optionalFieldOf("xp", 0).forGetter(ShinobiData::xp),
		Clan.CODEC.optionalFieldOf("clan", Clan.NONE).forGetter(ShinobiData::clan),
		Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("mastery", Map.of()).forGetter(ShinobiData::mastery),
		Codec.STRING.optionalFieldOf("contract", "").forGetter(ShinobiData::contract)
	).apply(i, ShinobiData::new));

	public static final AttachmentType<ShinobiData> TYPE = AttachmentRegistry.create(HollowMoon.id("shinobi"), b -> b
		.persistent(CODEC).copyOnDeath().initializer(() -> NEW)
		.syncWith(ByteBufCodecs.fromCodecWithRegistries(CODEC), AttachmentSyncPredicate.targetOnly()));

	public static void init() {
	}

	public static ShinobiData of(Player player) {
		return player.getAttachedOrElse(TYPE, NEW);
	}

	public void save(Player player) {
		player.setAttached(TYPE, this);
	}

	public Rank rank() {
		return Rank.forXp(xp);
	}

	public float maxChakra() {
		return 100 + 45 * rank().ordinal();
	}

	public int masteryOf(String jutsu) {
		return mastery.getOrDefault(jutsu, 0);
	}

	/** Whether a technique may be cast: by rank, or because it was taught by command. */
	public boolean knows(Jutsu jutsu) {
		return !jutsu.earned() && rank().atLeast(jutsu.rank()) || masteryOf(taught(jutsu)) > 0;
	}

	public static String taught(Jutsu jutsu) {
		return "taught_" + jutsu.id();
	}

	/** What a technique costs this player. One learned early may take everything they have, but never more. */
	public float costOf(Jutsu jutsu) {
		return Math.min(jutsu.cost(), maxChakra());
	}

	/** Sets a remembered number outright. */
	public ShinobiData with(String key, int value) {
		Map<String, Integer> next = new HashMap<>(mastery);
		if (value == 0) {
			next.remove(key);
		} else {
			next.put(key, value);
		}
		return new ShinobiData(chakra, xp, clan, Map.copyOf(next), contract);
	}

	public ShinobiData withChakra(float value) {
		return new ShinobiData(Math.clamp(value, 0.0F, maxChakra()), xp, clan, mastery, contract);
	}

	public ShinobiData withXp(int value) {
		return new ShinobiData(chakra, Math.max(0, value), clan, mastery, contract);
	}

	public ShinobiData withClan(Clan value) {
		return new ShinobiData(chakra, xp, value, mastery, contract);
	}

	/** The beast this player has signed with, or an empty string. */
	public ShinobiData withContract(String value) {
		return new ShinobiData(chakra, xp, clan, mastery, value);
	}

	public ShinobiData practised(String jutsu) {
		return practised(jutsu, 1);
	}

	public ShinobiData practised(String jutsu, int amount) {
		Map<String, Integer> next = new HashMap<>(mastery);
		next.merge(jutsu, amount, Integer::sum);
		return new ShinobiData(chakra, xp, clan, Map.copyOf(next), contract);
	}
}
