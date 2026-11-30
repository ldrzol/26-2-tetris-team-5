package kr.ac.jbnu.se.tetris.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.function.Supplier;

/**
 * 대전 화면 가운데 줄: 남은 시간, VS, 아이템 키 안내. (R4: VersusPanel 에서 꺼냈다)
 */
final class CenterView implements VersusPart {

	private static final Rectangle TIME_BOX = new Rectangle(884, 25, 235, 147);
	private static final int VS_TOP = 382;
	private static final float VS_SIZE = 64f;

	/** 가운데 아이템 키 안내 상자. 한 화면 2인이면 2P 키까지 적느라 길어진다. */
	private static final int KEYS_X = 937;
	private static final int KEYS_TOP = 532;
	private static final int KEYS_W = 129;
	private static final int KEY_ENTRY = 120;

	private final Supplier<String> time;

	/** 키 안내에 적을 손. [사람] = GameKeys.LEFT_HAND / RIGHT_HAND. 아이템을 안 쓰면 비어 있다. */
	private final int[] hands;

	CenterView(Supplier<String> time, int[] hands) {
		this.time = time;
		this.hands = hands.clone();
	}

	@Override
	public void paint(DesignPanel d, Graphics2D g) {
		d.parts.panel(g, TIME_BOX);
		Rectangle in = new Rectangle(TIME_BOX.x, TIME_BOX.y + 10, TIME_BOX.width, TIME_BOX.height - 20);
		d.pen.textInBox(g, time.get(), in, 48, Color.BLACK);
		d.pen.textCentered(g, "VS", VS_TOP, VS_SIZE, Color.BLACK);
		if (hands.length > 0)
			keyGuide(d, g);
	}

	/** 가운데 상자: 아이템 고르기 / 사용 키. 디자인의 "Q 사용 / T 바꾸기" 자리다. */
	private void keyGuide(DesignPanel d, Graphics2D g) {
		Rectangle r = new Rectangle(KEYS_X, KEYS_TOP, KEYS_W, 30 + hands.length * 2 * KEY_ENTRY);
		d.parts.panel(g, r);
		int top = r.y + 19;
		for (int p = 0; p < hands.length; p++) {
			int[] select = GameKeys.ITEM_SELECT[hands[p]];
			String pick = GameKeys.keyName(select[0]) + GameKeys.keyName(select[1]) + GameKeys.keyName(select[2]);
			String who = hands.length > 1 ? (p + 1) + "P " : "";
			keyEntry(d, g, top, pick, who + "고르기");
			keyEntry(d, g, top + KEY_ENTRY, GameKeys.keyName(GameKeys.ITEM_USE[hands[p]]), who + "사용");
			top += KEY_ENTRY * 2;
		}
	}

	private static void keyEntry(DesignPanel d, Graphics2D g, int top, String key, String label) {
		Rectangle cap = new Rectangle(KEYS_X + 16, top, 98, 54);
		d.pen.box(g, cap, 11, Theme.GOLD, null, 0, 4, Theme.SHADOW);
		d.pen.textInBox(g, key, cap, 30, Color.BLACK);
		d.pen.textAt(g, label, KEYS_X + KEYS_W / 2.0, top + 62.0, 26, Color.BLACK);
	}
}
