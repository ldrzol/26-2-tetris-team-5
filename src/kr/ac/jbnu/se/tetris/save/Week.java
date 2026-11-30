package kr.ac.jbnu.se.tetris.save;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;

/** 주간 랭킹이 쓰는 날짜 계산. 월요일 시작(ISO) 기준이다. */
final class Week {

	private Week() {
	}

	/** 그 날짜가 속한 주의 이름. (예: 2026-W42) */
	static String of(LocalDate date) {
		WeekFields w = WeekFields.ISO;
		return date.get(w.weekBasedYear()) + "-W"
				+ String.format("%02d", date.get(w.weekOfWeekBasedYear()));
	}

	static String current() {
		return of(LocalDate.now());
	}

	static String previous() {
		return of(LocalDate.now().minusWeeks(1));
	}

	/** 이번 주 마감(다음 월요일 0시)까지 남은 시간을 문구로. */
	static String deadlineText() {
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime end = now.toLocalDate()
				.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atStartOfDay();
		Duration left = Duration.between(now, end);
		return "주간 랭킹 마감까지 " + left.toDays() + "일 " + left.toHours() % 24 + "시간 " + left.toMinutes() % 60 + "분";
	}
}
