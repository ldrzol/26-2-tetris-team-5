package kr.ac.jbnu.se.tetris.ui;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import kr.ac.jbnu.se.tetris.ai.AIplayer;
import kr.ac.jbnu.se.tetris.game.Sfx;
import kr.ac.jbnu.se.tetris.network.PeerConnection;
import kr.ac.jbnu.se.tetris.save.Ranking;
import kr.ac.jbnu.se.tetris.save.Settings;
import kr.ac.jbnu.se.tetris.save.Wallet;

/** 프로그램의 유일한 창. 모든 화면을 CardLayout 으로 갈아 끼운다. */
public class MainFrame extends JFrame {

	static final String MENU = "menu";         // Figma 리팩 - 메인 화면
	static final String MODE = "mode";         // Figma 리팩 - 모드 선택 (게임 선택)
	static final String MULTI = "multi";       // Figma 리팩 - 2인 모드 세부 선택
	static final String LOBBY = "lobby";       // Figma 리팩 - 2인 모드 방 생성 (네트워크 대전)
	static final String SINGLE = "single";     // Figma 리팩 - 1인 모드
	static final String VERSUS = "versus";     // Figma 리팩 - 2인 모드(두 화면), 네트워크
	static final String LOCAL = "local";       // Figma 리팩 - 2인 모드(두 화면), 한 PC 에서 둘이
	static final String PRACTICE = "practice"; // Figma 리팩 - 2인 모드(두 화면), 상대가 AI
	static final String SHARED = "shared";     // Figma 리팩 - 2인 모드(한 화면), 땅따먹기
	static final String SETTINGS = "settings"; // Figma 리팩 - 설정 화면
	static final String RANKING = "ranking";   // Figma 리팩 - 랭킹 화면
	static final String SHOP = "shop";         // Figma 리팩 - 상점 화면
	static final String HIDDEN = "hidden";     // 숨은 레벨 (다방향 테트리스)

	/** 결과 글자 (MatchResult 이름과 같다) */
	private static final String WIN = "WIN";

	private final CardLayout cards = new CardLayout();
	private final JPanel root = new JPanel(cards);
	private JPanel current;
	private JPanel overlay;
	static final String AI_LEVEL = "ailevel";
	private AIplayer.Level aiLevel = AIplayer.Level.NORMAL;
	private final transient Map<String, Supplier<JPanel>> screens = screenTable();

	AIplayer.Level aiLevel() {
		return aiLevel;
	}
	public MainFrame() {
		root.setBackground(Theme.BG);
		add(root);
		showScreen(MENU);

		setTitle("TETRIS");
		setDefaultCloseOperation(EXIT_ON_CLOSE);
		setSize(windowSize());
		setLocationRelativeTo(null);
	}

	/** 디자인(2000x1422)을 모니터 작업 영역의 80% 안에 맞춰 줄인 창 크기. */
	private static Dimension windowSize() {
		Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
		double scale = Math.min(screen.width / (double) DesignPanel.DESIGN_W,
				screen.height / (double) DesignPanel.DESIGN_H) * 0.8;
		return new Dimension((int) (DesignPanel.DESIGN_W * scale), (int) (DesignPanel.DESIGN_H * scale));
	}

	/** 화면을 새로 만들어서 띄운다. 매번 새로 만들므로 다시 들어가면 늘 처음 상태다. */
	void showScreen(String name) {
		show(createScreen(name), name);
	}

	private void show(JPanel panel, String name) {
		clearOverlay();
		if (current != null)
			root.remove(current);
		current = panel;
		root.add(current, name);
		cards.show(root, name);
		root.revalidate();
		root.repaint();

		// 게임이 아닌 화면의 톱니는 환경 설정으로 간다. 뒤로 가면 이 화면으로 돌아온다.
		// (게임 화면은 톱니에 일시정지를 걸어 두므로 건드리지 않는다)
		if (panel instanceof RankingScreen || panel instanceof ShopScreen)
			((DesignPanel) panel).onGear(() -> showSettings(name));
	}

	/** 환경 설정을 띄운다. 뒤로 가면 back 화면을 새로 만든다. */
	void showSettings(String back) {
		show(new SettingsScreen(() -> showScreen(back)), SETTINGS);
	}

	/** 없는 이름이면 메인 화면을 만든다. */
	private JPanel createScreen(String name) {
		return screens.getOrDefault(name, this::home).get();
	}

