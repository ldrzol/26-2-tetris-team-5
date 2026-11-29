package kr.ac.jbnu.se.tetris.game;

import kr.ac.jbnu.se.tetris.item.Attack;
import kr.ac.jbnu.se.tetris.save.Wallet;

/**
 * 보드 한 판의 진행(타이머·고정 지연·입력·효과음). 화면이 아니다.
 *
 * 그리기는 ui.BoardView 가 한다. (R2: Board 가 JPanel 이면서 규칙 진행과 그리기를 같이 하던 것을 나눴다)
 * 다시 그려야 할 때는 onView 로 등록한 곳을 부른다.
 */
public class Board {

	private final GameBoard game = new GameBoard();  // 게임 규칙 담당
	private boolean isStarted = false;               // 게임 진행 중 여부
	private boolean isPaused = false;   // 일시정지 여부

	// 낙하, 기믹 1초, 숨김 기믹 다시 그리기 타이머
	private final GameClock clock = new GameClock(this::onFallTick, this::onGimmickSecond, this::onVisibilityTick);

	private final LineClearEffect flash;             // [flash] 줄 삭제 깜빡임 효과

	/** 레벨이 올랐을 때 알릴 곳. (화면이 '레벨 클리어' 덮개를 띄운다) */
	private java.util.function.IntConsumer onLevelUp = null;
	private Runnable onFever = null;

	// [소리] 직전 상태와 비교해서 줄 삭제 / 레벨업 / 게임 오버에 효과음을 낸다
	private int lastLines = 0, lastLevel = 1;
	private boolean lastOver = false;

	/** 보드가 다시 그려질 때 같이 갱신할 곳. (Hold/Next 를 그리는 바깥 패널) */
	private Runnable onRepaint = null;

	/** 이 보드를 그리는 화면. 상태가 바뀌면 다시 그려 달라고 부른다. */
	private Runnable onView = () -> { };

	private final LockDelay lockDelay = new LockDelay(this::onLockTimeout);

	public Board() {
		flash = new LineClearEffect(game, () -> isPaused, this::repaint, this::afterAction);   // [flash]
	}

	/** 타이머가 호출. 게임 규칙의 한 틱을 진행한 뒤 화면을 갱신한다. */
	private void onFallTick() {
		if (!isStarted || isPaused) return;
		game.tick();
		afterAction();
	}

	/** [기믹] INVISIBLE 이 첫 1초 뒤 정확히 사라지도록 짧은 간격으로 다시 그린다. 기믹이 켜져 있을 때만 그린다. */
	private void onVisibilityTick() {
		if (isStarted && !isPaused && !game.getGimmick().activeIcons().isEmpty()) repaint();
	}

	/** [기믹] 1초마다 호출. 일시정지 중이거나 게임이 안 돌면 무시한다. */
	private void onGimmickSecond() {
		if (!isStarted || isPaused) return;
		game.getGimmick().onSecond();
		afterAction();   // 칸이 사라지면 락 상태와 화면도 다시 맞춘다
	}

	/** 게임 시작(또는 재시작). */
	public void start() {
		if (isPaused)
			return;

		isStarted = true;
		flash.stop();                // [flash]
		clearLockState();
		lastLines = 0; lastLevel = 1; lastOver = false;   // [소리]
		game.reset();                // reset() 안에서 기믹도 초기화된다
		game.spawn();
		clock.startAll();
		afterAction();
	}

	/** 일시정지 상태를 지정한다. 대전 화면은 두 보드에 같은 값을 넘긴다. */
	public void setPaused(boolean paused) {
		if (!isStarted || isPaused == paused)
			return;

		isPaused = paused;
		if (isPaused) {
			clock.pauseFall();
			lockDelay.stop();
		} else {
			clock.resumeFall();
			syncLock();
		}
		repaint();
	}

	public void moveLeft() {
		if (canControl()) {
			if (game.moveLeft()) {
				resetLock();
				Sfx.play(Sfx.Sound.MOVE);
			}
			afterAction();
		}
	}

	public void moveRight() {
		if (canControl()) {
			if (game.moveRight()) {
				resetLock();
				Sfx.play(Sfx.Sound.MOVE);
			}
			afterAction();
		}
	}

	public void rotateRight() {
		if (canControl()) {
			if (game.rotateRight()) {
				resetLock();
				Sfx.play(Sfx.Sound.ROTATE);
			}
			afterAction();
		}
	}

	public void rotateLeft() {
		if (canControl()) {
			if (game.rotateLeft()) {
				resetLock();
				Sfx.play(Sfx.Sound.ROTATE);
			}
			afterAction();
		}
	}

	public void hardDrop() {
		if (canControl()) {
			clearLockState();
			game.hardDrop();
			Sfx.play(Sfx.Sound.DROP);
			afterAction();
		}
	}

	public void softDrop() {
		if (canControl()) {
			if (game.moveDown())
				game.addScore(1);   // 소프트 드롭: 칸마다 1점 (자동 낙하는 점수 없음)
			afterAction();
		}
	}

	public void hold(){
		if(canControl()){
			if (game.hold()) {
				clearLockState();
			}
			afterAction();
		}
	}

	/** 게임이 끝났거나, 일시정지 중이거나, 조작할 블록이 없으면 입력을 무시한다. */
	private boolean canControl() {
		return isStarted && !isPaused && !game.isGameOver()
				&& !game.isClearing() && game.currentType() != Tetrominoes.NoShape;
	}

