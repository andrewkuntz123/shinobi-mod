package dev.hollowmoon.clan;

import dev.hollowmoon.chakra.ShinobiData;
import dev.hollowmoon.jutsu.CastContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/** The active gift of each clan. Its strength grows with rank. */
public final class Bloodline {
	public static final String KEY = "bloodline";
	public static final float COST = 30;
	public static final int COOLDOWN = 360;

	private Bloodline() {
	}

	/** A clan is chosen once. */
	public static boolean join(ServerPlayer player, String name) {
		ShinobiData data = ShinobiData.of(player);
		Clan clan = Clan.byName(name);
		if (clan == Clan.NONE || data.clan() != Clan.NONE) {
			return false;
		}
		data.withClan(clan).save(player);
		dev.hollowmoon.tutorial.Lesson.CLAN.done(player);
		dev.hollowmoon.item.ModItems.giveStarterKit(player);
		return true;
	}

	public static void awaken(CastContext c, Clan clan, int rank) {
		ServerPlayer player = c.caster();
		int time = 160 + rank * 40;
		Vec3 aim = player.position();
		switch (clan) {
			case ASAGIRI -> {
				c.near(player.position(), 20 + rank * 6).forEach(target -> {
					target.addEffect(new MobEffectInstance(MobEffects.GLOWING, time), player);
					if (rank >= 2) {
						target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, time), player);
					}
				});
				player.addEffect(new MobEffectInstance(MobEffects.SPEED, time, 0));
			}
			case KUROGANE -> {
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, time, Math.min(2, 1 + rank / 2)));
				player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, time, 1 + rank));
			}
			case HOSHIKAWA -> {
				aim = c.aim(26 + rank * 5);
				Vec3 pull = aim.subtract(player.position());
				double speed = Math.min(2.6, 0.7 + pull.length() * 0.085);
				player.setDeltaMovement(pull.normalize().scale(speed).add(0, 0.35, 0));
				player.syncVelocity = true;
				player.resetFallDistance();
			}
			case YORUKAZE -> {
				boolean dark = c.level().getMaxLocalRawBrightness(player.blockPosition()) < 8;
				player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, dark ? time : time / 2));
				player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, time, dark ? 1 : 0));
			}
			default -> {
				return;
			}
		}
		c.show("bloodline_" + clan.name().toLowerCase(java.util.Locale.ROOT), player.position(), aim);
	}
}