	/**
	 * 화면 이름 → 그 화면을 새로 만드는 함수. (R5: 화면 이름 switch 를 Map 으로)
	 *
	 * 화면을 하나 더할 때 이 표에 한 줄만 넣으면 된다.
	 */
	private Map<String, Supplier<JPanel>> screenTable() {
		Map<String, Supplier<JPanel>> table = new HashMap<>();
		table.put(MODE, () -> new MenuScreen("게임 선택", new String[] { "1인 모드", "2인 모드", "AI 모드" },
				i -> showScreen(pick(i, RANKING, MULTI, AI_LEVEL)), () -> showScreen(MENU), false));
		table.put(MULTI, () -> new MenuScreen("2인 모드 선택", new String[] { "네트워크 대전", "한 화면 대전" },
				i -> showScreen(pick(i, LOBBY, LOCAL)), () -> showScreen(MODE), true));
		table.put(AI_LEVEL, () -> new MenuScreen("AI 모드", new String[] { "쉬움", "보통", "어려움" },
				this::startAi, () -> showScreen(MODE), false));
		table.put(LOBBY, () -> new LobbyScreen(this));
		table.put(RANKING, () -> new RankingScreen(() -> showScreen(SINGLE), () -> showScreen(MODE)));
		table.put(SHOP, () -> new ShopScreen(() -> showScreen(MENU)));
		table.put(SINGLE, () -> new SinglePanel(this));
		table.put(HIDDEN, () -> new HiddenPanel(this));
		table.put(PRACTICE, () -> new VersusPanel(this, PRACTICE, true));   // 오른쪽 보드를 AI 가 조종한다
		table.put(LOCAL, () -> new VersusPanel(this, LOCAL, false));        // 두 보드를 한 PC 에서 둘이 잡는다
		return table;
	}

	/** 메뉴에서 고른 번호 i 에 맞는 화면 이름. */
	private static String pick(int i, String... names) {
		return names[i];
	}

	private JPanel home() {
		Runnable[] go = { () -> showScreen(MODE), () -> showScreen(SHOP), () -> showSettings(MENU) };
		return MenuScreen.home(i -> go[i].run());
	}

	/** AI 난이도를 고르면 AI 대전을 시작한다. (i = 쉬움·보통·어려움 순서) */
	private void startAi(int i) {
		aiLevel = AIplayer.Level.values()[i];
		showScreen(PRACTICE);
	}

	/** 글자 한 줄을 묻는 덮개. 취소하면 onDone 에 null 이 간다. */
	void showInput(String title, String initial, java.util.function.Consumer<String> onDone) {
		showOverlay(new InputOverlay(title, initial, value -> {
			clearOverlay();
			onDone.accept(value);
		}));
	}

	/** 이름을 물어보고 랭킹에 한 줄 남긴 뒤 then 을 부른다. 취소하면 남기지 않는다. */
	void saveRanking(int score, Runnable then) {
		showInput("닉네임을 입력하세요 (랭킹 등록)", Settings.playerName(), name -> {
			if (name != null) {
				Settings.setPlayerName(Ranking.clean(name));
				Ranking.add(Settings.playerName(), score);
			}
			then.run();
		});
	}

	/** 1인 모드 레벨을 다 깨고 히든 레벨로 넘어간다. 점수를 이어 간다. */
	void showHidden(int carried) {
		show(new HiddenPanel(this, carried), HIDDEN);
	}

	/** 둘 중 하나를 고르는 덮개. 고른 글자가 그대로 간다. Esc 로 닫으면 null 이 간다. */
	void showChoice(String title, String first, String second,
			java.util.function.Consumer<String> onDone) {
		showOverlay(new InputOverlay(title, new String[] { first, second }, value -> {
			clearOverlay();
			onDone.accept(value);
		}));
	}

	/** [피버] 블록 7종 중 하나를 고르는 덮개. 반드시 하나를 고른다. */
	void showPick(String title, java.util.function.Consumer<kr.ac.jbnu.se.tetris.game.Tetrominoes> onPick) {
		showOverlay(new PickOverlay(title, PickOverlay.pieces(), shape -> {
			clearOverlay();
			onPick.accept(shape);
		}));
	}

	/** 대전 시작에서 가방에 있는 아이템 하나를 고르는 덮개. */
	void showPickItem(String title, kr.ac.jbnu.se.tetris.item.Attack[] choices,
			java.util.function.Consumer<kr.ac.jbnu.se.tetris.item.Attack> onPick) {
		showOverlay(new PickOverlay(title, choices, item -> {
			clearOverlay();
			onPick.accept(item);
		}));
	}

	/** 레벨을 깼을 때 덮는 'CLEAR!' 카드. '다음 레벨' 을 고르면 onNext 가 돈다. */
	void showLevelClear(int score, int coins, String[] stats, Runnable onNext) {
		showOverlay(new GameOverOverlay("CLEAR!", score, stats, coins, "다음 레벨",
				() -> {
					clearOverlay();
					onNext.run();
				},
				() -> showScreen(MENU)));
	}

