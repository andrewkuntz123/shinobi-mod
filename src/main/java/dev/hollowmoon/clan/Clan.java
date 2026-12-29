package dev.hollowmoon.clan;

import com.mojang.serialization.Codec;
import dev.hollowmoon.jutsu.Element;

public enum Clan {
	NONE("Clanless", null), ASAGIRI("Asagiri", Element.TIDE), KUROGANE("Kurogane", Element.STONE),
	HOSHIKAWA("Hoshikawa", Element.VOLT), YORUKAZE("Yorukaze", Element.HOLLOW),
	KAGAMORI("Kagamori", null);

	public static final Codec<Clan> CODEC = Codec.STRING.xmap(Clan::byName, Clan::name);
	public final String title;
	private final Element affinity;

	Clan(String title, Element affinity) {
		this.title = title;
		this.affinity = affinity;
	}

	public static Clan byName(String name) {
		for (Clan clan : values()) {
			if (clan.name().equalsIgnoreCase(name)) {
				return clan;
			}
		}
		return NONE;
	}

	public float powerFor(Element element) {
		return element == affinity ? 1.2F : 1.0F;
	}
}
