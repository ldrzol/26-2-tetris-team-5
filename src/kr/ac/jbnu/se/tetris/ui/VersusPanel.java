package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.game.Board;
import kr.ac.jbnu.se.tetris.game.GameBoard;
import kr.ac.jbnu.se.tetris.game.Sfx;
import kr.ac.jbnu.se.tetris.game.Tetrominoes;
import kr.ac.jbnu.se.tetris.item.Attack;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.Timer;

import kr.ac.jbnu.se.tetris.ai.AIplayer;
import kr.ac.jbnu.se.tetris.network.BoardStateMessage;
import kr.ac.jbnu.se.tetris.network.ItemMessage;
import kr.ac.jbnu.se.tetris.network.PeerConnection;
import kr.ac.jbnu.se.tetris.network.MatchResult;
import kr.ac.jbnu.se.tetris.network.NetworkMatch;

/**
 * 대전 화면. Figma "리팩 - 2인 모드(두 화면)".
 *
 * 왼쪽이 플레이어, 오른쪽이 상대다. 상대는 셋 중 하나다.
 *   - AI 가 조종하는 보드 (AI 대전)
 *   - 같은 PC 의 두 번째 보드
 *   - 다른 PC 에서 보내온 화면을 그대로 비추는 보드 (네트워크 2인 대전)
 *
 * 이 클래스는 판 진행(네트워크·일시정지·결과)만 맡는다. 아이템 규칙은 ItemRound, 그리기는 조각(VersusPart)이 한다.
 *   - PlayerView x 2 : 한쪽 판 (보드·점수판·NEXT/HOLD·아이템 손패)
 *   - CenterView     : 가운데 줄 (시간·VS·아이템 키 안내)
 *
 * 아이템은 네트워크 대전과 한 화면 2인 대전에서 쓴다. 손패는 플레이어마다 따로 있고,
 * 상점에서 산 가방(Wallet)에서 올라온다. 자리를 고른 뒤 사용 키를 누르면 가방에서 빠진다.
 */
class VersusPanel extends DesignPanel implements NetworkMatch.Listener {

	private static final int TIME_LIMIT = 300;   // 5분

	private static final String LEAVE = "나가기";
	private static final String STAY = "계속하기";

	private final MainFrame frame;
	private final String kind;

	/** [0] = 왼쪽(나), [1] = 오른쪽(상대). */
	private final transient PlayerView[] players = new PlayerView[2];

	/** 그릴 조각. 두 판과 가운데 줄. */
	private final transient List<VersusPart> parts = new ArrayList<>();

	/** 네트워크 대전일 때만 있다. 통신·결과·정산은 NetworkMatch 가 맡는다. AI·로컬 대전은 null. */
	private final transient NetworkMatch match;

	/** 아이템을 쓰는 판의 아이템 진행. AI 대전은 null. */
	private final transient ItemRound items;

	/** 한 화면에서 둘이 잡는 판인지. 오른쪽 보드도 사람이 조종한다. */
	private final boolean local;

	/** 아이템을 쓰는 판인지. AI 대전에서는 쓰지 않는다. */
	private final boolean useItems;

	private boolean finished = false;

	private String timeText = "05:00";
	private int remain = TIME_LIMIT;

	private final Timer clock = new Timer(1000, e -> tick());

	/** [버그 23] AI 대전일 때 오른쪽 판을 두는 AI. 끝나면 멈추려고 저장해 둔다. */
	private transient AIplayer ai;

	/** AI 대전 또는 같은 PC 대전. */
	VersusPanel(MainFrame frame, String kind, boolean aiRival) {
		this(frame, kind, aiRival, null, false, 0);
	}

	/** 네트워크 2인 대전. 끝나면 참가비를 정산한다. [버그 17] host = 내가 방장인지 (승패는 방장이 정한다) */
	VersusPanel(MainFrame frame, PeerConnection connection, boolean host, int fee) {
		this(frame, MainFrame.LOBBY, false, connection, host, fee);
	}

	private VersusPanel(MainFrame frame, String kind, boolean aiRival,
						PeerConnection connection, boolean host, int fee) {
		this.frame = frame;
		this.kind = kind;
		this.match = connection == null ? null : new NetworkMatch(connection, host, fee, this::snapshot);
		this.local = match == null && !aiRival;
		this.useItems = match != null || local;

		createParts();
		items = useItems ? new ItemRound(frame, players, local, match, this::pauseBoards, this::resume,
				() -> finished) : null;
		bindControls();
		start(aiRival);
	}

