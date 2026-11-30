package kr.ac.jbnu.se.tetris.rule;

import kr.ac.jbnu.se.tetris.item.Attack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * 대전에서 플레이어마다 손에 든 아이템과, 이번 판에 쓸 아이템 더미를 관리한다.
 *
 * 화면(VersusPanel)이 하던 일 중에서 화면과 상관없는 규칙만 모았다.
 *   - 손패 {@value #HAND_SIZE}칸, 지금 고른 칸
 *   - 가방에서 옮겨 온 더미를 손패 빈 자리에 나눠 주기 (한 개는 한 사람에게만 간다)
 *   - 점수가 {@value #ITEM_SCORE}점 오를 때마다 아이템 하나 받을 차례인지
 *
 * 쓰고 가방(Wallet)에서 빼는 일은 부르는 쪽이 한다. 여기서는 손패 칸만 비운다.
 */
public final class ItemHand {

	/** 손에 들 수 있는 아이템 수. 키 1~3 과 같아야 한다. */
	public static final int HAND_SIZE = 3;

	/** 이만큼 점수를 올릴 때마다 아이템을 하나 받는다. */
	public static final int ITEM_SCORE = 500;

	private final Attack[][] hands;
	private final int[] picked;
	private final int[] nextItemScore;

	/** 이번 판에 쓸 아이템 더미. 가방에서 옮겨 와 손패에 나눠 준다. */
	private final List<Attack> stock = new ArrayList<>();

	/** @param sides 손패가 있는 쪽의 수. 대전은 왼쪽, 오른쪽 둘이다. */
	public ItemHand(int sides) {
		hands = new Attack[sides][HAND_SIZE];
		picked = new int[sides];
		nextItemScore = new int[sides];
		java.util.Arrays.fill(nextItemScore, ITEM_SCORE);
	}

	// ---------------------------------------------------------------- 손패

	/** player 의 slot 번째 칸. 비어 있으면 null. */
	public Attack get(int player, int slot) {
		return hands[player][slot];
	}

	/** player 가 지금 고른 칸 번호. */
	public int pickedSlot(int player) {
		return picked[player];
	}

	/** player 가 지금 고른 칸의 아이템. 비어 있으면 null. */
	public Attack pickedItem(int player) {
		return hands[player][picked[player]];
	}

	public void select(int player, int slot) {
		picked[player] = slot;
	}

	/** 상대에게 보여 주려고 보내는 손패 사본. */
	public Attack[] snapshot(int player) {
		return hands[player].clone();
	}

	/** 네트워크 상대의 손패를 받아 온 그대로 바꿔 놓는다. */
	public void showRemote(int player, Attack[] hand) {
		hands[player] = hand;
	}

	/** slot 의 아이템을 꺼낸다. 칸은 비워진다. 비어 있었으면 null. */
	public Attack take(int player, int slot) {
		Attack item = hands[player][slot];
		hands[player][slot] = null;
		return item;
	}

	/** 비어 있는 첫 칸에 올린다. 어느 칸에 놓았는지 돌려주고, 손패가 가득 찼으면 -1. */
	public int place(int player, Attack item) {
		for (int i = 0; i < HAND_SIZE; i++)
			if (hands[player][i] == null) {
				hands[player][i] = item;
				return i;
			}
		return -1;
	}

	// ---------------------------------------------------------------- 더미

	/** 가방에 있는 것을 이번 판에 쓸 더미로 옮긴다. */
	public void loadStock(ToIntFunction<Attack> countInBag) {
		for (Attack item : Attack.values())
			for (int n = countInBag.applyAsInt(item); n > 0; n--)
				stock.add(item);
	}

	public boolean hasStock() {
		return !stock.isEmpty();
	}

	/**
	 * 더미에 남아 있는 아이템 종류. 앞에서부터 max 종까지만 돌려준다.
	 *
	 * 덮개에 들어가는 수에 맞춘 것이다. 더 많이 가진 사람이 뒤쪽 아이템도 고르고 싶어지면 쪽 넘기기를 붙인다.
	 */
	public Attack[] stockChoices(int max) {
		List<Attack> kinds = new ArrayList<>();
		for (Attack item : stock)
			if (!kinds.contains(item) && kinds.size() < max)
				kinds.add(item);
		return kinds.toArray(new Attack[0]);
	}

	/** 들고 시작할 아이템으로 고른 한 개. 더미에서 빼서 첫 칸에 둔다. */
	public void pickStarting(int player, Attack item) {
		stock.remove(item);
		hands[player][0] = item;
		picked[player] = 0;
	}

	/**
	 * 더미에 남은 것을 손패 빈 자리에 번갈아 나눠 준다.
	 *
	 * 한 개는 한 사람에게만 간다. 그래서 1P 가 쓴다고 2P 손패가 비지 않는다.
	 *
	 * @param players 나눠 줄 사람 수. 한 화면 2인이면 2, 아니면 1
	 */
	public void deal(int players) {
		for (int slot = 0; slot < HAND_SIZE; slot++)
			for (int p = 0; p < players; p++)
				if (hands[p][slot] == null && !stock.isEmpty())
					hands[p][slot] = stock.remove(0);
	}

	// ---------------------------------------------------------------- 점수 보상

	/**
	 * 점수가 다음 보상 점수에 닿았는지 본다. 닿았으면 다음 보상 점수를 ITEM_SCORE 만큼 올리고 true.
	 * 한 번 불렀을 때 보상은 하나만 나간다.
	 */
	public boolean rewardDue(int player, int score) {
		if (score < nextItemScore[player])
			return false;
		nextItemScore[player] += ITEM_SCORE;
		return true;
	}
}
