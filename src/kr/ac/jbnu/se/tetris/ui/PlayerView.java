package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.game.Board;
import kr.ac.jbnu.se.tetris.game.GameBoard;
import kr.ac.jbnu.se.tetris.item.Attack;
import kr.ac.jbnu.se.tetris.network.BoardStateMessage;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import javax.swing.Timer;

/**
 * 대전 화면의 한쪽 판. (R4: VersusPanel 에 1P/2P 로 두 벌씩 복사돼 있던 상태·그리기를 한 클래스로)
 *
 * 보드, 칠판 점수판, 이름표, NEXT/HOLD, 아이템 손패와 알림, 보드 위 기믹·콤보를 맡는다.
 * 네트워크 대전의 상대 쪽은 받아 온 화면을 비추기만 한다(remote). 그때 점수·줄·콤보도 받아 온 값을 쓴다.
 */
final class PlayerView implements VersusPart {

	/** 손에 들 수 있는 아이템 수. 고르는 키 수(GameKeys.ITEM_SELECT)와 같다. */
	static final int HAND_SIZE = 3;

	/** 아이템을 쓰거나 받았을 때 아이템 칸에 글자를 띄우고 칸을 반짝이는 시간(ms). */
	private static final int NOTICE_MS = 1500;

	// Figma "리팩 - 2인 모드(두 화면)" 수치 (디자인 기준 픽셀). [0] = 왼쪽, [1] = 오른쪽
	private static final Rectangle[] BOARD_BOX = {
			new Rectangle(327, 233, 550, 1100), new Rectangle(1123, 233, 550, 1100) };
	/** 칠판 점수판: 왼쪽에 점수, 오른쪽 끝에 지운 줄 수 */
	private static final Rectangle[] SCORE_BOX = {
			new Rectangle(410, 38, 384, 121), new Rectangle(1206, 38, 384, 121) };
	private static final Rectangle[] NAME_OVAL = {
			new Rectangle(30, 172, 260, 122), new Rectangle(1712, 194, 260, 122) };
	private static final Rectangle[] NEXT_BOX = {
			new Rectangle(41, 358, 235, 249), new Rectangle(1728, 358, 235, 249) };
	private static final Rectangle[] HOLD_BOX = {
			new Rectangle(41, 678, 235, 249), new Rectangle(1725, 678, 235, 249) };
	private static final Rectangle[] ITEM_BOX = {
			new Rectangle(42, 998, 235, 335), new Rectangle(1728, 998, 235, 335) };

	private static final float NAME_SIZE = 64f;
	private static final int SCORE_PAD = 22;

	// ITEM 상자 안: 손패 세 칸과 그 아래 한 줄
	private static final int ITEM_SLOT = 62;
	private static final int ITEM_SLOT_GAP = 8;
	private static final int ITEM_SLOT_DROP = 112;
	private static final int ITEM_ICON = 52;
	private static final int ITEM_LABEL_DROP = 190;
	private static final float ITEM_SIZE = 26f;

	/** 보드 안 오른쪽 위에 켜진 기믹 아이콘, 위 가운데에 콤보를 띄운다. (디자인에 자리가 없어서) */
	private static final int GIMMICK_ICON = 56;
	private static final int GIMMICK_GAP = 8;
	private static final int OVER_PAD = 26;
	private static final float COMBO_SIZE = 44f;

	private final int index;
	private final Board board;
	private final BoardView view;
	private final Runnable onChange;

	/** 받아 온 화면을 비추기만 하는 판인지. (네트워크 대전의 상대) */
	private final boolean remote;
	/** 이 화면에서 손패를 조종하는지. (아니면 이름을 숨기고 "상대 가방" 이라고만 쓴다) */
	private final boolean controlled;
	/** 아이템 칸을 그리는 판인지. (AI 대전은 아이템을 쓰지 않는다) */
	private final boolean showItems;

	private final Attack[] hand = new Attack[HAND_SIZE];
	private int picked = 0;
	private int itemsUsed = 0;

	private String notice;
	private int noticeSlot = -1;
	private long noticeUntil;

	// remote 일 때 받아 온 값
	private int remoteScore = 0;
	private int remoteLines = 0;
	private int remoteCombo = -1;
	private boolean remoteOver = false;

