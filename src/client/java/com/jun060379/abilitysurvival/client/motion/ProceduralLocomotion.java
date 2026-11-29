package com.jun060379.abilitysurvival.client.motion;

import static com.jun060379.abilitysurvival.client.motion.LocomotionTuning.get;

import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Pose;
import org.jetbrains.annotations.NotNull;

/**
 * 공용 기본 이동 모션 (서기·걷기·달리기·공중·착지). 키프레임 파일 없이 매 프레임 계산한다.
 * - 다리 박자는 실제 이동 거리로 진행 → 발이 미끄러지지 않음
 * - 속도·기울기는 부드럽게 따라가서 출발·정지에 관성이 생김 (무게감)
 * - 무릎·팔꿈치·허리 굽힘 (Bendable Cuboids 필요)
 * 평타·기술 모션은 더 높은 우선순위 레이어라 이 위에 덮인다.
 * 웅크리기·수영·탑승·겉날개·잠자기는 아직 바닐라에 맡긴다.
 */
public class ProceduralLocomotion implements IAnimation {
	/** 이 라이브러리 좌표계에서 굽힘은 음수가 정방향(무릎 뒤로, 팔꿈치 앞으로). 게임에서 확인 후 반전함 */
	private static final float BEND = -1f;
	private final Avatar player;

	// 틱 단위로 갱신되는 상태 (이전 틱 값은 보간용)
	private float phase, prevPhase;
	private float walk, prevWalk;      // 0~1 걷기 강도 (관성 적용)
	private float sprint, prevSprint;  // 0~1 달리기 강도
	private float air, prevAir;        // 0~1 공중 자세
	private float land, prevLand;      // 착지 충격 (1에서 줄어듦)
	private float accel, prevAccel;    // 가속(+)/감속(-) 기울기
	private float lastSpeed;
	private boolean wasOnGround = true;
	private int age;
	private float partial;

	public ProceduralLocomotion(Avatar player) {
		this.player = player;
	}

	private boolean vanillaHandles() {
		Pose pose = player.getPose();
		return pose == Pose.CROUCHING || pose == Pose.SWIMMING || pose == Pose.FALL_FLYING || pose == Pose.SLEEPING
				|| pose == Pose.SPIN_ATTACK || pose == Pose.DYING || player.isPassenger() || player.isInWater();
	}

	@Override
	public boolean isActive() {
		return !vanillaHandles();
	}

	@Override
	public void tick(AnimationData state) {
		prevPhase = phase;
		prevWalk = walk;
		prevSprint = sprint;
		prevAir = air;
		prevLand = land;
		prevAccel = accel;
		age++;

		double dx = player.getX() - player.xo;
		double dz = player.getZ() - player.zo;
		float speed = (float) Math.sqrt(dx * dx + dz * dz);
		boolean onGround = player.onGround();

		float walkTarget = onGround ? Mth.clamp(speed / get("walk_full_speed", 0.215f), 0f, 1f) : walk * 0.9f;
		float sprintTarget = player.isSprinting() && onGround ? 1f : 0f;
		walk = Mth.lerp(get("walk_smoothing", 0.35f), walk, walkTarget);
		sprint = Mth.lerp(get("sprint_smoothing", 0.2f), sprint, sprintTarget);
		air = Mth.lerp(get("air_smoothing", 0.3f), air, onGround ? 0f : 1f);

		// 박자: 실제 이동 거리만큼 진행
		phase += speed * get("stride_rate", 3.4f);

		// 가속·감속 기울기 (관성)
		float diff = speed - lastSpeed;
		accel = Mth.lerp(0.25f, accel, Mth.clamp(diff * get("accel_gain", 12f), -1f, 1f));
		lastSpeed = speed;

		// 착지
		if (onGround && !wasOnGround) {
			land = 1f;
		}
		land = Math.max(0f, land - get("land_recover", 0.12f));
		wasOnGround = onGround;
	}

	@Override
	public void setupAnim(AnimationData state) {
		partial = state.getPartialTick();
	}

	@Override
	public void get3DTransform(@NotNull PlayerAnimBone bone) {
		float pt = partial;
		float p = Mth.lerp(pt, prevPhase, phase);
		float a = Mth.lerp(pt, prevWalk, walk);
		float s = Mth.lerp(pt, prevSprint, sprint);
		float air = Mth.lerp(pt, prevAir, this.air);
		float land = Mth.lerp(pt, prevLand, this.land);
		float acc = Mth.lerp(pt, prevAccel, accel);
		float t = age + pt;
		float breath = Mth.sin(t * get("breath_speed", 0.07f));

		float legSwing = get("leg_swing", 0.75f) + get("leg_swing_sprint", 0.35f) * s;
		float armSwing = get("arm_swing", 0.55f) + get("arm_swing_sprint", 0.45f) * s;
		float sin = Mth.sin(p);
		float cos = Mth.cos(p);
		// 뒤로 간 다리가 앞으로 올라올 때 무릎이 접힘
		float kneeR = (1f - cos) * 0.5f;
		float kneeL = (1f + cos) * 0.5f;
		float ground = 1f - air;

		switch (bone.getName()) {
			case "torso" -> {
				float lean = get("lean_walk", 0.06f) * a + get("lean_sprint", 0.32f) * s + get("lean_accel", 0.18f) * acc
						+ get("lean_land", 0.3f) * land;
				bone.rotation.x = lean;
				bone.rotation.y = sin * get("torso_twist", 0.12f) * a;
				bone.bend = BEND * (get("torso_bend_idle", 0.03f) * (1 + breath) * (1 - a) + get("torso_bend_land", 0.35f) * land);
			}
			case "right_leg" -> {
				bone.rotation.x = ground * (sin * legSwing * a) + air * get("air_leg_r", -0.55f) - land * 0.2f;
				bone.bend = BEND * (ground * (get("knee_walk", 0.55f) + get("knee_sprint", 0.4f) * s) * kneeR * a
						+ air * get("air_knee_r", 0.9f) + land * get("knee_land", 0.8f) + get("knee_idle", 0.04f));
			}
			case "left_leg" -> {
				bone.rotation.x = ground * (-sin * legSwing * a) + air * get("air_leg_l", 0.25f) + land * 0.15f;
				bone.bend = BEND * (ground * (get("knee_walk", 0.55f) + get("knee_sprint", 0.4f) * s) * kneeL * a
						+ air * get("air_knee_l", 0.5f) + land * get("knee_land", 0.8f) + get("knee_idle", 0.04f));
			}
			case "right_arm" -> {
				bone.rotation.x = ground * (-sin * armSwing * a) + air * get("air_arm", -0.5f) + breath * 0.02f * (1 - a);
				bone.rotation.z = bone.rotation.z + air * 0.35f + 0.03f * (1 - a);
				bone.bend = BEND * (get("elbow_idle", 0.12f) + get("elbow_walk", 0.15f) * a + get("elbow_sprint", 0.75f) * s
						+ air * 0.3f);
			}
			case "left_arm" -> {
				bone.rotation.x = ground * (sin * armSwing * a) + air * get("air_arm", -0.5f) + breath * 0.02f * (1 - a);
				bone.rotation.z = bone.rotation.z - air * 0.35f - 0.03f * (1 - a);
				bone.bend = BEND * (get("elbow_idle", 0.12f) + get("elbow_walk", 0.15f) * a + get("elbow_sprint", 0.75f) * s
						+ air * 0.3f);
			}
			default -> {
			}
		}
	}
}
