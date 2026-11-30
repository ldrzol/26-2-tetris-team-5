package kr.ac.jbnu.se.tetris.rule;

import kr.ac.jbnu.se.tetris.game.GameBoard;

import java.util.Random;

/**
 * 숨은 레벨(다방향 테트리스)의 규칙. 판 네 개를 하나의 게임으로 묶는다.
 *
 * 한 판이라도 끝나면 전부 끝나고, 점수와 줄 수는 네 판을 합친다.
 */
public final class HiddenRule {

	/** 기믹을 하나 더 거는 간격(ms). */
	public static final int GIMMICK_MS = 8000;

	private HiddenRule() {
	}

	/** 네 판 중 하나라도 끝났는지. */
	public static boolean anyOver(GameBoard[] games) {
		for (GameBoard game : games)
			if (game.isGameOver())
				return true;
		return false;
	}

	public static int totalScore(GameBoard[] games) {
		int sum = 0;
		for (GameBoard game : games)
			sum += game.getScore();
		return sum;
	}

	public static int totalLines(GameBoard[] games) {
		int sum = 0;
		for (GameBoard game : games)
			sum += game.getLinesRemoved();
		return sum;
	}

	/** 기믹을 걸 판을 무작위로 고른다. */
	public static int pickGimmickBoard(int boardCount, Random random) {
		return random.nextInt(boardCount);
	}

	/** 결과 카드의 작은 줄들. */
	public static String[] stats(int totalLines) {
		return new String[] { "HIDDEN LEVEL", "Line  " + totalLines };
	}
}
