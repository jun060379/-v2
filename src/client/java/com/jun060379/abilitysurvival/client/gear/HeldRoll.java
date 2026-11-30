package com.jun060379.abilitysurvival.client.gear;

/** 지금 그리는 손 아이템에 적용할 칼날 굴림(도). ItemInHandLayerMixin 이 정하고 ItemStackRenderStateMixin 이 쓴다. */
public final class HeldRoll {
	public static final ThreadLocal<Float> ROLL = ThreadLocal.withInitial(() -> 0f);

	private HeldRoll() {
	}
}
