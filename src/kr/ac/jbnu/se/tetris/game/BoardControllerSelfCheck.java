package kr.ac.jbnu.se.tetris.game;

import java.util.ArrayList;
import java.util.List;

/**
 * BoardController 를 화면(Board) 없이 시험한다. 상태바 글자와 다시 그리기를
 * 함수로 받으므로 JPanel, JLabel 없이 만들 수 있다.
 *
 * 실행: java kr.ac.jbnu.se.tetris.game.BoardControllerSelfCheck
 */
public final class BoardControllerSelfCheck {

    private static int failures = 0;

    private BoardControllerSelfCheck() {
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            failures++;
            System.out.println("실패: " + message);
        }
    }

    public static void main(String[] args) {
        notRunningBeforeStart();
        statusAndPause();
        pausedInputIgnored();
        softDropScoresOnePoint();
        gameOverStopsControl();
        restartResets();
        System.out.println(failures == 0 ? "BoardControllerSelfCheck: 통과" : "BoardControllerSelfCheck: 실패 " + failures);
        System.exit(failures == 0 ? 0 : 1);
    }

    /** 만든 직후 상태: 낙하 타이머는 돌지 않고, 시작 전 입력은 무시된다. */
    private static BoardController create(GameBoard game, List<String> statusLog, int[] repaints) {
        return new BoardController(game, statusLog::add, () -> repaints[0]++);
    }

    private static void notRunningBeforeStart() {
        GameBoard game = new GameBoard();
        BoardController c = create(game, new ArrayList<>(), new int[1]);
        check(!c.isRunning(), "시작 전에는 진행 중이 아니어야 한다");
        c.moveLeft();
        c.hardDrop();
        c.hold();
        c.setPaused(true);
        check(!c.isRunning(), "시작 전 입력과 일시정지는 무시돼야 한다");
    }

    private static void statusAndPause() {
        GameBoard game = new GameBoard();
        List<String> log = new ArrayList<>();
        int[] repaints = new int[1];
        BoardController c = create(game, log, repaints);
        c.start();
        check(c.isRunning(), "start 뒤에는 진행 중이어야 한다");
        check("0".equals(log.get(log.size() - 1)), "시작하면 상태바에 지운 줄 수(0)가 나와야 한다");
        check(repaints[0] > 0, "시작하면 다시 그리기를 요청해야 한다");

        c.setPaused(true);
        check(!c.isRunning(), "일시정지하면 진행 중이 아니어야 한다");
        check("paused".equals(log.get(log.size() - 1)), "일시정지하면 상태바에 paused");
        c.setPaused(false);
        check(c.isRunning(), "일시정지를 풀면 다시 진행 중이어야 한다");
        check("0".equals(log.get(log.size() - 1)), "일시정지를 풀면 상태바가 줄 수로 돌아와야 한다");
        c.setPaused(true);
        c.start();
        check(!c.isRunning(), "일시정지 중 start 는 무시돼야 한다");
    }

    private static void pausedInputIgnored() {
        GameBoard game = new GameBoard();
        BoardController c = create(game, new ArrayList<>(), new int[1]);
        c.start();
        c.setPaused(true);
        int x = game.pieceX(0);
        int y = game.pieceY(0);
        c.moveLeft();
        c.rotateRight();
        c.softDrop();
        c.hardDrop();
        c.hold();
        check(game.pieceX(0) == x && game.pieceY(0) == y, "일시정지 중 입력은 블록을 움직이면 안 된다");
    }

    private static void softDropScoresOnePoint() {
        GameBoard game = new GameBoard();
        BoardController c = create(game, new ArrayList<>(), new int[1]);
        c.start();
        int before = game.getScore();
        int y = game.pieceY(0);
        c.softDrop();
        check(game.pieceY(0) == y - 1, "소프트 드롭은 한 칸 내려야 한다");
        check(game.getScore() == before + 1, "소프트 드롭은 한 칸에 1점");
    }

    private static void gameOverStopsControl() {
        GameBoard game = new GameBoard();
        List<String> log = new ArrayList<>();
        BoardController c = create(game, log, new int[1]);
        c.start();
        for (int i = 0; i < 200 && !game.isGameOver(); i++) {
            c.hardDrop();
        }
        check(game.isGameOver(), "계속 쌓으면 게임이 끝나야 한다");
        check(!c.isRunning(), "게임이 끝나면 진행 중이 아니어야 한다");
        check("game over".equals(log.get(log.size() - 1)), "게임이 끝나면 상태바에 game over");
        int score = game.getScore();
        c.hardDrop();
        c.softDrop();
        check(game.getScore() == score, "게임이 끝난 뒤 입력은 무시돼야 한다");
    }

    private static void restartResets() {
        GameBoard game = new GameBoard();
        List<String> log = new ArrayList<>();
        BoardController c = create(game, log, new int[1]);
        c.start();
        for (int i = 0; i < 200 && !game.isGameOver(); i++) {
            c.hardDrop();
        }
        c.start();
        check(c.isRunning(), "게임이 끝난 뒤 start 하면 다시 진행돼야 한다");
        check(game.getScore() == 0 && game.getLevel() == 1, "다시 시작하면 점수와 레벨이 처음으로 돌아가야 한다");
        check("0".equals(log.get(log.size() - 1)), "다시 시작하면 상태바가 0");
    }
}
