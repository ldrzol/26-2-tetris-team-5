package kr.ac.jbnu.se.tetris.game;

import java.awt.Graphics;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import kr.ac.jbnu.se.tetris.item.Attack;

/**
 * 판 하나의 진행을 맡는다. 화면(Board)은 그리기만 하고, 조작·타이머·락 딜레이·효과음·
 * 상태바 글자는 모두 여기서 처리한다.
 *
 * 화면 부품(JPanel, JLabel)을 직접 모르고, 글자와 다시 그리기는 생성할 때 받은
 * 함수로만 내보낸다. 그래서 화면 없이도 만들어 시험할 수 있다.
 */
public class BoardController {

    private final GameBoard game;
    private final Consumer<String> status;     // 상태바에 쓸 글자를 받는 곳
    private final Runnable repaint;            // 판을 다시 그리라고 알리는 곳

    private final GameSounds sounds = new GameSounds();
    private final LockDelay lockDelay = new LockDelay(this::onLockTimeout);
    // 낙하, 기믹 1초, 숨김 기믹 다시 그리기 타이머
    private final GameClock clock = new GameClock(this::onFallTick, this::onGimmickSecond, this::onVisibilityTick);
    private final LineClearEffect flash;       // [flash] 줄 삭제 깜빡임 효과

    private boolean started = false;           // 게임 진행 중 여부
    private boolean paused = false;            // 일시정지 여부

    /** 레벨이 올랐을 때 알릴 곳. (화면이 '레벨 클리어' 덮개를 띄운다) */
    private IntConsumer onLevelUp = null;
    private Runnable onFever = null;
    /** 판이 다시 그려질 때 같이 갱신할 곳. (Hold/Next 를 그리는 바깥 패널) */
    private Runnable onRepaint = null;

    public BoardController(GameBoard game, Consumer<String> status, Runnable repaint) {
        this.game = game;
        this.status = status;
        this.repaint = repaint;
        this.flash = new LineClearEffect(game, () -> paused, repaint, this::afterAction);   // [flash]
    }

    // ---------------------------------------------------------------- 시작과 멈춤

    /** 게임 시작(또는 재시작). */
    public void start() {
        if (paused)
            return;

        started = true;
        flash.stop();                // [flash]
        clearLockState();
        sounds.reset();              // [소리]
        game.reset();                // reset() 안에서 기믹도 초기화된다
        game.spawn();
        clock.startAll();
        afterAction();
    }

    /** 일시정지 상태를 지정한다. 대전 화면은 두 보드에 같은 값을 넘긴다. */
    public void setPaused(boolean paused) {
        if (!started || this.paused == paused)
            return;

        this.paused = paused;
        if (paused) {
            clock.pauseFall();
            lockDelay.stop();
            status.accept("paused");
        } else {
            clock.resumeFall();
            syncLock();
            status.accept(String.valueOf(game.getLinesRemoved()));
        }
        repaint.run();
    }

    public boolean isRunning() {
        return started && !paused;
    }

    // ---------------------------------------------------------------- 조작

    public void moveLeft() {
        if (canControl()) {
            if (game.moveLeft()) {
                resetLock();
                sounds.move();
            }
            afterAction();
        }
    }

    public void moveRight() {
        if (canControl()) {
            if (game.moveRight()) {
                resetLock();
                sounds.move();
            }
            afterAction();
        }
    }

    public void rotateRight() {
        if (canControl()) {
            if (game.rotateRight()) {
                resetLock();
                sounds.rotate();
            }
            afterAction();
        }
    }

    public void rotateLeft() {
        if (canControl()) {
            if (game.rotateLeft()) {
                resetLock();
                sounds.rotate();
            }
            afterAction();
        }
    }

