package dev.hollowmoon.entity;

import java.util.List;

/** Who a resident is: their look, what they say, and what they can do for you. */
public enum Role {
	ISHE("Warden Ishe Morrow", Service.MISSIONS, "The crack widens a finger's width each winter. I count the nights by it.",
		"You came through the gate on your own feet. That is the first test, and most fail it.",
		"It is asleep in there. I listen at the water every night. Asleep is not the same as gone."),
	TOMA("Toma Reed", Service.TECHNIQUES, "Signs are only handwriting. The moon reads them; the moon answers.",
		"Again. Slower. A fast mistake is still a mistake."),
	QUILL("Sister Quill", Service.HEAL, "Sit. Breathe. If it hurts when you laugh, stop being funny.",
		"I mend what I can. The rest I make tea for."),
	BRAM("Bram Okoro", Service.FOOD, "Black sesame broth, thick noodles, one egg. Do not ask for two eggs.",
		"Nobody ever saved the world hungry."),
	VESPER("Vesper Kane", Service.MISSIONS, "The Ashen Hand walk at night now. They used to hide.",
		"If you see glass antlers in the trees, do not run. It likes running."),
	NETTLE("Old Nettle", Service.SEAL, "Below the south plaza there is a room we do not put on maps. You did not hear it from me.",
		"I have written down every name this village ever lost. There is always another page."),
	SORREL("Captain Sorrel Vane", Service.SQUAD, "Suzu hums when she is frightened. Jiro hits things. You will learn to tell when to worry.",
		"A squad is three people agreeing not to die at the same time."),
	ODALYS("Examiner Odalys Crane", Service.EXAM, "One lantern, one minute, everyone in your way. Then three duels. Still interested?",
		"I have failed people who are statues now. Do not take it personally."),
	WEAVER("Weaver", Service.NONE, "Mind the lamps. They are older than the houses."),
	MASON("Mason", Service.NONE, "Seven tiers on that spire, and I carried stone for four."),
	GARDENER("Gardener", Service.NONE, "The blossoms open toward the shard, not the sun. Strange, isn't it?"),
	LAMPLIGHTER("Lamplighter", Service.NONE, "Two hundred lamps, one ladder. Ask me about my knees.", "If a lamp goes out, someone is thinking of you. That is what my mother said. It is mostly wind."),
	CARPENTER("Carpenter", Service.NONE, "Every door I hang, I knock on first. It is polite.", "Good beams remember the tree. Try not to upset them."),
	FISHER("Fisher", Service.NONE, "The fish in the lake glow a little. We do not eat those.", "The water comes down two falls before it is ours. It has had a longer day than you."),
	TEAKEEPER("Tea Keeper", Service.NONE, "The first cup is for the thirst, the second for the talk. There is no third cup.", "The shrine is past the arches. Leave your hurry at the first one.");

	public enum Service { NONE, MISSIONS, TECHNIQUES, HEAL, FOOD, SEAL, SQUAD, EXAM }

	public final String title;
	public final Service service;
	public final List<String> lines;

	Role(String title, Service service, String... lines) {
		this.title = title;
		this.service = service;
		this.lines = List.of(lines);
	}

	public String texture() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public static Role byName(String name) {
		for (Role role : values()) {
			if (role.name().equals(name)) {
				return role;
			}
		}
		return WEAVER;
	}
}
