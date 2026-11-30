package kr.ac.jbnu.se.tetris.save;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** 랭킹 파일 읽기/쓰기. 줄 모양(이름,점수,날짜)은 Ranking 이 안다. 여기는 줄 단위로만 다룬다. */
final class RankingFile {

	private RankingFile() {
	}

	/** 저장 위치. 자가 점검이 진짜 파일을 건드리지 않도록 속성으로 바꿀 수 있다. */
	private static Path path() {
		String override = System.getProperty("tetris.ranking");
		return override != null ? Paths.get(override)
				: Paths.get(System.getProperty("user.home"), ".tetris-ranking.csv");
	}

	/** 파일이 없거나 못 읽으면 빈 목록. */
	static List<String> read() {
		try {
			Path f = path();
			return Files.exists(f) ? Files.readAllLines(f, StandardCharsets.UTF_8) : new ArrayList<String>();
		} catch (IOException e) {
			System.err.println("랭킹을 읽지 못했다: " + e);
			return new ArrayList<String>();
		}
	}

	/** 저장이 실패해도 게임은 계속 돌아가야 하므로 알리고 넘어간다. */
	static void write(List<String> lines) {
		try {
			Files.write(path(), lines, StandardCharsets.UTF_8);
		} catch (IOException e) {
			System.err.println("랭킹을 저장하지 못했다: " + e);
		}
	}
}
