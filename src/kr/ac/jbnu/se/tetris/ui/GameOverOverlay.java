package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.game.Sfx;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

/**
 * 판이 끝났을 때 덮는 결과 카드. Figma "리팩 - 게임 오버 / 클리어 화면 / 승패 화면(한 화면)".
 *
 * 게임 화면 위에 반투명하게 덮인다. ←→(↑↓) 로 고르고 Enter 로 선택하거나, 버튼을 누른다.
 *   - 혼자 하는 판: 가운데 카드 하나에 점수, 시간·레벨·줄 수 (GAME OVER / CLEAR!)
 *   - 대전: 넓은 카드 안에 양쪽 결과 카드 두 장. 이긴 쪽은 크림색, 진 쪽은 회색이다.
 */
class GameOverOverlay extends DesignPanel {

	// 혼자 하는 판: 메뉴판 카드 하나 + 제목 CLEAR / LOSE 그림. 제목 아래 안쪽 칸은 대략 y 300~1070
	private static final int CARD_TOP = 120, CARD_H = 1000;
	private static final int SCORE_TOP = 400, STAT_TOP = 540, STAT_STEP = 64;
	private static final int BUTTON_TOP = 905, BUTTON_W = 262, BUTTON_H = 122;
	private static final int[] BUTTON_X = { DESIGN_W / 2 - BUTTON_W - 12, DESIGN_W / 2 + 12 };

	// 대전: 메뉴판 카드 두 장 + 제목 WIN / LOSE / DRAW 그림
	private static final int SIDE_TOP = 150, SIDE_H = 740, SIDE_GAP = 60;
	private static final Color[] BADGE = Theme.PLAYER_BADGE;
	/** 두 카드 아래 한 줄 (정산 결과) */
	private static final int NOTE_TOP = 915;
	private static final float NOTE_SIZE = 32f;
	private static final int WIDE_BUTTON_TOP = 975, WIDE_BUTTON_W = 281, WIDE_BUTTON_H = 131;
	private static final int[] WIDE_BUTTON_X = { 689, 1030 };
	/** 버튼이 '메인으로' 하나뿐일 때 (네트워크 대전·땅따먹기) 가운데 자리 */
	private static final int SINGLE_BUTTON_X = 860;
	private static final float BIG_SIZE = 72f, TEXT_SIZE = 40f, BUTTON_TEXT_SIZE = 44f;
	/** 크림색 카드 위 글자 색 */
	private static final Color INK = Theme.DARK_BROWN, COIN_INK = Theme.RED;

	private final String title, scoreText, coinText;
	private final String[] stats;
	private final String[] buttons;
	private final transient Runnable[] actions;

	/** 대전 결과일 때만 있다. [0] = 왼쪽 보드, [1] = 오른쪽 보드. (lines / items 는 없을 수도 있다) */
	private final String[] names, results, sideScores, sideLines, sideItems;

	private int selected = 0;

	/**
	 * 혼자 하는 판의 결과. stats 는 점수 아래 작은 줄들 (예: "07:00", "Level 2", "Line 32").
	 * coins 가 0 이면 코인 줄을 그리지 않는다.
	 */
	GameOverOverlay(String title, int score, String[] stats, int coins,
			String first, Runnable onFirst, Runnable onMenu) {
		this(title, String.format("%,d", score), stats, coins, new String[] { first, "메인으로" },
				new Runnable[] { onFirst, onMenu }, null, null, null, null, null);
	}

	/**
	 * 대전 결과. names 예) "1P" / "2P", results 예) "WIN" / "LOSE" / "DRAW".
	 * lines / items 가 null 이면 그 줄을 그리지 않는다. note 는 카드 아래 한 줄 (정산 결과), 없으면 null.
	 * first 가 null 이면 '메인으로' 버튼 하나만 둔다. (네트워크 대전은 다시하기가 없다)
	 */
	GameOverOverlay(String[] names, String[] results, int[] scores, int[] lines, int[] items, String note,
			String first, Runnable onFirst, Runnable onMenu) {
		this("GAME OVER", null, null, note,
				first == null ? new String[] { "메인으로" } : new String[] { first, "메인으로" },
				first == null ? new Runnable[] { onMenu } : new Runnable[] { onFirst, onMenu }, names, results,
				new String[] { String.format("%,d", scores[0]), String.format("%,d", scores[1]) },
				lines == null ? null : new String[] { "Line  " + lines[0], "Line  " + lines[1] },
				items == null ? null : new String[] { "Item  " + items[0], "Item  " + items[1] });
	}

	private GameOverOverlay(String title, String scoreText, String[] stats, int coins, String[] buttons,
			Runnable[] actions, String[] names, String[] results, String[] sideScores, String[] sideLines,
			String[] sideItems) {
		this(title, scoreText, stats, coins > 0 ? "코인 +" + coins : null, buttons, actions, names, results,
				sideScores, sideLines, sideItems);
	}

