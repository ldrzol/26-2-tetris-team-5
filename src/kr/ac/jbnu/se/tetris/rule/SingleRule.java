package kr.ac.jbnu.se.tetris.rule;

/** 1인 모드의 규칙. 화면(SinglePanel)은 이 결정을 따라 덮개를 띄우고 화면을 옮기기만 한다. */
public final class SingleRule {

	/** 이 레벨을 깨면 숨은 레벨(다방향 테트리스)이 열린다. */
	public static final int HIDDEN_LEVEL = 5;

	/** 레벨을 깬 다음에 일어나는 일. */
	public enum AfterClear { NEXT_LEVEL, HIDDEN_LEVEL }

	private SingleRule() {
	}

	/** 방금 깬 레벨 다음에 무엇이 오는지. */
	public static AfterClear afterLevelClear(int clearedLevel) {
		return clearedLevel >= HIDDEN_LEVEL ? AfterClear.HIDDEN_LEVEL : AfterClear.NEXT_LEVEL;
	}

	/** 다음 레벨이 시작될 때 띄우는 안내. */
	public static String levelStartNotice(int clearedLevel) {
		return "LEVEL " + (clearedLevel + 1) + " 시작!";
	}

	/** 피버가 시작될 때 띄우는 안내. */
	public static String feverNotice() {
		return "FEVER! 잠시 점수 2배";
	}

	/** 결과 카드의 작은 줄들: 걸린 시간, 레벨, 지운 줄 수. */
	public static String[] stats(String timeText, int level, int lines) {
		return new String[] { timeText, "Level " + level, "Line  " + lines };
	}
}