	/** 두 판(PlayerView)과 가운데 줄(CenterView)을 만든다. */
	private void createParts() {
		for (int p = 0; p < 2; p++) {
			Board board = newBoard();
			boolean remote = p == 1 && match != null;
			players[p] = new PlayerView(p, board, addBoard(board), this::repaint, remote, ours(p), useItems);
			parts.add(players[p]);
		}
		parts.add(new CenterView(() -> timeText, useItems ? keyHands() : new int[0]));
	}

	/** 조작키, 일시정지(Esc·P·톱니), 뒤로, 피버. */
	private void bindControls() {
		bindGameKeys();
		Ui.bind(this, KeyEvent.VK_ESCAPE, "pause", this::pause);
		Ui.bind(this, KeyEvent.VK_P, "pause2", this::pause);
		onGear(this::pause);
		onBack(this::askLeave);
		board(0).onFever(() -> fever(0));
		if (local)
			board(1).onFever(() -> fever(1));
	}

	/** 두 판을 돌리고, 상대(네트워크·AI)와 아이템·시계를 시작한다. */
	private void start(boolean aiRival) {
		board(0).start();
		board(1).start();
		if (match != null)
			startNetworkPlay();
		else if (aiRival)
			startAi();
		if (items != null)
			items.start(this, keyHands());
		clock.start();
	}

	private Board board(int player) {
		return players[player].board();
	}

	/** 그 손패를 이 화면에서 조종하는지. (네트워크·AI 대전의 오른쪽은 아니다) */
	private boolean ours(int player) {
		return player == 0 || local;
	}

	/** 한 화면 2인의 2P 는 방향키 쪽 손이라 오른손 아이템 키를, 나머지는 왼손 키(1 2 3 · F)를 쓴다. */
	private int hand(int player) {
		return local && player == 1 ? GameKeys.RIGHT_HAND : GameKeys.LEFT_HAND;
	}

	/** 가운데 키 안내에 적을 손. 한 화면 2인은 두 사람 몫. */
	private int[] keyHands() {
		return local ? new int[] { hand(0), hand(1) } : new int[] { hand(0) };
	}

	private void startAi() {
		ai = new AIplayer(board(1), frame.aiLevel());   // [버그 23] 멈출 수 있게 저장
		ai.start();
	}

	// 네트워크 대전

	/** 상대 보드는 받아 온 화면을 비추기만 하므로 멈춰 둔다. */
	private void startNetworkPlay() {
		board(1).setPaused(true);
		match.start(TIME_LIMIT, this);   // 받기·끊김 알림·판 보내기·시계는 NetworkMatch 가 (버그 20·21·22)
	}

	/**
	 * [버그 21] 상대가 나갔거나 연결이 끊겼을 때. 판을 멈추고 안내한다.
	 * 정산은 하지 않는다. (끊겼을 때 참가비 규칙은 팀과 정하기 - 땅따먹기와 같게 둠)
	 */
	@Override
	public void onRivalLeft() {
		if (finished)
			return;          // 이미 결과가 나왔으면 할 것이 없다
		finished = true;
		clock.stop();
		match.rivalLeft();   // 상대가 없으니 더 보내지 않는다
		board(0).setPaused(true);
		frame.showChoice("상대와 연결이 끊어졌습니다", "2인 모드로", "메인으로",
				answer -> frame.showScreen("메인으로".equals(answer) ? MainFrame.MENU : MainFrame.MULTI));
	}

	/** 지금 내 판을 메시지로 만든다. 보내는 일은 NetworkMatch 가 0.1초마다 한다. */
	private BoardStateMessage snapshot() {
		Tetrominoes[] cells = new Tetrominoes[GameBoard.WIDTH * GameBoard.HEIGHT];
		int[] colors = new int[cells.length];
		GameBoard game = board(0).getGame();
		game.writeVisible(cells, colors);
		return new BoardStateMessage(cells, colors,
				game.getLinesRemoved(), game.getScore(), game.isGameOver(), players[0].hand().clone(),
				game.getCombo());
	}

	/** [버그 17] 방장이 정한 결과가 왔다. NetworkMatch 가 내 쪽에서 본 결과로 뒤집어서 준다. */
	@Override
	public void onResult(MatchResult result) {
		finish(result);
	}

	@Override
	public void onRivalState(BoardStateMessage state) {   // 상대 판이 왔다 (NetworkMatch 가 알려 줌)
		players[1].mirror(state);
		repaint();
	}