    public void hardDrop() {
        if (canControl()) {
            clearLockState();
            game.hardDrop();
            sounds.drop();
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

    public void hold() {
        if (canControl()) {
            if (game.hold()) {
                clearLockState();
            }
            afterAction();
        }
    }

    /** [피버] 고른 블록을 다음 블록으로 넣고 점수 배수를 건다. 아이템 가방은 건드리지 않는다. */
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

    /** 게임이 끝났거나, 일시정지 중이거나, 조작할 블록이 없으면 입력을 무시한다. */
    private boolean canControl() {
        return started && !paused && !game.isGameOver()
                && !game.isClearing() && game.currentType() != Tetrominoes.NoShape;
    }

    // ---------------------------------------------------------------- 알림 등록

    /** 레벨이 올랐을 때 할 일을 등록한다. (끝낸 레벨 번호를 넘긴다) */
    public void onLevelUp(IntConsumer action) {
        this.onLevelUp = action;
    }

    /** [피버] 피버가 터졌을 때 할 일을 등록한다. 등록하지 않으면 피버가 없는 판이다. */
    public void onFever(Runnable action) {
        this.onFever = action;
    }

    public void onRepaint(Runnable action) {
        this.onRepaint = action;
    }

    // ---------------------------------------------------------------- 그리기 도움

    /** [flash] 줄 삭제 깜빡임을 그린다. 화면(Board)이 자기 그림 위에 얹을 때 부른다. */
    public void drawClearEffect(Graphics g, int boardTop, int squareWidth, int squareHeight) {
        flash.draw(g, boardTop, squareWidth, squareHeight);
    }

    // ---------------------------------------------------------------- 진행

    /** 타이머가 호출. 게임 규칙의 한 틱을 진행한 뒤 화면을 갱신한다. */
    private void onFallTick() {
        if (!started || paused) return;
        game.tick();
        afterAction();
    }

    /** [기믹] INVISIBLE 이 첫 1초 뒤 정확히 사라지도록 짧은 간격으로 다시 그린다. 기믹이 켜져 있을 때만 그린다. */
    private void onVisibilityTick() {
        if (started && !paused && !game.getGimmick().activeIcons().isEmpty()) repaint.run();
    }

    /** [기믹] 1초마다 호출. 일시정지 중이거나 게임이 안 돌면 무시한다. */
    private void onGimmickSecond() {
        if (!started || paused) return;
        game.getGimmick().onSecond();
        afterAction();   // 칸이 사라지면 락 상태와 화면도 다시 맞춘다
    }

    /** 게임 상태를 상태바와 타이머에 반영하고 화면을 다시 그린다. */
    private void afterAction() {
        notifyStateChanges();
        if (game.isGameOver()) {
            clock.stopAll();
            flash.stop();            // [flash]
            clearLockState();
            started = false;
            status.accept("game over");
        } else {
            applyGimmickState();     // [기믹] 레벨에 맞는 기믹과 낙하 속도 반영
            status.accept(paused ? "paused" : String.valueOf(game.getLinesRemoved()));
            flash.startIfNeeded();   // [flash]
            syncLock();
        }
        if (onRepaint != null)
            onRepaint.run();
        repaint.run();
    }

    /** 소리를 내고, 레벨업과 피버를 등록한 화면에 알린다. */
    private void notifyStateChanges() {
        int clearedLevel = sounds.observe(game);
        if (clearedLevel > 0 && onLevelUp != null)
            onLevelUp.accept(clearedLevel);
        boolean fever = game.takeFever();   // [피버] 등록한 화면이 없으면 그냥 흘려보낸다
        if (fever && onFever != null)
            onFever.run();
    }

    /** [기믹] 레벨에 맞춰 기믹을 바꾸고, 낙하 간격(timer delay)을 다시 정한다. */
    private void applyGimmickState() {
        Gimmick gm = game.getGimmick();
        gm.applyLevel(game.getLevel());
        clock.setFallDelay(FallSpeed.delayFor(game.getLevel(), gm.speedFactor()));
    }

    // ---------------------------------------------------------------- 락 딜레이

    private boolean isGrounded() {
        return game.currentType() != Tetrominoes.NoShape && game.dropDistance() == 0;
    }

    private void clearLockState() {
        lockDelay.clear();
    }

    private void onLockTimeout() {
        if (!canControl() || !isGrounded()) return;
        clearLockState();
        game.lockPiece();
        sounds.lock();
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
}