	PlayerView(int index, Board board, BoardView view, Runnable onChange,
			boolean remote, boolean controlled, boolean showItems) {
		this.index = index;
		this.board = board;
		this.view = view;
		this.onChange = onChange;
		this.remote = remote;
		this.controlled = controlled;
		this.showItems = showItems;
	}

	Board board() {
		return board;
	}

	/** 판을 번쩍이고(공격받았으면 흔들고) 효과음을 낸다. */
	void effect(Color color, boolean hit) {
		view.effect(color, hit);
	}

	void layout(DesignPanel d) {
		view.setBounds(d.boardBounds(BOARD_BOX[index]));
	}

	// 점수 (remote 면 받아 온 값)

	int score() {
		return remote ? remoteScore : board.score();
	}

	int lines() {
		return remote ? remoteLines : board.getGame().getLinesRemoved();
	}

	boolean lost() {
		return remote ? remoteOver : board.getGame().isGameOver();
	}

	private int combo() {
		return remote ? remoteCombo : board.getGame().getCombo();
	}

	/** 네트워크로 받아 온 상대 판을 그대로 비춘다. 상대 가방도 보여 준다. */
	void mirror(BoardStateMessage state) {
		board.getGame().applyRemoteState(state.cells, state.colors);
		if (state.hand != null)
			System.arraycopy(state.hand, 0, hand, 0, Math.min(HAND_SIZE, state.hand.length));
		remoteCombo = state.combo;
		remoteScore = state.score;
		remoteLines = state.linesRemoved;
		remoteOver = state.gameOver;
		board.repaint();
	}

	// 손패

	/** 손패를 그대로 넘긴다. (나눠 주기·네트워크 보내기용, 고치면 손패가 바뀐다) */
	Attack[] hand() {
		return hand;
	}

	int picked() {
		return picked;
	}

	void select(int slot) {
		picked = slot;
		onChange.run();
	}

	/** 칸의 아이템을 꺼낸다. 비어 있으면 null. */
	Attack take(int slot) {
		Attack item = hand[slot];
		hand[slot] = null;
		onChange.run();
		return item;
	}

	/** 빈 칸에 아이템을 올린다. 칸이 다 차 있으면 false. */
	boolean give(Attack item) {
		for (int i = 0; i < HAND_SIZE; i++)
			if (hand[i] == null) {
				hand[i] = item;
				notice("+ " + item.label, i);
				return true;
			}
		notice("가방으로: " + item.label, -1);   // 손패가 차서 가방에만 들어갔다
		return false;
	}

	void countUse() {
		itemsUsed++;
	}

	int itemsUsed() {
		return itemsUsed;
	}

	/** 아이템 칸에 글자를 잠깐 띄운다. slot 칸은 같이 반짝인다(-1 이면 칸 없음). 시간이 지나면 다시 그려서 지운다. */
	void notice(String text, int slot) {
		notice = text;
		noticeSlot = slot;
		noticeUntil = System.currentTimeMillis() + NOTICE_MS;
		Timer off = new Timer(NOTICE_MS, e -> onChange.run());
		off.setRepeats(false);
		off.start();
		onChange.run();
	}

	private boolean noticeOn() {
		return notice != null && System.currentTimeMillis() < noticeUntil;
	}

	/** 아이템 칸 세 개를 ITEM 상자 가운데에 한 줄로 늘어놓는다. */
	static Rectangle itemSlot(int player, int slot) {
		Rectangle box = ITEM_BOX[player];
		int total = HAND_SIZE * ITEM_SLOT + (HAND_SIZE - 1) * ITEM_SLOT_GAP;
		int x = box.x + (box.width - total) / 2 + slot * (ITEM_SLOT + ITEM_SLOT_GAP);
		return new Rectangle(x, box.y + ITEM_SLOT_DROP, ITEM_SLOT, ITEM_SLOT);
	}

	// 그리기

	@Override
	public void paint(DesignPanel d, Graphics2D g) {
		d.parts.boardFrame(g, view.getBounds(), Theme.BROWN);
		scoreBoard(d, g);
		d.parts.smallOval(g, NAME_OVAL[index], (index + 1) + "P", NAME_SIZE, false);
		d.parts.awningPanel(g, NEXT_BOX[index], "NEXT");
		d.parts.awningPanel(g, HOLD_BOX[index], "HOLD");
		if (!remote)                   // 비추기만 할 때는 다음·홀드 블록을 알 수 없다
			previews(d, g);
		if (showItems)
			items(d, g);
		boardStatus(d, g);
	}

