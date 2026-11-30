package com.jun060379.abilitysurvival.client.chosik;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;

/**
 * 초식 조합 화면. 칸 버튼을 누르면 그 칸에 들어갈 수 있는 초식이 차례로 바뀐다.
 * 칸 사이에는 상성(좋음/보통/나쁨)과 어긋난 이유를 보여 준다. 닫을 때 저장.
 */
public class ComboScreen extends Screen {
	private static final int ROW = 44;
	private final List<Button> slotButtons = new ArrayList<>();

	public ComboScreen() {
		super(Component.literal("초식 조합"));
	}

	private int top() {
		return Math.max(28, (this.height - ROW * 4 - 30) / 2);
	}

	private static String nameOf(String id) {
		Chosik c = ChosikRegistry.get(id);
		return c == null ? "(비움)" : c.name();
	}

	@Override
	protected void init() {
		slotButtons.clear();
		int w = Math.min(200, this.width - 40);
		int x = (this.width - w) / 2;
		for (int i = 0; i < 4; i++) {
			final int slot = i;
			Button b = Button.builder(Component.literal(nameOf(ComboLoadout.getId(i))), btn -> cycle(slot))
					.bounds(x, top() + i * ROW + 10, w, 20).build();
			slotButtons.add(addRenderableWidget(b));
		}
		addRenderableWidget(Button.builder(Component.literal("완료"), btn -> onClose())
				.bounds(this.width / 2 - 50, top() + 4 * ROW + 4, 100, 20).build());
	}

	/** 그 칸에 넣을 수 있는 초식을 다음 것으로. 1타는 비울 수 없고, 나머지는 "(비움)"도 고를 수 있다. */
	private void cycle(int slot) {
		List<String> options = new ArrayList<>();
		if (slot > 0) {
			options.add(null);
		}
		Stance st = ComboLoadout.stance();
		if (st == null) {
			return;
		}
		for (Chosik c : ChosikRegistry.forSlot(st.id(), ComboLoadout.SLOTS[slot])) {
			options.add(c.id());
		}
		if (options.isEmpty()) {
			return;
		}
		int at = options.indexOf(ComboLoadout.getId(slot));
		String next = options.get((at + 1) % options.size());
		ComboLoadout.set(slot, next);
		slotButtons.get(slot).setMessage(Component.literal(nameOf(next)));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		int w = Math.min(200, this.width - 40);
		int x = (this.width - w) / 2;
		Stance st = ComboLoadout.stance();
		g.centeredText(this.font, Component.literal("초식 조합 — " + (st == null ? "자세 없음" : st.name())),
				this.width / 2, top() - 18, 0xFFFFFFFF);
		for (int i = 0; i < 4; i++) {
			int y = top() + i * ROW;
			g.text(this.font, (i + 1) + "타 · " + ComboLoadout.SLOTS[i].label, x, y, 0xFFB0B0B0);
			if (i < 3) {
				Chosik a = ChosikRegistry.get(ComboLoadout.getId(i));
				Chosik b = ChosikRegistry.get(ComboLoadout.getId(i + 1));
				if (a != null && b != null) {
					Synergy.Result r = Synergy.judge(a, b);
					String why = r.problems().isEmpty() ? "자연스럽게 이어짐" : String.join(", ", r.problems());
					g.text(this.font, "↓ 상성 " + r.rating().label + " · " + why, x + 6, y + 33, r.rating().color);
				}
			}
		}
	}

	@Override
	public void onClose() {
		ComboLoadout.save();
		super.onClose();
	}
}
