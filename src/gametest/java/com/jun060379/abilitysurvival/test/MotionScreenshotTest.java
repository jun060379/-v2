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

			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(30);
			context.takeScreenshot("6_after_attack");
		}
	}
}