	private void scoreBoard(DesignPanel d, Graphics2D g) {
		Rectangle sb = SCORE_BOX[index];
		d.pen.box(g, sb, 15, Theme.CHALK, Theme.BROWN, 10, 19, Theme.SHADOW);
		d.pen.text(g, String.format("%,d", score()), sb.x + (double) SCORE_PAD, sb.y + 32.0, 48, Color.WHITE);
		d.pen.textRight(g, String.valueOf(lines()), sb.x + (double) sb.width - SCORE_PAD, sb.y + 51.0, 32, Color.WHITE);
	}

	private void previews(DesignPanel d, Graphics2D g) {
		GameBoard game = board.getGame();
		d.pen.preview(g, DesignPanel.below(NEXT_BOX[index], 16), game.nextType(), game.getNextColor());
		d.pen.preview(g, DesignPanel.below(HOLD_BOX[index], 16), game.holdType(), game.getHoldColor());
	}

	/** 손에 든 아이템 세 칸과 그 아래 한 줄. */
	private void items(DesignPanel d, Graphics2D g) {
		d.parts.awningPanel(g, ITEM_BOX[index], "ITEM");
		for (int i = 0; i < HAND_SIZE; i++)
			itemSlot(d, g, i);
		Rectangle box = ITEM_BOX[index];
		itemLabel(d, g, box.x + box.width / 2.0, box.y + (double) ITEM_LABEL_DROP);
	}

	/** 손패 한 칸. 방금 쓰거나 받은 칸은 노랗게 반짝이고, 고른 칸은 빨간 테두리다. */
	private void itemSlot(DesignPanel d, Graphics2D g, int slot) {
		Rectangle r = itemSlot(index, slot);
		boolean flash = noticeOn() && slot == noticeSlot;
		boolean chosen = controlled && slot == picked;
		Color border = chosen ? Theme.RED : Theme.DASH;
		d.pen.box(g, r, 12, flash ? Theme.YELLOW : Color.WHITE, border, chosen ? 5 : 3, 0, null);
		if (hand[slot] != null)
			d.pen.drawImage(g, DesignPainter.image(hand[slot].icon), centered(r, ITEM_ICON));
	}

	/** 칸 아래 한 줄: 알림이 떠 있으면 알림, 아니면 고른 아이템 이름. (상대 가방은 이름을 숨긴다) */
	private void itemLabel(DesignPanel d, Graphics2D g, double centerX, double top) {
		if (noticeOn()) {
			d.pen.textAt(g, notice, centerX, top, ITEM_SIZE, Theme.RED);
			return;
		}
		if (!controlled) {
			d.pen.textAt(g, "상대 가방", centerX, top, ITEM_SIZE, Theme.SUB_TEXT);
			return;
		}
		Attack chosen = hand[picked];
		if (chosen == null)
			d.pen.textAt(g, "-", centerX, top, ITEM_SIZE, Theme.SUB_TEXT);
		else
			d.pen.textAt(g, chosen.label, centerX, top, ITEM_SIZE, Theme.TEXT);
	}

	private static Rectangle centered(Rectangle slot, int size) {
		return new Rectangle(slot.x + (slot.width - size) / 2, slot.y + (slot.height - size) / 2, size, size);
	}

	/** 보드 위에 겹쳐 그리는 상태: 오른쪽 위 기믹 아이콘, 위 가운데 콤보(두 번째 연속 삭제부터). */
	private void boardStatus(DesignPanel d, Graphics2D g) {
		Rectangle box = BOARD_BOX[index];
		int n = board.getGame().getGimmick().activeIcons().size();
		int x = box.x + box.width - OVER_PAD - n * GIMMICK_ICON - Math.max(0, n - 1) * GIMMICK_GAP;
		d.parts.gimmickIcons(g, board.getGame().getGimmick(), x, box.y + OVER_PAD, GIMMICK_ICON, GIMMICK_GAP);

		int combo = combo();
		if (combo > 0)
			d.pen.textAt(g, combo + " COMBO", box.x + box.width / 2.0, box.y + (double) OVER_PAD, COMBO_SIZE, Theme.RED);
	}
}
