package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.game.Sfx;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

/**
 * 게임 중 톱니를 눌렀을 때 덮이는 화면. Figma "리팩 - 일시 정지".
 *
 * 게임 위에 반투명하게 덮인다. 마우스로 누르거나, ↑↓ 로 고르고 Enter 로 선택한다.
 *
 * Esc 는 게임 화면 쪽에만 걸어 둔다. 여기에도 걸면 한 번 누를 때 둘 다 반응해서
 * 어느 쪽이 먼저 도느냐에 따라 결과가 달라진다.
 */
class PauseOverlay extends DesignPanel {

	// Figma "리팩 - 일시 정지" 수치 (디자인 기준 픽셀)
	/** 제목 없는 메뉴판 카드. 안쪽 칸은 대략 y 230~1060 */
	private static final int CARD_TOP = 180, CARD_H = 920, CARD_CENTER_X = DESIGN_W / 2;

	/** 케첩병 버튼 세로 줄. 그림(632:338)보다 납작하게 그린다. 버튼 수에 맞춰 제목 아래 남은 칸 가운데에 모은다. */
	private static final int BUTTON_W = 332, BUTTON_H = 135, BUTTON_STEP = 155;
	private static final int BUTTONS_TOP = 230, BUTTONS_BOTTOM = 1060;
	private static final float ITEM_SIZE = 40f;

	private static final String[] ALL_ITEMS = { "계속하기", "다시하기", "나가기", "설정으로" };
	/** 네트워크 대전은 다시하기가 없다 */
	private static final String[] NO_RETRY_ITEMS = { "계속하기", "나가기", "설정으로" };

	/** 카드 아래 조작키 안내 메모 (디자인에 없지만 있던 기능이라 남긴다) */
	private static final int KEYS_TOP = 1150, KEYS_STEP = 38, KEYS_PAD_X = 36, KEYS_PAD_Y = 14;
	private static final int KEYS_RADIUS = 22, KEYS_BORDER = 6, KEYS_SHADOW_DY = 6;
	private static final float KEYS_SIZE = 24f;

	private final String[] items;
	private final transient Runnable[] actions;
	private final String[] keyLines;
	private int selected = 0;
	/** 눌린 버튼 (케첩 짜는 그림). -1 이면 없음. */
	private int pressed = -1;
	/** 마우스가 올라가 있는 버튼. -1 이면 없음. 올라가 있는 동안 짜는 그림을 보여 준다. */
	private int hovered = -1;
	/** 짜는 그림을 보여 주고 나서 동작하기까지 (ms) */
	private static final int PRESS_MS = 220;

	/** onRetry 가 null 이면 '다시하기' 줄을 빼고 세 줄만 둔다. */
	PauseOverlay(Runnable onResume, Runnable onRetry, Runnable onExit, Runnable onSettings, String[] keyLines) {
		if (onRetry == null) {
			this.items = NO_RETRY_ITEMS;
			this.actions = new Runnable[] { onResume, onExit, onSettings };
		} else {
			this.items = ALL_ITEMS;
			this.actions = new Runnable[] { onResume, onRetry, onExit, onSettings };
		}
		this.keyLines = keyLines;
		setOpaque(false);   // 뒤 게임 화면이 비쳐야 한다

		Ui.bind(this, KeyEvent.VK_UP, "pauseUp", () -> move(-1));
		Ui.bind(this, KeyEvent.VK_DOWN, "pauseDown", () -> move(+1));
		Ui.bind(this, KeyEvent.VK_ENTER, "pauseEnter", () -> press(selected));

		for (int i = 0; i < items.length; i++) {
			final int index = i;
			onClick(row(i), () -> press(index));
		}

		java.awt.event.MouseAdapter hover = new java.awt.event.MouseAdapter() {
			@Override
			public void mouseMoved(java.awt.event.MouseEvent e) {
				hover(e.getPoint());
			}

			@Override
			public void mouseDragged(java.awt.event.MouseEvent e) {
				hover(e.getPoint());
			}

			@Override
			public void mouseExited(java.awt.event.MouseEvent e) {
				hover(null);
			}
		};
		addMouseMotionListener(hover);
		addMouseListener(hover);
	}

	/** 마우스 위치의 버튼을 고르고 짜는 그림으로 바꾼다. 버튼 밖이면 원래 그림으로. */
	private void hover(java.awt.Point p) {
		int index = -1;
		for (int i = 0; p != null && i < items.length; i++)
			if (pen.screen(row(i)).contains(p))
				index = i;
		if (index == hovered)
			return;
		hovered = index;
		if (index >= 0)
			selected = index;
		repaint();
	}

	/** 병을 짜는 그림을 잠깐 보여 준 뒤 동작한다. 그 사이 다시 눌러도 무시. */
	void press(int index) {
		if (pressed >= 0)
			return;
		pressed = selected = index;
		repaint();
		javax.swing.Timer t = new javax.swing.Timer(PRESS_MS, e -> actions[index].run());
		t.setRepeats(false);
		t.start();
	}

	private void move(int d) {
		selected = (selected + d + items.length) % items.length;
		Sfx.play(Sfx.Sound.MOVE);
		repaint();
	}

	/** index 번째 케첩병 버튼 자리. */
	private Rectangle row(int index) {
		int total = (items.length - 1) * BUTTON_STEP + BUTTON_H;
		int top = BUTTONS_TOP + (BUTTONS_BOTTOM - BUTTONS_TOP - total) / 2;
		return new Rectangle(CARD_CENTER_X - BUTTON_W / 2, top + index * BUTTON_STEP, BUTTON_W, BUTTON_H);
	}

	@Override
	void paintDesign(Graphics2D g) {
		pen.drawScrim(g);
		parts.menuBoard(g, CARD_CENTER_X, CARD_TOP, CARD_H);

		for (int i = 0; i < items.length; i++)
			parts.bottleButton(g, row(i), items[i], ITEM_SIZE, i == selected, i == pressed || i == hovered);

		// 카드 바로 아래 크림색 메모 상자에 조작키를 적는다 (글자 폭에 맞춘 크기)
		int w = 0;
		for (String line : keyLines)
			w = Math.max(w, pen.textWidth(g, line, KEYS_SIZE));
		Rectangle memo = new Rectangle(CARD_CENTER_X - w / 2 - KEYS_PAD_X, KEYS_TOP,
				w + KEYS_PAD_X * 2, keyLines.length * KEYS_STEP + KEYS_PAD_Y * 2);
		pen.box(g, memo, KEYS_RADIUS, Theme.CREAM, Theme.BROWN, KEYS_BORDER, KEYS_SHADOW_DY, Theme.SHADOW);
		for (int i = 0; i < keyLines.length; i++)
			pen.textCentered(g, keyLines[i], KEYS_TOP + KEYS_PAD_Y + i * KEYS_STEP, KEYS_SIZE, Theme.DARK_BROWN);
	}
}