	@Override
	public void onRivalItem(ItemMessage item) {   // 상대가 아이템을 썼다 (NetworkMatch 가 알려 줌)
		if (!item.reply)
			players[1].countUse();
		players[0].notice("상대 " + item.attack.label + "!", -1);
		if (!item.reply)
			players[0].effect(Theme.RED, true);
		if (item.attack == Attack.SWAP)
			receiveSwap(item);
		else
			board(0).getGame().getGimmick().apply(item.attack);
		board(0).repaint();
	}

	/**
	 * 블록 교환을 받는다.
	 *
	 * 먼저 받은 쪽은 상대 블록을 받고 자기 것을 답장으로 돌려준다. 답장을 받은 쪽은
	 * 거기 실린 블록으로 바꾸기만 한다. 내가 못 받는 상황이면 빈 모양을 돌려보내서
	 * 상대도 그대로 두게 한다. 그래야 블록이 늘거나 사라지지 않는다.
	 */
	private void receiveSwap(ItemMessage item) {
		GameBoard mine = board(0).getGame();
		if (item.reply) {
			mine.replaceCurrentPiece(item.piece);
			return;
		}
		Tetrominoes current = mine.currentType();
		boolean took = mine.replaceCurrentPiece(item.piece);
		match.replySwap(took ? current : Tetrominoes.NoShape);
	}

	// 진행

	/**
	 * [피버] 테트리스(4줄)나 콤보로 터진다. 판을 멈추고 터뜨린 쪽이 블록을 고르면,
	 * 그 블록을 다음 블록으로 넣고 잠깐 점수가 두 배가 된다.
	 *
	 * 네트워크 대전에서는 상대 판을 멈출 수 없으므로 내 판만 멈춘다. (pauseBoards 와 같다)
	 */
	private void fever(int player) {
		if (finished)
			return;
		pauseBoards();
		Sfx.play(Sfx.Sound.FEVER);
		frame.showPick((player + 1) + "P FEVER!  원하는 블록을 고르세요", shape -> {
			board(player).startFever(shape);
			players[player].effect(Theme.GOLD, false);
			resume();
		});
	}

	/** 톱니(또는 Esc)를 누르면 두 판을 멈추고 Figma "리플레이 화면" 을 덮는다. */
	private void pause() {
		if (!board(0).isRunning())
			return;
		pauseBoards();
		frame.showPause(kind, this::resume);
	}

	/** 두 판과 시계를 멈춘다. 덮개를 띄우기 전에 부른다. */
	private void pauseBoards() {
		if (match == null)
			clock.stop();        // [버그 19] 네트워크 대전은 상대가 계속하므로 시간은 멈추지 않는다
		board(0).setPaused(true);
		if (match == null)
			board(1).setPaused(true);
	}

	/** 뒤로: 판을 멈추고 정말 나갈지 묻는다. */
	private void askLeave() {
		if (!isEnabled())
			return;          // 덮개가 떠 있다. (마우스는 덮개를 지나 이 화면까지 온다)
		pauseBoards();
		frame.showChoice("게임을 그만두고 나갈까요?", LEAVE, STAY, answer -> {
			if (LEAVE.equals(answer))
				leave();
			else
				resume();
		});
	}

	private void leave() {
		if (ai != null)
			ai.stop();     // [버그 23] 나가면 AI도 멈춘다
		if (match != null) {
			finished = true;
			match.leave();   // [버그 21] 연결을 닫으면 상대 쪽에서 "끊겼다"를 알게 된다
		}
		frame.showScreen(MainFrame.MULTI);
	}

	/** 한 화면 2인은 1P WASD 쪽 / 2P 방향키 쪽으로 나눠 건다. 혼자 조종하면 보조 키·방향키도 1P 것이다. */
	private void bindGameKeys() {
		if (local)
			GameKeys.bindPair(this, board(0), board(1));
		else
			GameKeys.bind(this, 0, board(0));
	}

	private void resume() {
		bindGameKeys();     // 일시정지 중에 설정을 바꿨을 수 있다
		board(0).setPaused(false);
		if (match == null)
			board(1).setPaused(false);
		clock.start();
	}

	private Board newBoard() {
		Board b = new Board();
		b.getGame().setLevelProgression(false);
		b.onRepaint(this::repaint);          // Hold/Next 는 패널이 그리므로 같이 갱신해야 한다
		return b;
	}

