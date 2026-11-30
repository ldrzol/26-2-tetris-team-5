package kr.ac.jbnu.se.tetris.save;

import java.awt.event.KeyEvent;

/**
 * 환경 설정 값. 화면을 새로 만들어도 남아 있어야 하므로 한 곳에 모아 둔다.
 *
 * 값은 모두 private 이고, 읽고 쓰는 메서드로만 다룬다. 값을 바꾸는 쪽이 범위를 어기거나
 * 조작키 표를 통째로 바꿔치기해도 여기서 막는다. 조작키 표는 밖으로 내줄 때 사본을 준다.
 *
 * SettingsScreen 이 사본을 고치고, '저장하기' 를 누를 때만 여기로 옮겨 적는다.
 * 값은 메모리에만 둔다. 프로그램을 다시 켜도 남기려면 Preferences 로 옮겨야 한다.
 */
public final class Settings {

	/** 조작키 표의 줄 이름. 순서가 keys 의 줄 순서다. */
	private static final String[] ACTIONS = { "왼쪽 이동", "오른쪽 이동", "시계 회전", "반시계 회전", "소프트 드롭", "하드 드롭", "홀드" };

	/** ACTIONS 의 줄 번호. GameKeys 가 이 번호로 동작을 연결한다. */
	public static final int LEFT = 0, RIGHT = 1, ROTATE_CW = 2, ROTATE_CCW = 3, SOFT_DROP = 4, HARD_DROP = 5, HOLD = 6;

	/** 조작키 표의 줄 수. */
	public static final int ACTION_COUNT = ACTIONS.length;

	/** 조작키 표의 열 수. (1p, 2p) */
	public static final int PLAYERS = 2;

	/**
	 * [동작][0] = 1p, [동작][1] = 2p.
	 *
	 * 한 화면 2인에서 손이 겹치지 않게 1p 는 왼손(WASD 쪽, 왼쪽 보드), 2p 는 오른손(방향키 쪽, 오른쪽 보드)만 쓴다.
	 *   1p: A/D 이동, W 시계 회전, Q 반시계 회전, S 소프트 드롭, E 하드 드롭, R 홀드
	 *   2p: ←/→ 이동, ↑ 시계 회전, / 반시계 회전, ↓ 소프트 드롭, Enter 하드 드롭, . 홀드
	 * 혼자 할 때는 예전 배치(방향키, Z 반시계, X 시계, C·Shift 홀드, Space 하드 드롭)도 보조 키로 된다. (ui.GameKeys)
	 */
	private static final int[][] DEFAULT_KEYS = {
			{ KeyEvent.VK_A, KeyEvent.VK_LEFT },
			{ KeyEvent.VK_D, KeyEvent.VK_RIGHT },
			{ KeyEvent.VK_W, KeyEvent.VK_UP },
			{ KeyEvent.VK_Q, KeyEvent.VK_SLASH },
			{ KeyEvent.VK_S, KeyEvent.VK_DOWN },
			{ KeyEvent.VK_E, KeyEvent.VK_ENTER },
			{ KeyEvent.VK_R, KeyEvent.VK_PERIOD },
	};

	public static final int DEFAULT_VOLUME = 70;
	public static final boolean DEFAULT_GHOST = true, DEFAULT_GRID = false;

	private static final int MAX_VOLUME = 100;

	/** 랭킹에 적을 이름. 게임이 끝날 때 물어보고, 다음 판의 기본값으로 남는다. */
	private static String playerName = System.getProperty("user.name", "PLAYER");

	private static int sfx = DEFAULT_VOLUME;   // 배경음악은 없다. 효과음 볼륨만 쓴다
	private static boolean ghost = DEFAULT_GHOST;
	private static boolean grid = DEFAULT_GRID;
	private static int[][] keys = copy(DEFAULT_KEYS);

	private Settings() {
	}

	// ---------------------------------------------------------------- 이름, 소리, 표시

	public static String playerName() {
		return playerName;
	}

	/** null 은 무시한다. 비어 있지 않은지는 부르는 쪽(Ranking.clean)이 다듬는다. */
	public static void setPlayerName(String name) {
		if (name != null)
			playerName = name;
	}

	/** 효과음 볼륨. 0 ~ 100. */
	public static int sfx() {
		return sfx;
	}

	/** 범위(0 ~ 100)를 벗어나면 가까운 끝으로 맞춘다. */
	public static void setSfx(int volume) {
		sfx = Math.max(0, Math.min(MAX_VOLUME, volume));
	}

	public static boolean ghost() {
		return ghost;
	}

	public static void setGhost(boolean on) {
		ghost = on;
	}

	public static boolean grid() {
		return grid;
	}

	public static void setGrid(boolean on) {
		grid = on;
	}

	/** 설정 화면의 '저장하기'. 화면이 값을 하나씩 바꾸지 않고 여기서 한 번에 옮겨 적는다. */
	public static void apply(int sfxVolume, boolean showGhost, boolean showGrid, int[][] keyTable) {
		setSfx(sfxVolume);
		setGhost(showGhost);
		setGrid(showGrid);
		setKeys(keyTable);
	}

	// ---------------------------------------------------------------- 조작키

	/** 조작키 표의 action 번째 줄 이름. */
	public static String actionName(int action) {
		return ACTIONS[action];
	}

	/** player(0 = 1p, 1 = 2p)가 action 에 쓰는 키 코드. */
	public static int key(int action, int player) {
		return keys[action][player];
	}

	/** 조작키 표 전체의 사본. 고쳐도 설정에는 영향이 없다. */
	public static int[][] keysCopy() {
		return copy(keys);
	}

	/** 기본 조작키 표의 사본. */
	public static int[][] defaultKeys() {
		return copy(DEFAULT_KEYS);
	}

	/** 조작키 표 전체를 사본으로 바꾼다. 줄 수와 열 수가 다르면 거부한다. */
	public static void setKeys(int[][] table) {
		if (table.length != ACTION_COUNT)
			throw new IllegalArgumentException("조작키 줄 수가 동작 수와 다르다: " + table.length);
		for (int[] row : table)
			if (row.length != PLAYERS)
				throw new IllegalArgumentException("조작키 열 수가 사람 수와 다르다: " + row.length);
		keys = copy(table);
	}

	/** 키 하나만 바꾼다. */
	public static void setKey(int action, int player, int keyCode) {
		keys[action][player] = keyCode;
	}

	/** 조작키를 기본값으로 되돌린다. */
	public static void resetKeys() {
		keys = copy(DEFAULT_KEYS);
	}

	/** 줄까지 따로 떼어 복사한다. 기본값 표가 같이 바뀌면 안 된다. */
	private static int[][] copy(int[][] src) {
		int[][] out = new int[src.length][];
		for (int i = 0; i < src.length; i++)
			out[i] = src[i].clone();
		return out;
	}
}
