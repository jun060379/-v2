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
			context.takeScreenshot("1_idle");

			// 외형 확인: 주변 여러 각도에서 가까이 (투명 갑옷 거치대 시점)
			orbit(context, singleplayer, "m1_front", 0);
			orbit(context, singleplayer, "m2_front45", 45);
			orbit(context, singleplayer, "m3_side", 90);
			orbit(context, singleplayer, "m4_back45", 135);
			orbit(context, singleplayer, "m5_back", 180);
			// 체형 수치 비교: 남성형 / 곡선 강조
			shape(context, 0f, 1f, 1f);
			orbit(context, singleplayer, "n1_flat_front45", 45);
			orbit(context, singleplayer, "n2_flat_side", 90);
			shape(context, 1f, 1.15f, 0.9f);
			orbit(context, singleplayer, "n3_curvy_front45", 45);
			orbit(context, singleplayer, "n4_curvy_side", 90);
			shape(context, 0.6f, 1f, 1f);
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
			orbit(context, singleplayer, "m7_guard45", 45);
			orbit(context, singleplayer, "m8_guard_side", 90);
			endOrbit(context, singleplayer);
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_R);
			context.waitTicks(3);
			context.takeScreenshot("k5_stance_key");

		}
	}

	/** 플레이어 주변 yaw 각도(0=정면)에서 가슴 높이로 플레이어를 보는 샷. 카메라는 투명 갑옷 거치대 */
	private static void orbit(ClientGameTestContext context, TestSingleplayerContext sp, String name, int yaw) {
		sp.getServer().runCommand("kill @e[type=armor_stand]");
		// 서버에 절대 좌표·각도로 소환 (클라이언트에서 돌리면 서버 값으로 되돌아감)
		double[] p = context.computeOnClient(mc -> new double[] {mc.player.getX(), mc.player.getY(), mc.player.getZ(),
				mc.player.getYRot()});
		double a = Math.toRadians(p[3] + yaw);
		double x = p[0] - Math.sin(a) * 2.4;
		double z = p[2] + Math.cos(a) * 2.4;
		double y = p[1] + 1.0;
		float look = (float) (p[3] + yaw + 180.0);
		sp.getServer().runCommand(String.format(java.util.Locale.ROOT,
				"summon armor_stand %.3f %.3f %.3f {Invisible:1b,NoGravity:1b,Marker:1b,Rotation:[%.2ff,3.0f]}", x, y, z,
				look));
		context.waitTicks(4);
		context.runOnClient(mc -> {
			for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof net.minecraft.world.entity.decoration.ArmorStand) {
					mc.setCameraEntity(e);
				}
			}
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			mc.options.hideGui = true;
		});
		context.waitTicks(3);
		context.runOnClient(mc -> {
			var cam = mc.getCameraEntity();
			System.out.println("[ORBIT] " + name + " cam=" + cam + " camYaw=" + cam.getYRot() + " camPitch=" + cam.getXRot()
					+ " player=" + mc.player.position() + " playerYaw=" + mc.player.getYRot() + " body="
					+ mc.player.yBodyRot + " camPos=" + cam.position() + " type=" + mc.options.getCameraType());
		});
		context.takeScreenshot(name);
	}

	private static void endOrbit(ClientGameTestContext context, TestSingleplayerContext sp) {
		context.runOnClient(mc -> {
			mc.setCameraEntity(mc.player);
			mc.options.hideGui = false;
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		sp.getServer().runCommand("kill @e[type=armor_stand]");
		context.waitTicks(2);
	}

	private static void shape(ClientGameTestContext context, float chest, float hip, float waist) {
		context.runOnClient(mc -> {
			var b = com.jun060379.abilitysurvival.client.appearance.BodyShape.get();
			b.chest = chest;
			b.hip = hip;
			b.waist = waist;
		});
	}
}
