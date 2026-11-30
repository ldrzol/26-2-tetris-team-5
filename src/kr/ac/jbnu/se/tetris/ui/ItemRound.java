package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.game.GameBoard;
import kr.ac.jbnu.se.tetris.game.Sfx;
import kr.ac.jbnu.se.tetris.game.Tetrominoes;
import kr.ac.jbnu.se.tetris.item.Attack;
import kr.ac.jbnu.se.tetris.network.ItemMessage;
import kr.ac.jbnu.se.tetris.network.NetworkMatch;
import kr.ac.jbnu.se.tetris.save.Wallet;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;

import javax.swing.SwingUtilities;

/**
 * 대전 한 판의 아이템 진행. (R4: VersusPanel 에서 꺼냈다 — 판 진행과 아이템 규칙을 나눔)
 *
 * 상점에서 산 가방(Wallet)을 이번 판의 더미로 옮기고, 시작 아이템을 고르게 한 뒤 남은 것을
 * 손패에 나눠 준다. 사용 키를 누르면 가방에서 빼고 효과를 건다. 점수 500점마다 하나씩 더 준다.
 * 네트워크 대전에서 상대가 건 아이템을 받는 것(receive)도 여기서 한다.
 */
final class ItemRound {

	/** 이만큼 점수를 올릴 때마다 아이템을 하나 받는다. */
	private static final int ITEM_SCORE = 500;

	private final MainFrame frame;
	private final PlayerView[] players;
	/** 한 화면 2인이면 두 사람 다 이 화면에서 아이템을 쓴다. */
	private final boolean local;
	/** 네트워크 대전이면 상대에게 거는 아이템을 보낸다. 아니면 null. */
	private final NetworkMatch match;
	private final Runnable pause;
	private final Runnable resume;
	private final BooleanSupplier finished;

	/** 이번 판에 쓸 아이템 더미. 가방에서 옮겨 와 손패에 나눠 준다. */
	private final List<Attack> stock = new ArrayList<>();
	private final Random random = new Random();
	private final int[] nextItemScore = { ITEM_SCORE, ITEM_SCORE };

	ItemRound(MainFrame frame, PlayerView[] players, boolean local, NetworkMatch match,
			Runnable pause, Runnable resume, BooleanSupplier finished) {
		this.frame = frame;
		this.players = players;
		this.local = local;
		this.match = match;
		this.pause = pause;
		this.resume = resume;
		this.finished = finished;
	}

	/** 키·칸 클릭 연결, 가방 불러오기, 시작 아이템 고르기. hands[사람] = 그 사람 아이템 키 묶음. */
	void start(DesignPanel panel, int[] hands) {
		for (int p = 0; p < hands.length; p++)
			bindKeys(panel, p, hands[p]);
		for (Attack item : Attack.values())
			for (int n = Wallet.count(item); n > 0; n--)
				stock.add(item);
		// 덮개는 화면이 올라온 뒤에 띄워야 한다. 지금 띄우면 화면을 갈아 끼울 때 치워진다.
		SwingUtilities.invokeLater(this::openingPick);
	}

	/** 손패를 고르는 키·사용 키를 연결한다. 칸을 눌러도 골라진다. */
	private void bindKeys(DesignPanel panel, int player, int hand) {
		PlayerView view = players[player];
		for (int i = 0; i < PlayerView.HAND_SIZE; i++) {
			final int slot = i;
			Ui.bind(panel, GameKeys.ITEM_SELECT[hand][i], "pick" + player + slot, () -> view.select(slot));
			panel.onClick(PlayerView.itemSlot(player, slot), () -> view.select(slot));
		}
		Ui.bind(panel, GameKeys.ITEM_USE[hand], "use" + player, () -> use(player, view.picked()));
	}

	// 나눠 주기

	/** 판을 멈추고 들고 시작할 아이템을 고르게 한다. 한 화면 2인은 1P, 2P 차례로 고른다. */
	private void openingPick() {
		if (stock.isEmpty())
			return;                     // 가방이 비어 있으면 고를 것도 나눠 줄 것도 없다
		pause.run();
		pickFor(0);
	}

	private void pickFor(int player) {
		Attack[] choices = stockChoices();
		if (choices.length == 0) {      // 앞 사람이 마지막 하나를 가져갔다
			afterPick(player);
			return;
		}
		frame.showPickItem((player + 1) + "P - 들고 시작할 아이템을 고르세요", choices, item -> {
			stock.remove(item);         // 고른 한 개는 이 사람 것이다
			players[player].hand()[0] = item;
			players[player].select(0);
			afterPick(player);
		});
	}

	private void afterPick(int player) {
		if (player == 0 && local) {
			pickFor(1);
			return;
		}
		deal(new Attack[][] { players[0].hand(), players[1].hand() }, stock, local ? 2 : 1);
		resume.run();
	}

