package kr.ac.jbnu.se.tetris.rule;

/**
 * 대전 한 판의 결과와, 그에 따른 참가비 정산.
 *
 * 한쪽만 끝났으면 남은 쪽이 이기고, 둘 다 끝났거나 둘 다 안 끝났으면(시간 종료) 점수로 가른다.
 */
public enum VersusOutcome {

	WIN("YOU WIN"), LOSE("YOU LOSE"), DRAW("DRAW");

	/** 한 판 제한 시간(초). 5분. */
	public static final int TIME_LIMIT = 300;

	private final String title;

	VersusOutcome(String title) {
		this.title = title;
	}

	/** 결과 화면 제목. 예) "YOU WIN" */
	public String title() {
		return title;
	}

	/**
	 * 왼쪽(나) 기준의 결과를 정한다.
	 *
	 * @param playerOver 왼쪽이 끝났는지
	 * @param rivalLost  오른쪽이 끝났는지
	 */
	public static VersusOutcome decide(boolean playerOver, boolean rivalLost, int mine, int theirs) {
		if (playerOver && !rivalLost)
			return LOSE;
		if (rivalLost && !playerOver)
			return WIN;
		if (mine > theirs)
			return WIN;
		return mine < theirs ? LOSE : DRAW;
	}

	/** 이긴 사람이 참가비를 두 배로 받고, 비기면 돌려받고, 지면 걸어 둔 참가비를 잃는다. */
	public int payout(int fee) {
		switch (this) {
			case WIN:  return fee * 2;
			case DRAW: return fee;
			default:   return 0;
		}
	}

	/** 보드마다 적는 결과. 예) 왼쪽이 지면 {"LOSE", "WIN"}. */
	public String[] sides() {
		switch (this) {
			case WIN:  return new String[] { "WIN", "LOSE" };
			case LOSE: return new String[] { "LOSE", "WIN" };
			default:   return new String[] { "DRAW", "DRAW" };
		}
	}
}
