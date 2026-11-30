package kr.ac.jbnu.se.tetris.game;

import java.util.function.IntConsumer;

/**
 * 보드 한 판. 화면이 아니다.
 *
 * R2(1인): 조작·타이머·고정 지연·효과음은 BoardController 가 맡는다.
 * R2(UI) : 그리기는 ui.BoardView 가 맡는다. 다시 그려야 할 때는 onView 로 등록한 곳을 부른다.
 * 여기는 둘을 이어 주고, 화면 쪽이 쓰던 메서드 이름을 그대로 유지한다.
 */
public class Board {

	private final GameBoard game = new GameBoard();  // 게임 규칙 담당
	private final BoardController controller;        // 조작, 타이머, 락 딜레이, 효과음 담당

	/** 이 보드를 그리는 화면. 상태가 바뀌면 다시 그려 달라고 부른다. */
	private Runnable onView = () -> { };

	public Board() {
		// 상태바 글자는 쓰는 화면이 없어서 버린다
		controller = new BoardController(game, text -> { }, this::repaint);
	}

	/** 게임 시작(또는 재시작). */
	public void start() {
		controller.start();
	}

	/** 일시정지 상태를 지정한다. 대전 화면은 두 보드에 같은 값을 넘긴다. */
	public void setPaused(boolean paused) {
		controller.setPaused(paused);
	}

	public void moveLeft() {
		controller.moveLeft();
	}

	public void moveRight() {
		controller.moveRight();
	}

	public void rotateRight() {
		controller.rotateRight();
	}

	public void rotateLeft() {
		controller.rotateLeft();
	}

	public void hardDrop() {
		controller.hardDrop();
	}

	public void softDrop() {
		controller.softDrop();
	}

	public void hold() {
		controller.hold();
	}

	/** 레벨이 올랐을 때 할 일을 등록한다. (끝낸 레벨 번호를 넘긴다) */
	public void onLevelUp(IntConsumer action) {
		controller.onLevelUp(action);
	}

	/** [피버] 피버가 터졌을 때 할 일을 등록한다. 등록하지 않으면 피버가 없는 판이다. */
	public void onFever(Runnable action) {
		controller.onFever(action);
	}

	/** [피버] 고른 블록을 다음 블록으로 넣고 점수 배수를 건다. */
	public void startFever(Tetrominoes shape) {
		controller.startFever(shape);
	}

	/** 레벨 클리어 뒤 이어서 하기. 쌓인 블록만 비우고 점수·레벨은 유지한다. */
	public void clearStack() {
		controller.clearStack();
	}

	/** 보드가 다시 그려질 때 같이 갱신할 곳. (Hold/Next 를 그리는 바깥 패널) */
	public void onRepaint(Runnable action) {
		controller.onRepaint(action);
	}

	/** 이 보드를 그리는 화면을 등록한다. (ui.BoardView 가 부른다) */
	public void onView(Runnable repaint) {
		this.onView = repaint;
	}

	/** 화면에 다시 그려 달라고 한다. */
	public void repaint() {
		onView.run();
	}

	/** [flash] 줄 삭제 깜빡임. 그리는 화면이 읽어 간다. */
	public LineClearEffect flash() {
		return controller.flash();
	}

	/** 떨어지는 블록이 바로 아래로 몇 칸 더 내려갈 수 있는지. (고스트 자리) */
	public int dropDistance() {
		return game.dropDistance();
	}

	public GameBoard getGame() {
		return game;
	}

	/** 현재 점수. (줄 삭제, 드롭, 콤보, 퍼펙트 클리어는 GameBoard 가 계산한다) */
	public int score() {
		return game.getScore();
	}

	public boolean isRunning() {
		return controller.isRunning();
	}
}
