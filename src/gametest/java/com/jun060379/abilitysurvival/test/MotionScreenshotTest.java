package com.jun060379.abilitysurvival.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** 3인칭 정면에서 대기·걷기·달리기·공격 직후 모습을 스크린샷으로 남긴다 (CI 화면 확인용). */
@SuppressWarnings("UnstableApiUsage")
public class MotionScreenshotTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getClientLevel().waitForChunksRender();
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(40);
			context.takeScreenshot("0_vanilla_idle");
			// 아바타 모델: 기본 소체
			context.runOnClient(mc -> com.jun060379.abilitysurvival.client.appearance.BodyShape.get().avatar = "abilitysurvival-test:combo_a");
			context.waitTicks(5);
			context.takeScreenshot("1_idle");

			// 외형 확인: 주변 여러 각도에서 가까이 (투명 갑옷 거치대 시점)
			orbit(context, singleplayer, "m1_front", 0);
			orbit(context, singleplayer, "m2_front45", 45);
			orbit(context, singleplayer, "m3_side", 90);
			orbit(context, singleplayer, "m4_back45", 135);
			orbit(context, singleplayer, "m5_back", 180);
			context.runOnClient(mc -> com.jun060379.abilitysurvival.client.appearance.BodyShape.get().avatar = "abilitysurvival-test:combo_b");
			orbit(context, singleplayer, "n1_front", 0);
			orbit(context, singleplayer, "n2_front45", 45);
			orbit(context, singleplayer, "n3_side", 90);
			context.runOnClient(mc -> com.jun060379.abilitysurvival.client.appearance.BodyShape.get().avatar = "abilitysurvival-test:combo_a");
			endOrbit(context, singleplayer);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			context.waitTicks(5);
			context.takeScreenshot("m6_first_person");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(5);

			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(15);
			context.takeScreenshot("2_walk_a");
			context.waitTicks(5);
			context.takeScreenshot("3_walk_b");

			context.getInput().holdKey(options -> options.keySprint);
			context.waitTicks(20);
			context.takeScreenshot("4_run_a");
			context.waitTicks(2);
			context.takeScreenshot("5_run_b");
			context.waitTicks(2);
			context.takeScreenshot("5_run_c");
			context.waitTicks(2);
			context.takeScreenshot("5_run_d");
			context.getInput().releaseKey(options -> options.keySprint);
			context.getInput().releaseKey(options -> options.keyUp);
			context.waitTicks(20);

			// 4타 콤보: 각 초식의 타격 순간
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(3);
			context.takeScreenshot("a1_jab");
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(5);
			context.takeScreenshot("a2_hook");
			context.waitTicks(6);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(6);
			context.takeScreenshot("a3_uppercut");
			context.waitTicks(6);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(5);
			context.takeScreenshot("a4_roundhouse");
			context.waitTicks(25);
			context.takeScreenshot("6_after_attack");

			// 점프
			context.waitTicks(90);
			context.getInput().holdKey(options -> options.keyJump);
			context.waitTicks(3);
			context.getInput().releaseKey(options -> options.keyJump);
			context.waitTicks(3);
			context.takeScreenshot("j1_jump");
			context.waitTicks(20);
			context.getInput().holdKey(options -> options.keyUp);
			context.getInput().holdKey(options -> options.keySprint);
			context.waitTicks(20);
			context.getInput().holdKey(options -> options.keyJump);
			context.waitTicks(3);
			context.getInput().releaseKey(options -> options.keyJump);
			context.waitTicks(3);
			context.takeScreenshot("j2_run_jump");
			context.getInput().releaseKey(options -> options.keySprint);
			context.getInput().releaseKey(options -> options.keyUp);

			// 검: 꽂은 상태 → 뽑기 → 들고 공격 → 전투 끝나면 꽂기
			singleplayer.getServer().runCommand("give @a abilitysurvival:jian");
			context.waitTicks(100);
			context.takeScreenshot("s1_sheathed");
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(2);
			context.takeScreenshot("s2_drawing");
			context.waitTicks(10);
			context.takeScreenshot("s3_drawn");
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(4);
			context.takeScreenshot("s4_attack");
			context.waitTicks(95);
			context.takeScreenshot("s5_sheathing");
			context.waitTicks(20);
			context.takeScreenshot("s6_sheathed_again");

			// 삼재검법: 뽑고 → 세로베기 → 가로베기 → 찌르기 (각 타격 순간) → 검 전투 대기 → R 키 자세 전환
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(12);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(2);
			context.takeScreenshot("k0_vertical_raise");
			context.waitTicks(3);
			context.takeScreenshot("k1_vertical");
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(2);
			context.takeScreenshot("k2a_horizontal_windup");
			context.waitTicks(3);
			context.takeScreenshot("k2_horizontal");
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(6);
			context.takeScreenshot("k3_thrust");
			context.waitTicks(25);
			context.takeScreenshot("k4_sword_guard");
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_R);
			context.waitTicks(3);
			context.takeScreenshot("k5_stance_key");

		}
	}

	/**
	 * 외형 확인 샷: 플레이어 앞 1.8블록에 마네킹(같은 몸 렌더러)을 하나 세워 두고 yaw 만큼 돌려서 1인칭으로 찍는다.
	 * (카메라를 다른 엔티티로 옮기면 마크가 내 캐릭터를 아예 안 그려서 이 방식을 씀. kill 하면 사망 모션이 찍혀서 tp 로 돌림)
	 */
	private static void orbit(ClientGameTestContext context, TestSingleplayerContext sp, String name, int yaw) {
		float face = 180f + yaw; // 180 = 플레이어를 바라봄 (정면)
		boolean exists = context.computeOnClient(mc -> {
			for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() == net.minecraft.world.entity.EntityType.MANNEQUIN) {
					return true;
				}
			}
			return false;
		});
		if (!exists) {
			sp.getServer().runCommand("tp @p ~ ~ ~ 0 20");
			context.waitTicks(2);
			double[] p = context.computeOnClient(mc -> new double[] {mc.player.getX(), mc.player.getY(), mc.player.getZ()});
			sp.getServer().runCommand(String.format(java.util.Locale.ROOT,
					"summon minecraft:mannequin %.3f %.3f %.3f {Rotation:[%.1ff,0f],hide_description:1b,immovable:1b}", p[0],
					p[1], p[2] + 1.8, face));
		} else {
			sp.getServer().runCommand(String.format(java.util.Locale.ROOT,
					"execute as @e[type=minecraft:mannequin] at @s run tp @s ~ ~ ~ %.1f 0", face));
		}
		context.runOnClient(mc -> {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			mc.options.hideGui = true;
		});
		context.waitTicks(12);
		// 마네킹 몸은 머리와 50도 넘게 차이 날 때만 따라 도니까, 찍기 직전 몸 각도를 머리와 같게 맞춤
		context.runOnClient(mc -> {
			for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.LivingEntity le && !(e instanceof net.minecraft.client.player.LocalPlayer)) {
					le.yBodyRot = face;
					le.yBodyRotO = face;
					le.setYHeadRot(face);
					le.yHeadRotO = face;
				}
			}
		});
		context.runOnClient(mc -> {
			for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.LivingEntity le && !(e instanceof net.minecraft.client.player.LocalPlayer)) {
					System.out.println("[ORBIT] " + name + " " + e + " yaw=" + e.getYRot() + " body=" + le.yBodyRot + " head="
							+ le.getYHeadRot());
				}
			}
		});
		context.takeScreenshot(name);
	}

	private static void endOrbit(ClientGameTestContext context, TestSingleplayerContext sp) {
		context.runOnClient(mc -> {
			mc.options.hideGui = false;
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		sp.getServer().runCommand("kill @e[type=minecraft:mannequin]");
		sp.getServer().runCommand("tp @p ~ ~ ~ 0 0");
		context.waitTicks(2);
	}

	private static void shape(ClientGameTestContext context, float chest, float hip, float waist, float sway) {
		context.runOnClient(mc -> {
			var b = com.jun060379.abilitysurvival.client.appearance.BodyShape.get();
			b.chest = chest;
			b.hip = hip;
			b.waist = waist;
			b.sway = sway;
		});
	}
}