	/** 게임 상태를 상태바와 타이머에 반영하고 화면을 다시 그린다. */
	private void afterAction() {
		playStateSounds();
		if (game.isGameOver()) {
			clock.stopAll();
			flash.stop();            // [flash]
			clearLockState();
			isStarted = false;
		} else {
			applyGimmickState();     // [기믹] 레벨에 맞는 기믹과 낙하 속도 반영
			flash.startIfNeeded();   // [flash]
			syncLock();
		}
		if (onRepaint != null)
			onRepaint.run();
		repaint();
	}

	/** [소리] 직전 상태와 달라진 것만 골라 효과음을 낸다. */
	private void playStateSounds() {
		if (game.getLinesRemoved() > lastLines) {
			int cleared = game.getLinesRemoved() - lastLines;
			lastLines = game.getLinesRemoved();
			Sfx.play(cleared >= 4 ? Sfx.Sound.TETRIS : Sfx.Sound.CLEAR);   // 테트리스(4줄)는 더 높고 길게
		}
		if (game.getLevel() > lastLevel) {
			int cleared = lastLevel;          // 방금 끝낸 레벨
			lastLevel = game.getLevel();
			Sfx.play(Sfx.Sound.LEVEL_UP);
			if (onLevelUp != null)
				onLevelUp.accept(cleared);
		}
		boolean fever = game.takeFever();   // [피버] 등록한 화면이 없으면 그냥 흘려보낸다
		if (fever && onFever != null)
			onFever.run();
		if (game.isGameOver() && !lastOver) {
			lastOver = true;
			Sfx.play(Sfx.Sound.GAME_OVER);
		}
	}

	/** 레벨이 올랐을 때 할 일을 등록한다. (끝낸 레벨 번호를 넘긴다) */
	public void onLevelUp(java.util.function.IntConsumer action) {
		this.onLevelUp = action;
	}

	/** [피버] 피버가 터졌을 때 할 일을 등록한다. 등록하지 않으면 피버가 없는 판이다. */
	public void onFever(Runnable action) {
		this.onFever = action;
	}

	/**
	 * [피버] 고른 블록을 다음 블록으로 넣고 점수 배수를 건다.
	 *
	 * 가방을 쓰는 useItem 과 달리 아이템을 소모하지 않는다.
	 */
	public void startFever(Tetrominoes shape) {
		game.setNext(shape);
		game.getGimmick().apply(Attack.SCORE_X2);
		afterAction();
	}

	/** 레벨 클리어 뒤 이어서 하기. 쌓인 블록만 비우고 점수·레벨은 유지한다. */
	public void clearStack() {
		flash.stop();
		clearLockState();
		game.clearStack();
		afterAction();
	}

	/** 가방에 있으면 아이템을 하나 써서 효과를 낸다. 1인 모드에서는 내 보드에 건다. */
	public boolean useItem(Attack item) {
		if (!isRunning() || game.isGameOver() || !Wallet.use(item))
			return false;

		switch (item) {
			case BOMB:
				game.explode();             // 쌓인 칸 하나를 무작위 모양으로 터뜨린다
				break;
			case SWAP:
				game.replaceCurrentPiece(game.nextType());   // 걸 기믹이 없어 그 자리에서 바꾼다
				break;
			default:
				game.getGimmick().apply(item);
				break;
		}
		Sfx.play(Sfx.Sound.ITEM);
		afterAction();
		return true;
	}

	/** [기믹] 레벨에 맞춰 기믹을 바꾸고, 낙하 간격(timer delay)을 다시 정한다. */
	private void applyGimmickState() {
		Gimmick gm = game.getGimmick();
		gm.applyLevel(game.getLevel());

		int delay = FallSpeed.delayFor(game.getLevel(), gm.speedFactor());
		clock.setFallDelay(delay);
	}

	/** 떨어지는 블록이 바로 아래로 몇 칸 더 내려갈 수 있는지. (고스트 자리) */
	public int dropDistance() {
		int drop = 0;
		while (canDrop(drop + 1))
			drop++;
		return drop;
	}

	private boolean canDrop(int d) {
		for (int i = 0; i < game.pieceCount(); i++) {
			int y = game.pieceY(i) - d;
			if (y < 0 || game.shapeAt(game.pieceX(i), y) != Tetrominoes.NoShape) {
				return false;
			}
		}
		return true;
	}

	private boolean isGrounded() {
		return game.currentType() != Tetrominoes.NoShape && !canDrop(1);
	}

	private void clearLockState() {
		lockDelay.clear();
	}

	private void onLockTimeout() {
		if (!canControl() || !isGrounded()) return;
		clearLockState();
		game.lockPiece();
		Sfx.play(Sfx.Sound.LOCK);
		afterAction();
	}

	/** 바닥에 닿아 있으면 락 타이머를 돌리고, 떠 있으면 멈춘다. */
	private void syncLock() {
		if (!canControl()) {
			lockDelay.stop();
			return;
		}
		if (isGrounded()) {
			lockDelay.start();
		} else {
			lockDelay.stop();
		}
	}

	/** 바닥에서 움직이면 락딜레이를 다시 준다. 단 LockDelay.reset 한도까지만. */
	private void resetLock() {
		lockDelay.reset();
	}

	public void onRepaint(Runnable action) {
		this.onRepaint = action;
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
		return flash;
	}

	public GameBoard getGame() {
		return game;
	}

	/** 현재 점수. (줄 삭제, 드롭, 콤보, 퍼펙트 클리어는 GameBoard 가 계산한다) */
	public int score() {
		return game.getScore();
	}

	public boolean isRunning() {
		return isStarted && !isPaused;
	}
}