	private GameOverOverlay(String title, String scoreText, String[] stats, String coinText, String[] buttons,
			Runnable[] actions, String[] names, String[] results, String[] sideScores, String[] sideLines,
			String[] sideItems) {
		this.title = title;
		this.scoreText = scoreText;
		this.stats = stats;
		this.coinText = coinText;
		this.buttons = buttons;
		this.actions = actions;
		this.names = names;
		this.results = results;
		this.sideScores = sideScores;
		this.sideLines = sideLines;
		this.sideItems = sideItems;
		setOpaque(false);   // 뒤 게임 화면이 비쳐야 한다

		Ui.bind(this, KeyEvent.VK_LEFT, "overLeft", () -> move(-1));
		Ui.bind(this, KeyEvent.VK_RIGHT, "overRight", () -> move(+1));
		Ui.bind(this, KeyEvent.VK_UP, "overUp", () -> move(-1));
		Ui.bind(this, KeyEvent.VK_DOWN, "overDown", () -> move(+1));
		Ui.bind(this, KeyEvent.VK_ENTER, "overEnter", this::choose);
		for (int i = 0; i < buttons.length; i++) {
			final int index = i;
			onClick(button(i), () -> {
				selected = index;
				choose();
			});
		}
	}

	private boolean versus() {
		return names != null;
	}

	private void move(int d) {
		selected = (selected + d + buttons.length) % buttons.length;
		Sfx.play(Sfx.Sound.MOVE);
		repaint();
	}

	private void choose() {
		Sfx.play(Sfx.Sound.ROTATE);
		actions[selected].run();
	}

	private Rectangle button(int index) {
		if (!versus())
			return new Rectangle(BUTTON_X[index], BUTTON_TOP, BUTTON_W, BUTTON_H);
		int x = buttons.length == 1 ? SINGLE_BUTTON_X : WIDE_BUTTON_X[index];
		return new Rectangle(x, WIDE_BUTTON_TOP, WIDE_BUTTON_W, WIDE_BUTTON_H);
	}

	/** 결과에 맞는 제목 그림 (WIN / LOSE / DRAW). */
	private static Image sideTitle(String result) {
		if ("LOSE".equals(result))
			return DesignParts.TITLE_LOSE;
		return "DRAW".equals(result) ? DesignParts.TITLE_DRAW : DesignParts.TITLE_WIN;
	}

	@Override
	void paintDesign(Graphics2D g) {
		pen.drawScrim(g);
		if (versus())
			paintVersus(g);
		else
			paintSingle(g);

		for (int i = 0; i < buttons.length; i++)
			parts.smallOval(g, button(i), buttons[i], BUTTON_TEXT_SIZE, i == selected);
	}

	/** 혼자 하는 판: 깼으면 CLEAR, 아니면 LOSE 제목. 점수·기록은 제목 아래 안쪽 칸에. */
	private void paintSingle(Graphics2D g) {
		Image head = title.startsWith("CLEAR") ? DesignParts.TITLE_CLEAR : DesignParts.TITLE_LOSE;
		parts.menuCard(g, head, DESIGN_W / 2.0, CARD_TOP, CARD_H);
		pen.textCentered(g, scoreText, SCORE_TOP, BIG_SIZE, INK);
		int top = STAT_TOP;
		for (String s : stats) {
			pen.textCentered(g, s, top, TEXT_SIZE, INK);
			top += STAT_STEP;
		}
		if (coinText != null)
			pen.textCentered(g, coinText, top, TEXT_SIZE, COIN_INK);
	}

	/** 대전: 양쪽에 WIN / LOSE / DRAW 메뉴판 카드. 안쪽 칸에 이름표, 점수, 줄·아이템 수. */
	private void paintVersus(Graphics2D g) {
		for (int i = 0; i < 2; i++) {
			int w = DesignParts.menuCardWidth(SIDE_H);
			double cx = DESIGN_W / 2.0 + (i == 0 ? -1 : 1) * (w + SIDE_GAP) / 2.0;
			Rectangle in = parts.menuCard(g, sideTitle(results[i]), cx, SIDE_TOP, SIDE_H);

			int badgeW = Math.max(112, pen.textWidth(g, names[i], 40) + 50);
			Rectangle badge = new Rectangle((int) Math.round(cx - badgeW / 2.0), in.y + 40, badgeW, 69);
			pen.box(g, badge, 34, BADGE[i], null, 0, 0, null);
			pen.textInBox(g, names[i], badge, 40, Color.BLACK);

			int top = in.y + 150;
			pen.textAt(g, sideScores[i], cx, top, BIG_SIZE, INK);
			if (sideLines != null)
				pen.textAt(g, sideLines[i], cx, top + 125, TEXT_SIZE, INK);
			if (sideItems != null)
				pen.textAt(g, sideItems[i], cx, top + 185, TEXT_SIZE, INK);
		}
		if (coinText != null)
			pen.textCentered(g, coinText, NOTE_TOP, NOTE_SIZE, Theme.YELLOW);
	}
}
