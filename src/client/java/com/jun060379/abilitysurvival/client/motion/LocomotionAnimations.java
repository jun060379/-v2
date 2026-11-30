package com.jun060379.abilitysurvival.client.motion;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.client.CombatState;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.jetbrains.annotations.NotNull;

/**
 * 기본 이동 모션 (대기·걷기·달리기·웅크리기·전투 자세·멈춤·방향 전환).
 * 모션 데이터는 player_animations/locomotion.json (tools/gen_locomotion.py) 을 MotionClips가 직접 읽는다.
 * PAL의 재생 기능(컨트롤러)을 쓰지 않고, 이 레이어가 매 프레임 뼈 값을 직접 계산해 넣는다
 * (예전 ProceduralLocomotion과 같은 방식 — 게임에서 화면에 나오는 것 확인된 방식).
 * 모션이 바뀔 때는 이전 모션과 짧게 섞는다. 걷기·달리기는 실제 이동 속도에 맞춰 재생 속도를 조절한다.
 * 수영·겉날개·탈것·잠·아이템 사용 중에는 끄고 원래 움직임에 맡긴다.
 * 스킬·평타 레이어(우선순위 1500)가 이것(1000)보다 위에 덮인다.
 */
public final class LocomotionAnimations {
	public static final Identifier LAYER = AbilitySurvival.id("locomotion");
	private static final int FADE_TICKS = 4;
	private static final double WALK_REF = 0.216;
	private static final double RUN_REF = 0.28;
	private static final double CROUCH_REF = 0.065;
	private static final int STOP_TICKS = 11;
	private static final int TURN_TICKS = 8;

	/** 플레이어 한 명의 이동 모션 레이어 */
	private static final class Layer implements IAnimation {
		String current;
		float time, prevTime;
		String previous;
		float previousTime;
		/** 섞기 진행 (0 → 1) */
		float blend = 1, prevBlend = 1;
		float speed = 1;
		float partial;

		int oneShotUntil = -1;
		int runTicks;
		double runDirX, runDirZ;
		int lastFastTick = -1000;
		double prevSpeed;

		void play(String name, float playSpeed) {
			speed = playSpeed;
			if (name.equals(current)) {
				return;
			}
			if (current != null) {
				previous = current;
				previousTime = time;
				blend = prevBlend = 0;
			} else {
				previous = null;
				blend = prevBlend = 1;
			}
			current = name;
			time = prevTime = 0;
		}

		void stop() {
			current = null;
			previous = null;
		}

		void advance() {
			prevTime = time;
			time += speed / 20f;
			prevBlend = blend;
			blend = Math.min(1f, blend + 1f / FADE_TICKS);
		}

		@Override
		public boolean isActive() {
			return current != null && MotionClips.get(current) != null;
		}

		@Override
		public void tick(AnimationData state) {
		}

		@Override
		public void setupAnim(AnimationData state) {
			partial = state.getPartialTick();
			if (DEBUG_SETUP++ < 3) {
				AbilitySurvival.LOGGER.info("[이동 확인] setupAnim 호출됨 current={}", current);
			}
		}

		/** 한 클립에서 뼈 하나의 값을 out[회전xyz, 위치xyz, 굽힘]에 덮어씀. 그 뼈가 없으면 false */
		private static boolean sample(MotionClips.Clip clip, float t, String bone, float[] out) {
			MotionClips.BoneTracks tracks = clip.bones().get(bone);
			if (tracks == null) {
				return false;
			}
			float ct = clip.wrap(t);
			float[] v = new float[3];
			if (tracks.rotation() != null) {
				tracks.rotation().sample(ct, v);
				out[0] = v[0];
				out[1] = v[1];
				out[2] = v[2];
			}
			if (tracks.position() != null) {
				tracks.position().sample(ct, v);
				out[3] = v[0];
				out[4] = v[1];
				out[5] = v[2];
			}
			if (tracks.bend() != null) {
				tracks.bend().sample(ct, v);
				out[6] = v[0];
			}
			return true;
		}

