package kr.ac.jbnu.se.tetris.save;

import kr.ac.jbnu.se.tetris.item.Attack;
import kr.ac.jbnu.se.tetris.item.Box;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * 코인 보상표와 랭킹 파일 점검. 지갑 저장소(Preferences)는 건드리지 않고, 랭킹은 임시 파일만 쓴다.
 *
 * 실행: java -ea kr.ac.jbnu.se.tetris.save.SaveSelfCheck
 */
public final class SaveSelfCheck {

	/** 2026-10-12(월)~10-18(일)이 속한 주. */
	private static final String WEEK_42 = "2026-W42";

	private SaveSelfCheck() {
	}

	public static void main(String[] args) throws IOException {
		rewards();
		boxes();
		settlement();
		ranking();
		week();
		System.out.println("SaveSelfCheck: ok");
	}

	private static void rewards() {
		assert Rewards.forScore(0) == 0 : "0점이면 코인도 0";
		int justBelow = Rewards.CLEAR_SCORE - Rewards.SCORE_PER_COIN;
		assert Rewards.forScore(justBelow) == justBelow / Rewards.SCORE_PER_COIN : "클리어 전에는 보너스가 붙으면 안 된다";
		assert Rewards.forScore(Rewards.CLEAR_SCORE) == Rewards.CLEAR_SCORE / Rewards.SCORE_PER_COIN + Rewards.CLEAR_BONUS
				: "클리어 보너스가 빠졌다";
		assert Rewards.forLevel(3) == 3 * Rewards.COIN_PER_LEVEL : "레벨 보상";
		assert Rewards.forWeeklyRank(1) == 1000 && Rewards.forWeeklyRank(2) == 500 && Rewards.forWeeklyRank(3) == 500
				: "1~3위 보상이 표와 다르다";
		assert Rewards.forWeeklyRank(4) == 100 && Rewards.forWeeklyRank(Ranking.MAX) == 100 : "4~10위 보상이 표와 다르다";
		assert Rewards.forWeeklyRank(Ranking.MAX + 1) == 30 && Rewards.forWeeklyRank(0) == 30 : "참여 보상이 30이 아니다";
		assert Wallet.weeklyReward(1) == 1000 : "Wallet 이 보상표와 다르다";
	}

	private static void boxes() {
		int[] seen = new int[Attack.values().length];
		for (int i = 0; i < 3000; i++)
			for (Box box : Box.values()) {
				List<Attack> got = box.open();
				assert got.size() == box.picks : box.label + " 에서 나온 개수가 다르다: " + got.size();
				for (Attack a : got)
					seen[a.ordinal()]++;
			}
		for (int n : seen)
			assert n > 0 : "어느 상자에서도 안 나오는 아이템이 있다";
	}

	private static void settlement() {
		assert Rewards.forSettlement(-1, 0, 50) == 50 : "무승부는 참가비를 돌려받는다";
		assert Rewards.forSettlement(0, 0, 50) == 100 : "이기면 두 배";
		assert Rewards.forSettlement(1, 0, 50) == 0 : "지면 잃는다";
		assert Rewards.settlementText(0, 1, 50).startsWith("패배") : "진 쪽 문구";
		assert Rewards.settlementText(1, 1, 50).startsWith("승리") : "이긴 쪽 문구";
		assert Rewards.settlementText(-1, 0, 50).startsWith("무승부") : "비김 문구";
	}

	private static void ranking() throws IOException {
		// 모두가 쓸 수 있는 임시 폴더(/tmp) 대신 실행한 폴더에 잠깐 만들고 끝나면 지운다. (java:S5443)
		Path tmp = Paths.get("ranking-selfcheck.csv").toAbsolutePath();
		Files.deleteIfExists(tmp);
		System.setProperty("tetris.ranking", tmp.toString());

		assert Ranking.load().isEmpty() : "파일이 없으면 빈 표여야 한다";
		assert Ranking.add("나", 100) == 1 : "첫 기록은 1등";
		assert Ranking.add("남", 300) == 1 : "더 높은 점수가 1등";
		assert Ranking.add("또다른,사람\n", 200) == 2 : "쉼표/줄바꿈 이름도 2등으로 들어가야 한다";

		List<Ranking.Entry> all = Ranking.load();
		assert all.size() == 3 : "세 줄이어야 한다: " + all.size();
		assert all.get(0).score == 300 && all.get(2).score == 100 : "점수 내림차순이 아니다";
		assert all.get(1).name.indexOf(',') < 0 : "이름의 쉼표가 지워지지 않았다";

		for (int i = 0; i < Ranking.MAX; i++)
			Ranking.add("채우기" + i, 1000 + i);
		assert Ranking.add("꼴찌", 1) == 0 : "MAX 밖이면 등수가 0 이어야 한다";
		assert Ranking.load().size() == Ranking.MAX + 4 : "MAX 밖 기록도 파일에 남아야 주간 표가 안 빈다";
		assert Ranking.load().get(0).score == 1009 : "가장 높은 점수가 1등이 아니다";

		Files.deleteIfExists(tmp);
		Files.write(tmp, Arrays.asList("이번주,500," + LocalDate.now(),
				"지난주,900," + LocalDate.now().minusWeeks(1)), StandardCharsets.UTF_8);
		List<Ranking.Entry> week = Ranking.inWeek(Ranking.thisWeek());
		assert week.size() == 1 && week.get(0).name.equals("이번주") : "이번 주 표에 다른 주 기록이 섞였다: " + week.size();
		assert Ranking.rankIn(week, "이번주") == 1 : "등수가 1이 아니다";
		assert Ranking.rankIn(week, "없는사람") == 0 : "없는 이름인데 등수가 나왔다";
		Files.deleteIfExists(tmp);
	}

	private static void week() {
		assert Week.of(LocalDate.parse("2026-10-12")).equals(WEEK_42) : "월요일 주 번호가 틀렸다";
		assert Week.of(LocalDate.parse("2026-10-18")).equals(WEEK_42) : "같은 주의 일요일이 다른 주로 묶였다";
		assert !Week.of(LocalDate.parse("2026-10-19")).equals(WEEK_42) : "다음 주 월요일이 같은 주로 묶였다";
		assert Ranking.deadlineText().startsWith("주간 랭킹 마감까지") : "마감 안내 문구가 이상하다";
	}
}
