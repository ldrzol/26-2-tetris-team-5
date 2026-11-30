package kr.ac.jbnu.se.tetris.save;

import java.awt.event.KeyEvent;

/**
 * Settings 를 점검한다. (예전에 Settings.main 에 있던 점검을 옮기고 늘렸다)
 *
 * 실행: java kr.ac.jbnu.se.tetris.save.SettingsSelfCheck
 */
public final class SettingsSelfCheck {

	private static int failures = 0;

	private SettingsSelfCheck() {
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			failures++;
			System.out.println("실패: " + message);
		}
	}

	public static void main(String[] args) {
		Settings.resetKeys();
		copiesDoNotLeak();
		keyTableIsValidated();
		singleKeyAndReset();
		volumeIsClamped();
		togglesAndName();
		Settings.resetKeys();
		System.out.println(failures == 0 ? "SettingsSelfCheck: 통과" : "SettingsSelfCheck: 실패 " + failures);
		System.exit(failures == 0 ? 0 : 1);
	}

	/** 밖으로 내준 표를 고쳐도 설정과 기본값이 바뀌지 않는다. */
	private static void copiesDoNotLeak() {
		int[][] mine = Settings.keysCopy();
		mine[Settings.LEFT][0] = KeyEvent.VK_Z;
		check(Settings.key(Settings.LEFT, 0) == KeyEvent.VK_A, "keysCopy 를 고치니 설정이 바뀜");
		int[][] defaults = Settings.defaultKeys();
		defaults[Settings.LEFT][0] = KeyEvent.VK_Z;
		check(Settings.defaultKeys()[Settings.LEFT][0] == KeyEvent.VK_A, "defaultKeys 를 고치니 기본값이 바뀜");
		check(Settings.keysCopy().length == Settings.ACTION_COUNT, "조작키 줄 수가 동작 수와 다름");
		check(Settings.keysCopy()[0].length == Settings.PLAYERS, "조작키 열 수가 사람 수와 다름");

		int[][] table = Settings.keysCopy();
		Settings.setKeys(table);
		table[Settings.LEFT][0] = KeyEvent.VK_Z;
		check(Settings.key(Settings.LEFT, 0) == KeyEvent.VK_A, "setKeys 로 넣은 표를 나중에 고치니 설정이 바뀜");
	}

	private static void keyTableIsValidated() {
		try {
			Settings.setKeys(new int[Settings.ACTION_COUNT - 1][Settings.PLAYERS]);
			check(false, "줄 수가 모자란 표를 받아들임");
		} catch (IllegalArgumentException expected) {
			// 거부하는 것이 맞다
		}
		try {
			Settings.setKeys(new int[Settings.ACTION_COUNT][1]);
			check(false, "열 수가 모자란 표를 받아들임");
		} catch (IllegalArgumentException expected) {
			// 거부하는 것이 맞다
		}
		check(Settings.key(Settings.LEFT, 0) == KeyEvent.VK_A, "거부한 표가 설정을 바꿨음");
	}

	private static void singleKeyAndReset() {
		Settings.setKey(Settings.LEFT, 0, KeyEvent.VK_U);
		check(Settings.key(Settings.LEFT, 0) == KeyEvent.VK_U, "setKey 가 안 먹음");
		check(Settings.defaultKeys()[Settings.LEFT][0] == KeyEvent.VK_A, "setKey 가 기본값까지 바꿈");
		Settings.resetKeys();
		check(Settings.key(Settings.LEFT, 0) == KeyEvent.VK_A, "resetKeys 가 기본값으로 안 돌림");
		check("왼쪽 이동".equals(Settings.actionName(Settings.LEFT)), "동작 이름이 다름");
	}

	private static void volumeIsClamped() {
		int before = Settings.sfx();
		Settings.setSfx(150);
		check(Settings.sfx() == 100, "볼륨 상한: " + Settings.sfx());
		Settings.setSfx(-5);
		check(Settings.sfx() == 0, "볼륨 하한: " + Settings.sfx());
		Settings.setSfx(40);
		check(Settings.sfx() == 40, "볼륨 보통 값: " + Settings.sfx());
		Settings.setSfx(before);
	}

	private static void togglesAndName() {
		boolean ghost = Settings.ghost();
		Settings.setGhost(!ghost);
		check(Settings.ghost() == !ghost, "고스트 설정이 안 바뀜");
		Settings.setGhost(ghost);
		boolean grid = Settings.grid();
		Settings.setGrid(!grid);
		check(Settings.grid() == !grid, "그리드 설정이 안 바뀜");
		Settings.setGrid(grid);

		String name = Settings.playerName();
		Settings.setPlayerName(null);
		check(name.equals(Settings.playerName()), "null 이름을 받아들임");
		Settings.setPlayerName("TESTER");
		check("TESTER".equals(Settings.playerName()), "이름이 안 바뀜");
		Settings.setPlayerName(name);
	}
}