	/**
	 * 더미에 남은 것을 손패 빈 자리에 번갈아 나눠 준다.
	 *
	 * 한 개는 한 사람에게만 간다. 그래서 1P 가 쓴다고 2P 손패가 비지 않는다.
	 */
	static void deal(Attack[][] hands, List<Attack> stock, int players) {
		for (int slot = 0; slot < PlayerView.HAND_SIZE; slot++)
			for (int p = 0; p < players; p++)
				if (hands[p][slot] == null && !stock.isEmpty())
					hands[p][slot] = stock.remove(0);
	}

	/**
	 * 더미에 남아 있는 아이템 종류.
	 *
	 * ponytail: 덮개에 들어가는 앞의 PickOverlay.MAX 종까지만 보여 준다.
	 * 더 많이 가진 사람이 뒤쪽 아이템도 고르고 싶어지면 쪽 넘기기를 붙인다.
	 */
	private Attack[] stockChoices() {
		List<Attack> kinds = new ArrayList<>();
		for (Attack item : stock)
			if (!kinds.contains(item) && kinds.size() < PickOverlay.MAX)
				kinds.add(item);
		return kinds.toArray(new Attack[0]);
	}

	/** 점수가 ITEM_SCORE 만큼 오를 때마다 아이템을 하나 준다. 가방에 넣고 손패 빈 자리에도 올린다. */
	void award(int player) {
		if (players[player].board().score() < nextItemScore[player])
			return;
		nextItemScore[player] += ITEM_SCORE;
		players[player].give(Wallet.add(Attack.random(random)));
	}

	// 쓰기

	/** 고른 자리의 아이템을 쓴다. 가방에 없으면 자리만 비운다. */
	private void use(int player, int slot) {
		if (finished.getAsBoolean())
			return;
		PlayerView view = players[player];
		Attack attack = view.take(slot);
		// 손패의 한 개는 한 사람 것이라 가방에 반드시 남아 있다. 그래도 없으면 그냥 넘어간다.
		if (attack == null || !Wallet.use(attack))
			return;
		Sfx.play(Sfx.Sound.ITEM);
		view.countUse();
		view.notice(attack.label + " 사용!", slot);
		view.effect(Theme.YELLOW, false);

		if (attack.self)
			view.board().getGame().getGimmick().apply(attack);
		else if (match != null)
			match.sendItem(attack, view.board().getGame().currentType());   // 보내기는 NetworkMatch 가
		else
			hitRival(player, attack);
	}

	/** 한 화면 2인: 상대 보드에 바로 건다. 주고받을 것이 없으므로 교환도 그 자리에서 한다. */
	private void hitRival(int player, Attack attack) {
		GameBoard mine = players[player].board().getGame();
		PlayerView rival = players[1 - player];
		GameBoard theirs = rival.board().getGame();

		if (attack == Attack.SWAP) {
			Tetrominoes keep = theirs.currentType();
			if (theirs.replaceCurrentPiece(mine.currentType()))
				mine.replaceCurrentPiece(keep);
		} else {
			theirs.getGimmick().apply(attack);
		}
		rival.notice(attack.label + " 공격 받음!", -1);
		rival.effect(Theme.RED, true);
		rival.board().repaint();
	}

	// 받기 (네트워크 대전)

	/** 상대가 나에게 아이템을 썼다. 교환이면 답장까지 하고, 아니면 내 판에 효과를 건다. */
	void receive(ItemMessage item) {
		PlayerView me = players[0];
		if (!item.reply)
			players[1].countUse();
		me.notice("상대 " + item.attack.label + "!", -1);
		if (!item.reply)
			me.effect(Theme.RED, true);
		if (item.attack == Attack.SWAP)
			receiveSwap(item);
		else
			me.board().getGame().getGimmick().apply(item.attack);
		me.board().repaint();
	}

	/**
	 * 블록 교환을 받는다.
	 *
	 * 먼저 받은 쪽은 상대 블록을 받고 자기 것을 답장으로 돌려준다. 답장을 받은 쪽은
	 * 거기 실린 블록으로 바꾸기만 한다. 내가 못 받는 상황이면 빈 모양을 돌려보내서
	 * 상대도 그대로 두게 한다. 그래야 블록이 늘거나 사라지지 않는다.
	 */
	private void receiveSwap(ItemMessage item) {
		GameBoard mine = players[0].board().getGame();
		if (item.reply) {
			mine.replaceCurrentPiece(item.piece);
			return;
		}
		Tetrominoes current = mine.currentType();
		boolean took = mine.replaceCurrentPiece(item.piece);
		match.replySwap(took ? current : Tetrominoes.NoShape);
	}
}