		@Override
		@SuppressWarnings("removal")
		public void get3DTransform(@NotNull PlayerAnimBone bone) {
			boolean dbg = DEBUG_CALLS++ < 14;
			if (dbg) {
				AbilitySurvival.LOGGER.info("[이동 확인] get3DTransform 호출 bone={} 들어온 회전={}", bone.getName(), bone.rotation);
			}
			MotionClips.Clip clip = MotionClips.get(current);
			if (clip == null) {
				return;
			}
			float[] base = {bone.rotation.x, bone.rotation.y, bone.rotation.z, bone.position.x, bone.position.y,
					bone.position.z, bone.bend};
			float t = prevTime + (time - prevTime) * partial;
			float[] cur = base.clone();
			boolean has = sample(clip, t, bone.getName(), cur);
			float w = prevBlend + (blend - prevBlend) * partial;
			MotionClips.Clip prevClip = previous == null ? null : MotionClips.get(previous);
			float[] old = base.clone();
			boolean hasOld = w < 1 && prevClip != null && sample(prevClip, previousTime, bone.getName(), old);
			if (!has && !hasOld) {
				return;
			}
			float[] out = new float[7];
			for (int i = 0; i < 7; i++) {
				float from = hasOld ? old[i] : base[i];
				float to = has ? cur[i] : base[i];
				out[i] = w >= 1 ? to : from + (to - from) * w;
			}
			bone.rotation.set(out[0], out[1], out[2]);
			bone.position.set(out[3], out[4], out[5]);
			bone.bend = out[6];
			if (dbg) {
				AbilitySurvival.LOGGER.info("[이동 확인]   → 넣은 회전={} 위치={} 굽힘={} (w={}, has={})", bone.rotation, bone.position, out[6], w, has);
			}
		}
	}

	private static final Map<Avatar, Layer> LAYERS = new WeakHashMap<>();
	static int DEBUG_CALLS, DEBUG_SETUP;

	private LocomotionAnimations() {
	}