	/** [버그 17] 판이 끝났을 때. 네트워크 대전은 방장만 승패를 정하고, 참가자는 방장 결과를 기다린다. */
	private void end() {
		if (match != null && !match.isHost())
			waitForHost();
		else
			finish(result());
	}

	/** [버그 17] 참가자: 내 판이 끝나도 승패는 방장이 정한다. 판을 멈추고 마지막 판을 보낸 뒤 기다린다. */
	private void waitForHost() {
		clock.stop();
		board(0).setPaused(true);
		match.stopSending();   // 내 마지막 점수·게임 오버를 방장에게 알리고 보내기를 멈춘다
	}

	private void tick() {
		if (match != null)
			remain = match.secondsLeft();   // [버그 20] 네트워크는 실제 시계로 센다 (NetworkMatch)
		else
			remain--;
		timeText = mmss(remain);

		if (items != null) {
			items.award(0);
			if (local)
				items.award(1);
		}
		repaint();

		if (remain <= 0 || players[0].lost() || players[1].lost())
			end();   // [버그 17]
	}

	private void finish(MatchResult result) {   // [버그 17] 결과는 밖에서 정해서 넘긴다
		if (finished)
			return;
		finished = true;
		clock.stop();
		board(0).setPaused(true);
		if (match == null)
			board(1).setPaused(true);

		if (ai != null)
			ai.stop();                         // [버그 23] AI도 멈춘다
		// [버그 17·22] 마지막 판 보내기, 결과 보내기, 연결 닫기, 정산은 NetworkMatch 가 한다
		int coins = match != null ? match.finish(result) : 0;
		frame.showVersusResult(names(), sideResults(result),
				new int[] { players[0].score(), players[1].score() },
				new int[] { players[0].lines(), players[1].lines() },
				new int[] { players[0].itemsUsed(), players[1].itemsUsed() }, coins, kind);
	}

	private String[] names() {
		if (local)
			return new String[] { "1P", "2P" };
		return new String[] { "나", match != null ? "상대" : "AI" };
	}

	/** 결과를 보드마다 적는다. 예) 왼쪽이 지면 "LOSE" / "WIN". */
	private static String[] sideResults(MatchResult result) {
		return new String[] { result.name(), result.opposite().name() };
	}

	/** [버그 18] 승패를 글자 대신 enum 으로 정한다. */
	private MatchResult result() {
		boolean playerOver = players[0].lost();
		boolean rivalOver = players[1].lost();
		if (playerOver != rivalOver)
			return playerOver ? MatchResult.LOSE : MatchResult.WIN;
		int mine = players[0].score();
		int theirs = players[1].score();
		if (mine == theirs)
			return MatchResult.DRAW;
		return mine > theirs ? MatchResult.WIN : MatchResult.LOSE;
	}

	// 그리기

	@Override
	void layoutDesign() {
		for (PlayerView p : players)
			p.layout(this);
	}

	@Override
	void paintDesign(Graphics2D g) {
		background(g, SKY);
		for (VersusPart part : parts)
			part.paint(this, g);
		drawBack(g);
		drawGear(g);
	}

	/**
	 * 자가 점검. java -ea 로 실행한다.
	 *
	 * 가방의 한 개가 두 사람에게 가지 않는지 본다. (1P 가 쓴다고 2P 손패가 비면 안 된다)
	 */
	public static void main(String[] args) {
		List<Attack> stock = new ArrayList<>(Arrays.asList(Attack.BOMB, Attack.BOMB, Attack.TINY, Attack.SPEED));

		Attack[][] hands = new Attack[2][PlayerView.HAND_SIZE];
		hands[0][0] = stock.remove(stock.indexOf(Attack.BOMB));   // 1P 가 시작 아이템으로 고른 것
		ItemRound.deal(hands, stock, 2);

		int[] dealt = new int[Attack.values().length];
		for (Attack[] hand : hands)
			for (Attack item : hand)
				if (item != null)
					dealt[item.ordinal()]++;

		assert dealt[Attack.BOMB.ordinal()] == 2 : "폭탄 2개를 가졌는데 나눠 준 수가 다르다";
		assert dealt[Attack.TINY.ordinal()] == 1 && dealt[Attack.SPEED.ordinal()] == 1
				: "한 개짜리가 두 번 올라가거나 빠졌다";
		assert stock.isEmpty() : "자리가 남는데 안 나눠 준 것이 있다";

		System.out.println("ok");
	}
}
