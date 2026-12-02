package kr.ac.jbnu.se.tetris.save;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 1인 모드 랭킹. 사용자 폴더의 작은 텍스트 파일에 줄 단위로 적어 둔다.
 *
 * 한 줄 = 이름,점수,날짜. 이름 안의 쉼표와 줄바꿈은 지워서 적는다.
 * 다른 사람 기록도 같은 파일의 다른 이름일 뿐이라 따로 둘 것이 없다.
 *
 * 기록은 한 PC 안의 파일 하나로 끝낸다. 여러 PC 기록을 한 표에 모으려면 서버가 따로 필요하다.
 */
public final class Ranking {

	/** 한 표에 남겨 두는 줄 수. */
	public static final int MAX = 10;

	/** 기록 한 줄. */
	public static final class Entry {
		public final String name;
		public final int score;
		public final String date;

		Entry(String name, int score, String date) {
			this.name = name;
			this.score = score;
			this.date = date;
		}
	}

	private Ranking() {
	}

	/** 점수 높은 순. 파일이 없거나 줄이 깨졌으면 읽히는 줄만 돌려준다. */
	public static List<Entry> load() {
		List<Entry> out = new ArrayList<>();
		for (String line : lines()) {
			String[] c = line.split(",", 3);
			if (c.length < 3)
				continue;
			try {
				out.add(new Entry(c[0], Integer.parseInt(c[1].trim()), c[2]));
			} catch (NumberFormatException ignored) {
				// 점수 자리가 숫자가 아닌 줄은 버린다
			}
		}
		sort(out);
		return out;
	}

	/**
	 * 기록을 넣고 전체 표 등수(1부터)를 돌려준다. MAX 밖이면 0.
	 * 파일은 자르지 않는다. 잘라 두면 예전 고득점에 밀려 이번 주 기록이 지워지고 주간 표가 빈다.
	 */
	// ponytail: 파일이 판마다 한 줄씩 계속 는다. 커지면 지난주 이전 + MAX 밖 줄을 지우기
	public static int add(String name, int score) {
		List<Entry> all = load();
		Entry mine = new Entry(clean(name), score, LocalDate.now().toString());
		all.add(mine);
		sort(all);
		save(all);
		int rank = all.indexOf(mine) + 1;
		return rank <= MAX ? rank : 0;
	}

	// 주간 랭킹
	public static String thisWeek() {
		return Week.current();
	}

	public static String lastWeek() {
		return Week.previous();
	}

	/** 그 주에 남은 기록만. (점수 순은 load() 가 이미 맞춰 준다) */
	public static List<Entry> inWeek(String week) {
		List<Entry> out = new ArrayList<>();
		for (Entry e : load()) {
			LocalDate d = dateOf(e);
			if (d != null && Week.of(d).equals(week))
				out.add(e);
		}
		return out;
	}

	/** 표에서 그 이름의 등수(1부터). 없으면 0. */
	public static int rankIn(List<Entry> list, String name) {
		for (int i = 0; i < list.size(); i++)
			if (list.get(i).name.equals(name))
				return i + 1;
		return 0;
	}

	/** 날짜 자리가 깨진 줄은 주간 표에서 빠진다. */
	private static LocalDate dateOf(Entry e) {
		try {
			return LocalDate.parse(e.date.trim());
		} catch (RuntimeException ignored) {
			return null;
		}
	}

	/** 이번 주 마감(다음 월요일 0시)까지 남은 시간. */
	public static String deadlineText() {
		return Week.deadlineText();
	}

	/** 점수 내림차순. 같은 점수면 먼저 기록한 쪽이 위다 (sort 가 안정 정렬이다). */
	private static void sort(List<Entry> list) {
		Collections.sort(list, (a, b) -> Integer.compare(b.score, a.score));
	}

	/** 파일에 적을 수 있는 이름으로 다듬는다. 화면 폭에 맞춰 길이도 자른다. */
	public static String clean(String name) {
		String s = name == null ? "" : name.replaceAll("[,\r\n]", " ").trim();
		if (s.isEmpty())
			return "이름없음";
		return s.length() > 12 ? s.substring(0, 12) : s;
	}

	private static List<String> lines() {
		return RankingFile.read();
	}

	private static void save(List<Entry> entries) {
		List<String> out = new ArrayList<>();
		for (Entry e : entries)
			out.add(e.name + "," + e.score + "," + e.date);
		RankingFile.write(out);
	}
}
