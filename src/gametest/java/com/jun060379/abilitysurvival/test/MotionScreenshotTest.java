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
			// 실험: 날 방향(굴림) — 가로베기 6가지, 세로베기 4가지
			String[] rolls = {"roll_h0", "roll_h1", "roll_h2", "roll_h3", "roll_h4", "roll_h5", "roll_v0", "roll_v1", "roll_v2", "roll_v3"};
			for (String r : rolls) {
				context.runOnClient(mc -> com.jun060379.abilitysurvival.client.SkillAnimations.play(mc.player,
						"abilitysurvival-test:" + r));
				context.waitTicks(3);
				context.takeScreenshot(r);
			}

		}
	}
}
