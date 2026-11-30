package kr.ac.jbnu.se.tetris.save;

/**
 * 코인 보상표. 저장소를 건드리지 않는 계산만 모았다.
 *
 * Wallet 은 얼마를 줄지 여기서 물어보고, 지갑에 넣고 저장하는 일만 한다.
 */
final class Rewards {

	/** 이 점수를 넘기면 클리어로 치고 보너스 코인을 준다. */
	static final int CLEAR_SCORE = 3000;
	static final int CLEAR_BONUS = 500;

	/** 점수 이만큼마다 코인 1개. */
	static final int SCORE_PER_COIN = 100;

	/** 레벨 하나를 깰 때마다 주는 코인. */
	static final int COIN_PER_LEVEL = 100;

	private Rewards() {
	}

	/** 점수로 받는 코인. (클리어하면 보너스가 붙는다) */
	static int forScore(int score) {
		return score / SCORE_PER_COIN + (cleared(score) ? CLEAR_BONUS : 0);
	}

	static boolean cleared(int score) {
		return score >= CLEAR_SCORE;
	}

	/** 레벨 클리어 보상. 레벨이 높을수록 많이 준다. */
	static int forLevel(int level) {
		return COIN_PER_LEVEL * level;
	}

	/** 주간 랭킹 보상. 랭킹 화면의 표와 같은 값이다. */
	static int forWeeklyRank(int rank) {
		if (rank == 1)
			return 1000;
		if (rank >= 2 && rank <= 3)
			return 500;
		if (rank >= 4 && rank <= Ranking.MAX)
			return 100;
		return 30;      // 참여
	}

	/**
	 * 땅따먹기 참가비 정산으로 돌려받는 코인.
	 * winner: 0=P1, 1=P2, -1=무승부. me: 나는 P1(0) 또는 P2(1).
	 */
	static int forSettlement(int winner, int me, int fee) {
		if (winner == -1)
			return fee;
		return winner == me ? fee * 2 : 0;
	}

	/** 정산 결과 문구. */
	static String settlementText(int winner, int me, int fee) {
		if (winner == -1)
			return "무승부 - 참가비를 돌려받았습니다";
		if (winner == me)
			return "승리! 참가비 " + fee + " 코인을 받았습니다";
		return "패배 - 참가비 " + fee + " 코인을 잃었습니다";
	}
}
