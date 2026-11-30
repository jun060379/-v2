package com.jun060379.abilitysurvival.client.chosik;

import java.util.ArrayList;
import java.util.List;

/**
 * 초식 사이 상성. 앞 초식의 끝 자세와 다음 초식의 시작 자세를 네 가지로 비교한다.
 * 끊기지는 않는다: 상성이 나쁘면 자세를 고쳐 잡는 틈이 생길 뿐.
 */
public final class Synergy {
	public enum Rating {
		GOOD("좋음", 0xFF7CFC7C, -2), NORMAL("보통", 0xFFFFE08A, 0), BAD("나쁨", 0xFFFF7A6B, 5);

		public final String label;
		public final int color;
		/** 이어치기 시점 조정 (틱). 음수면 빨리 이어짐 */
		public final int linkAdjust;

		Rating(String label, int color, int linkAdjust) {
			this.label = label;
			this.color = color;
			this.linkAdjust = linkAdjust;
		}
	}

	/** 판정 결과와, 어긋난 이유 */
	public record Result(Rating rating, List<String> problems) {
	}

	private Synergy() {
	}

	private static int height(String h) {
		return switch (h) {
			case "low" -> 0;
			case "high" -> 2;
			default -> 1;
		};
	}

	public static Result judge(Chosik prev, Chosik next) {
		Chosik.Form a = prev.end();
		Chosik.Form b = next.start();
		List<String> problems = new ArrayList<>();
		// 무기 초식은 side 를 "weapon" 으로 둬서 같은 손 규칙을 쓰지 않는다 (검은 늘 오른손)
		if (a.side().equals(b.side()) && !a.side().equals("both") && !a.side().equals("weapon")) {
			problems.add("같은 쪽 손발 연속");
		}
		if (!a.twist().equals(b.twist())) {
			problems.add("몸 방향 어긋남");
		}
		if (Math.abs(height(a.height()) - height(b.height())) > 1) {
			problems.add("높이 차이 큼");
		}
		if (!a.lean().equals(b.lean())) {
			problems.add("무게중심 어긋남");
		}
		int ok = 4 - problems.size();
		Rating r = ok == 4 ? Rating.GOOD : ok >= 2 ? Rating.NORMAL : Rating.BAD;
		return new Result(r, problems);
	}
}
