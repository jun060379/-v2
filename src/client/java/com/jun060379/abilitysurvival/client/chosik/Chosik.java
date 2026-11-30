package com.jun060379.abilitysurvival.client.chosik;

/**
 * 초식 하나. assets/abilitysurvival/chosik/*.json 에서 읽는다 (리소스 리로드로 다시 읽힘).
 * 시간 단위는 틱(1/20초).
 *
 * @param id        파일 이름 (확장자 없이)
 * @param name      화면에 보일 이름
 * @param stance    소속 자세 (stance/*.json 의 id)
 * @param slots     들어갈 수 있는 칸 종류 (여러 개 가능)
 * @param attack    공격 종류 (vertical/horizontal/thrust/strike) — 나중에 파훼·패링 규칙에 씀
 * @param animation 재생할 모션 ID
 * @param length    모션 전체 길이
 * @param link      다음 초식으로 이어칠 수 있는 시점 (상성에 따라 앞뒤로 조정됨)
 * @param strike    타격 순간
 * @param moves     몸이 실제로 움직이는 순간들 (양수 = 앞으로, 음수 = 뒤로 빠짐)
 * @param roll      검을 칼날 축으로 굴리는 각도(도). 가로베기 90 = 칼면 수평 (손에 든 검만)
 * @param start     시작 자세
 * @param end       끝 자세
 */
public record Chosik(String id, String name, String stance, java.util.Set<SlotType> slots, String attack, String animation, int length, int link, int strike,
		java.util.List<Move> moves, double roll, Form start, Form end) {

	public boolean fits(SlotType type) {
		return slots.contains(type);
	}

	/** at 틱에 바라보는 방향으로 push만큼 밀림 (음수면 뒤로) */
	public record Move(int at, double push) {
	}

	public enum SlotType {
		BASIC("기본초식"), ENHANCED("강화초식"), FINISHER("종결초식");

		public final String label;

		SlotType(String label) {
			this.label = label;
		}
	}

	/**
	 * 자세 요약. 상성 판정에 쓴다.
	 *
	 * @param side   쓰는 손발 (left/right/both)
	 * @param height 높이 (low/mid/high)
	 * @param lean   무게중심 (back/center/front)
	 * @param twist  앞으로 나와 있는 어깨 (left/right)
	 */
	public record Form(String side, String height, String lean, String twist) {
	}
}