	public static void init() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1000, player -> {
			Layer layer = new Layer();
			AbilitySurvival.LOGGER.info("[이동 확인] 레이어 생성: 플레이어 객체={} 종류={} 레이어={}",
					System.identityHashCode(player), player.getClass().getSimpleName(), System.identityHashCode(layer));
			LAYERS.put(player, layer);
			return layer;
		});
	}

	private static String choose(AbstractClientPlayer p, double speed, String current) {
		if (p.isSwimming() || p.isFallFlying() || p.isPassenger() || p.isSleeping() || p.isUsingItem()) {
			return null;
		}
		if (!p.onGround() && current != null) {
			return current;
		}
		boolean moving = speed > 0.02;
		if (p.isCrouching()) {
			return moving ? "loco_crouch_walk" : "loco_crouch_idle";
		}
		boolean combat = CombatState.inCombat(p);
		if (!moving) {
			return combat ? "loco_guard_idle" : "loco_idle";
		}
		if (p.isSprinting() || speed > 0.25) {
			return "loco_run";
		}
		return combat ? "loco_guard_walk" : "loco_walk";
	}

	private static float playSpeed(String anim, double speed) {
		double ref = switch (anim) {
			case "loco_walk" -> WALK_REF;
			case "loco_run" -> RUN_REF;
			case "loco_crouch_walk" -> CROUCH_REF;
			case "loco_guard_walk" -> WALK_REF * 0.8;
			default -> 0;
		};
		if (ref == 0) {
			return 1f;
		}
		return (float) Math.max(0.5, Math.min(1.6, speed / ref));
	}

	/** 확인용: 월드에 들어가고 3초 뒤 채팅창에 상태를 한 번 띄움 */
	private static int joinTicks = -1;

	private static void report(Minecraft mc) {
		Layer me = LAYERS.get(mc.player);
		String msg = "[이동 모션 확인] 파일: " + MotionClips.status + " | 레이어: "
				+ (me == null ? "내 캐릭터에 안 붙음" : "붙음, 지금 " + (me.current == null ? "없음" : me.current)
						+ (me.isActive() ? " (켜짐)" : " (꺼짐)"))
				+ " | 등록된 레이어 수: " + LAYERS.size();
		mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal(msg));
		// PAL 목록에 실제로 든 레이어와 내 레이어가 같은 객체인지
		var byId = com.zigythebird.playeranim.api.PlayerAnimationAccess.getPlayerAnimationLayer(mc.player, LAYER);
		AbilitySurvival.LOGGER.info("[이동 확인] 내 레이어={} / PAL id로 찾은 레이어={} / 같음={}",
				System.identityHashCode(me), System.identityHashCode(byId), me == byId);
		var mgr = com.zigythebird.playeranim.api.PlayerAnimationAccess.getPlayerAnimManager(mc.player);
		for (var pair : mgr.getLayers()) {
			AbilitySurvival.LOGGER.info("[이동 확인] PAL 목록: 우선순위={} 종류={} 객체={} 켜짐={}", pair.left(),
					pair.right().getClass().getSimpleName(), System.identityHashCode(pair.right()), pair.right().isActive());
		}
		AbilitySurvival.LOGGER.info("[이동 확인] 관리자 켜짐={} / 내 플레이어 객체={}", mgr.isActive(), System.identityHashCode(mc.player));
	}

	public static void clientTick(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			joinTicks = -1;
			return;
		}
		if (joinTicks >= 0 && ++joinTicks == 60) {
			report(mc);
		}
		if (joinTicks < 0) {
			joinTicks = 0;
		}
		for (var p : mc.level.players()) {
			Layer s = LAYERS.get(p);
			if (s == null) {
				continue;
			}
			s.advance();
			int now = p.tickCount;
			double dx = p.getX() - p.xo;
			double dz = p.getZ() - p.zo;
			double speed = Math.sqrt(dx * dx + dz * dz);
			double prevSpeed = s.prevSpeed;
			s.prevSpeed = speed;
			String next = choose(p, speed, s.current);
			if (next == null) {
				s.stop();
				s.oneShotUntil = -1;
				s.runTicks = 0;
				continue;
			}
			boolean grounded = p.onGround() && !p.isCrouching();
			// 방향 전환: 최근까지 빠르게 달리던 방향과 반대쪽으로 다시 가속
			if (grounded && speed > 0.1 && now - s.lastFastTick <= 8 && !"loco_turn".equals(s.current)) {
				double dot = (dx * s.runDirX + dz * s.runDirZ) / speed;
				if (dot < -0.3) {
					s.play("loco_turn", 1f);
					s.oneShotUntil = now + TURN_TICKS;
					s.lastFastTick = -1000;
					s.runTicks = 0;
					continue;
				}
			}
			if (speed > 0.18) {
				s.runDirX = dx / speed;
				s.runDirZ = dz / speed;
				s.lastFastTick = now;
			}
			// 달리다 멈춤: 충분히 달리다가 속도가 확 떨어짐
			if ("loco_run".equals(s.current) && s.runTicks >= 6 && grounded && speed < 0.16) {
				s.play("loco_stop", 1f);
				s.oneShotUntil = now + STOP_TICKS;
				s.runTicks = 0;
				continue;
			}
			s.runTicks = "loco_run".equals(next) ? s.runTicks + 1 : 0;
			// 한 번 재생 동작 중: 끝날 때까지 유지 (멈춤 중에 다시 가속하면 바로 넘어감)
			if (now < s.oneShotUntil) {
				boolean resumed = "loco_stop".equals(s.current) && speed > 0.08 && speed > prevSpeed + 0.01;
				if (!resumed) {
					continue;
				}
				s.oneShotUntil = -1;
			}
			s.play(next, playSpeed(next, speed));
		}
	}
}
