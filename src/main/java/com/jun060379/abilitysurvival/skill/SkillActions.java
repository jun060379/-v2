package com.jun060379.abilitysurvival.skill;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.core.SkillAction;
import com.jun060379.abilitysurvival.net.PlayAnimationPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 스킬 시간표의 동작 부품들. JSON의 "type"으로 고른다.
 *
 * dash        : distance, up
 * area_damage : radius, angle(도, 360=원형), damage, knockback, forward(중심을 앞으로 얼마나 옮길지)
 * particle    : id(바닐라 파티클), count, spread, forward, y
 * sound       : id, volume, pitch
 * animation   : id  (assets/<ns>/player_animations/<이름>.json)
 */
public final class SkillActions {
	private SkillActions() {
	}

	public static void run(ServerPlayer player, SkillAction a) {
		try {
			switch (a.type()) {
				case "dash" -> dash(player, a);
				case "area_damage" -> areaDamage(player, a);
				case "particle" -> particle(player, a);
				case "sound" -> sound(player, a);
				case "animation" -> animation(player, a);
				default -> AbilitySurvival.LOGGER.warn("모르는 스킬 동작: {}", a.type());
			}
		} catch (Exception e) {
			AbilitySurvival.LOGGER.error("스킬 동작 실패 {}: {}", a.type(), e.toString());
		}
	}

	private static Vec3 flatLook(ServerPlayer player) {
		Vec3 look = player.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z);
		return flat.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : flat.normalize();
	}

	private static void dash(ServerPlayer player, SkillAction a) {
		double distance = a.num("distance", 2.0);
		double up = a.num("up", 0.1);
		Vec3 dir = flatLook(player);
		// 마찰을 감안한 대략적인 속도. 정확한 거리는 수치로 다듬는다.
		double speed = distance * 0.35;
		player.setDeltaMovement(dir.x * speed, up, dir.z * speed);
		player.hurtMarked = true;
	}

	private static void areaDamage(ServerPlayer player, SkillAction a) {
		ServerLevel level = (ServerLevel) player.level();
		double radius = a.num("radius", 3.0);
		double angle = a.num("angle", 360.0);
		float damage = (float) a.num("damage", 4.0);
		double knockback = a.num("knockback", 0.4);
		Vec3 dir = flatLook(player);
		Vec3 center = player.position().add(dir.scale(a.num("forward", 0.0)));
		double cosHalf = Math.cos(Math.toRadians(angle / 2.0));
		AABB box = new AABB(center, center).inflate(radius, 2.0, radius);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
			Vec3 to = target.position().subtract(center);
			Vec3 toFlat = new Vec3(to.x, 0, to.z);
			if (toFlat.length() > radius) {
				continue;
			}
			if (angle < 360.0 && toFlat.lengthSqr() > 1.0E-4 && toFlat.normalize().dot(dir) < cosHalf) {
				continue;
			}
			target.hurtServer(level, level.damageSources().playerAttack(player), damage);
			if (knockback > 0) {
				Vec3 push = toFlat.lengthSqr() > 1.0E-4 ? toFlat.normalize() : dir;
				target.knockback(knockback, -push.x, -push.z);
			}
		}
	}

	private static void particle(ServerPlayer player, SkillAction a) {
		ServerLevel level = (ServerLevel) player.level();
		var type = BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.parse(a.str("id", "minecraft:sweep_attack")));
		if (!(type instanceof SimpleParticleType simple)) {
			return;
		}
		ParticleOptions options = simple;
		Vec3 pos = player.position().add(flatLook(player).scale(a.num("forward", 1.0))).add(0, a.num("y", 1.0), 0);
		double spread = a.num("spread", 0.3);
		level.sendParticles(options, pos.x, pos.y, pos.z, (int) a.num("count", 5), spread, spread, spread, a.num("speed", 0.0));
	}

	private static void sound(ServerPlayer player, SkillAction a) {
		SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(a.str("id", "minecraft:entity.player.attack.sweep")));
		if (sound == null) {
			return;
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS,
				(float) a.num("volume", 1.0), (float) a.num("pitch", 1.0));
	}

	private static void animation(ServerPlayer player, SkillAction a) {
		var payload = new PlayAnimationPayload(player.getId(), a.str("id", ""));
		ServerPlayNetworking.send(player, payload);
		for (ServerPlayer other : PlayerLookup.tracking(player)) {
			if (other != player) {
				ServerPlayNetworking.send(other, payload);
			}
		}
	}
}