	/**
	 * 게임 위에 GAME OVER 카드를 덮는다. kind 는 '다시하기' 로 돌아갈 화면.
	 * stats 는 점수 아래 작은 줄들. coins 가 0이면 코인 줄을 그리지 않는다.
	 */
	void showGameOver(int score, int coins, String kind, String[] stats) {
		String title = Wallet.cleared(score) ? "CLEAR!" : "GAME OVER";
		showOverlay(new GameOverOverlay(title, score, stats, coins, "다시하기",
				() -> showScreen(kind), () -> showScreen(MENU)));
	}

	/**
	 * 대전 결과. 배열은 [0] = 왼쪽 보드, [1] = 오른쪽 보드. coins 는 정산으로 받은 코인.
	 * 네트워크 대전(VERSUS)은 연결이 이미 닫혀서 '다시하기' 없이 '메인으로' 만 둔다.
	 */
	void showVersusResult(String[] names, String[] results, int[] scores, int[] lines, int[] items,
			int coins, String kind) {
		if (WIN.equals(results[0]) || (LOCAL.equals(kind) && WIN.equals(results[1])))
			Sfx.play(Sfx.Sound.WIN);         // 한 화면 2인은 누가 이기든 승리 소리
		String again = VERSUS.equals(kind) ? null : "다시하기";
		showOverlay(new GameOverOverlay(names, results, scores, lines, items,
				coins > 0 ? "코인 +" + coins : null, again, () -> showScreen(kind), () -> showScreen(MENU)));
	}

	/**
	 * 땅따먹기 결과. note 는 정산 문구. '메인으로' 를 누르면 onLeave 를 먼저 돌린다. (연결 닫기)
	 * 네트워크 모드라 '다시하기' 는 두지 않는다. (팀 결정)
	 */
	void showSharedResult(String[] results, int[] scores, String note, Runnable onLeave) {
		// 땅따먹기 점수 = 지운 줄 수
		showOverlay(new GameOverOverlay(new String[] { "1P", "2P" }, results, scores, scores, null, note,
				null, null, () -> {
					onLeave.run();
					showScreen(MENU);
				}));
	}

	/** 네트워크 2인 대전을 띄운다. 끝나면 참가비를 정산한다. */
	void showVersus(PeerConnection connection, boolean host, int fee) {
		show(new VersusPanel(this, connection, host, fee), VERSUS);
	}

	/** 땅따먹기(넓은 판 하나를 둘이 같이 쓰는 모드)를 띄운다. */
	void showShared(PeerConnection connection, boolean host, int fee) {
		show(new SharedScreen(this, connection, host, fee), SHARED);
	}

	/**
	 * 게임 중 톱니를 눌렀을 때. Figma "리플레이 화면".
	 *
	 * 게임 화면은 그대로 두고 덮개만 바꿔 끼우므로, 환경 설정에 다녀와도 판이 남아 있다.
	 */
	void showPause(String kind, Runnable onResume) {
		showPause(kind, onResume, null);
	}

	/** onLeave: 나가기 전에 할 정리 (땅따먹기는 연결 닫기). 없으면 null. */
	void showPause(String kind, Runnable onResume, Runnable onLeave) {
		boolean network = VERSUS.equals(kind) || SHARED.equals(kind);
		showOverlay(new PauseOverlay(
				() -> {
					clearOverlay();
					onResume.run();
				},
				network ? null : () -> showScreen(kind),   // 네트워크 대전·땅따먹기는 다시하기 없음
				() -> {
					if (onLeave != null)
						onLeave.run();
					showScreen(MENU);
				},
				() -> showOverlay(new SettingsScreen(() -> showPause(kind, onResume, onLeave))),
				GameKeys.guide(kind)));
	}

	/**
	 * 지금 화면 위에 덮개를 올린다. 먼저 올려 둔 덮개는 치운다.
	 *
	 * 뒤 화면의 단축키는 창 전체에 걸려 있어서(WHEN_IN_FOCUSED_WINDOW) 덮개가 떠 있어도
	 * 같이 반응한다. 덮개의 Enter 가 뒤 메뉴의 Enter 와 겹치므로 뒤 화면을 꺼 둔다.
	 */
	private void showOverlay(JPanel panel) {
		clearOverlay();
		if (current != null)
			current.setEnabled(false);
		overlay = panel;
		overlay.setBounds(0, 0, getContentPane().getWidth(), getContentPane().getHeight());
		getLayeredPane().add(overlay, JLayeredPane.PALETTE_LAYER);
		getLayeredPane().revalidate();
		getLayeredPane().repaint();
	}

	private void clearOverlay() {
		if (current != null)
			current.setEnabled(true);
		if (overlay != null) {
			getLayeredPane().remove(overlay);
			getLayeredPane().repaint();
			overlay = null;
		}
	}

	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
	}
}
