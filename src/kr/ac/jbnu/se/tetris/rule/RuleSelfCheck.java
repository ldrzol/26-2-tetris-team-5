package kr.ac.jbnu.se.tetris.rule;

import kr.ac.jbnu.se.tetris.game.GameBoard;
import kr.ac.jbnu.se.tetris.item.Attack;

import java.util.Arrays;
import java.util.Random;

/**
 * 모드 규칙 클래스들을 점검한다. 화면 없이 돌아간다.
 *
 * 예전에 VersusPanel.main 에 있던 "가방의 한 개가 두 사람에게 가지 않는지" 점검을 옮기고 늘렸다.
 *
 * 실행: java kr.ac.jbnu.se.tetris.rule.RuleSelfCheck
 */
public final class RuleSelfCheck {

	private static int failures = 0;

	private RuleSelfCheck() {
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			failures++;
			System.out.println("실패: " + message);
		}
	}

	public static void main(String[] args) {
		dealKeepsEveryItemOnce();
		dealFillsOnlyEmptySlots();
		handBasics();
		startingPickAndChoices();
		rewardEveryItemScore();
		versusOutcomes();
		singleRule();
		hiddenRule();
		System.out.println(failures == 0 ? "RuleSelfCheck: 통과" : "RuleSelfCheck: 실패 " + failures);
		System.exit(failures == 0 ? 0 : 1);
	}

	private static int count(ItemHand hand, int sides, Attack kind) {
		int n = 0;
		for (int p = 0; p < sides; p++)
			for (int i = 0; i < ItemHand.HAND_SIZE; i++)
				if (hand.get(p, i) == kind)
					n++;
		return n;
	}

	/** 가방의 한 개가 두 사람에게 가지 않는다. (1P 가 쓴다고 2P 손패가 비면 안 된다) */
	private static void dealKeepsEveryItemOnce() {
		ItemHand hand = new ItemHand(2);
		hand.loadStock(a -> a == Attack.BOMB ? 2 : a == Attack.TINY || a == Attack.SPEED ? 1 : 0);
		hand.pickStarting(0, Attack.BOMB);            // 1P 가 시작 아이템으로 고른 것
		hand.deal(2);
		check(count(hand, 2, Attack.BOMB) == 2, "폭탄 2개를 가졌는데 나눠 준 수가 다르다");
		check(count(hand, 2, Attack.TINY) == 1 && count(hand, 2, Attack.SPEED) == 1, "한 개짜리가 두 번 올라가거나 빠졌다");
		check(!hand.hasStock(), "자리가 남는데 안 나눠 준 것이 있다");
	}

	/** 이미 든 칸은 건드리지 않고, 혼자 하면 1P 에게만 준다. */
	private static void dealFillsOnlyEmptySlots() {
		ItemHand hand = new ItemHand(2);
		hand.loadStock(a -> a == Attack.SPEED ? 5 : 0);
		hand.deal(1);
		check(hand.get(0, 0) == Attack.SPEED && hand.get(0, 2) == Attack.SPEED, "1P 손패가 채워지지 않음");
		check(hand.get(1, 0) == null, "혼자 하는데 2P 손패에 줬다");
		check(hand.hasStock(), "손패 3칸을 넘겨 나눠 줬다");
		hand.take(0, 1);
		hand.deal(1);
		check(hand.get(0, 1) == Attack.SPEED, "비운 칸이 다시 채워지지 않음");
	}

	private static void handBasics() {
		ItemHand hand = new ItemHand(2);
		check(hand.place(0, Attack.BOMB) == 0, "첫 칸에 놓여야 한다");
		check(hand.place(0, Attack.TINY) == 1, "다음 빈 칸에 놓여야 한다");
		check(hand.place(0, Attack.SPEED) == 2, "세 번째 칸");
		check(hand.place(0, Attack.SWAP) == -1, "가득 차면 -1");
		hand.select(0, 2);
		check(hand.pickedSlot(0) == 2 && hand.pickedItem(0) == Attack.SPEED, "고른 칸의 아이템");
		check(hand.take(0, 2) == Attack.SPEED && hand.get(0, 2) == null, "꺼내면 칸이 비어야 한다");
		check(hand.take(0, 2) == null, "빈 칸에서 꺼내면 null");
		Attack[] copy = hand.snapshot(0);
		copy[0] = null;
		check(hand.get(0, 0) == Attack.BOMB, "snapshot 을 고치니 손패가 바뀜");
		hand.showRemote(1, new Attack[] { Attack.LOCK, null, null });
		check(hand.get(1, 0) == Attack.LOCK, "받아 온 상대 손패가 안 보임");
	}

	private static void startingPickAndChoices() {
		ItemHand hand = new ItemHand(2);
		hand.loadStock(a -> a.ordinal() < 5 ? 2 : 0);
		check(hand.stockChoices(3).length == 3, "고를 수 있는 종류는 max 까지만");
		check(hand.stockChoices(99).length == 5, "종류가 겹치지 않게 5개");
		Attack first = hand.stockChoices(1)[0];
		hand.pickStarting(0, first);
		check(hand.get(0, 0) == first && hand.pickedSlot(0) == 0, "시작 아이템이 첫 칸에 없다");
		int remainingOfFirst = 0;
		hand.deal(2);
		remainingOfFirst += count(hand, 2, first);
		check(remainingOfFirst == 2, "고른 한 개가 더미에서 빠지지 않았다");
	}

	private static void rewardEveryItemScore() {
		ItemHand hand = new ItemHand(2);
		check(!hand.rewardDue(0, ItemHand.ITEM_SCORE - 1), "점수가 모자란데 보상이 나옴");
		check(hand.rewardDue(0, ItemHand.ITEM_SCORE), "점수가 닿았는데 보상이 안 나옴");
		check(!hand.rewardDue(0, ItemHand.ITEM_SCORE), "같은 점수에서 두 번 나옴");
		check(!hand.rewardDue(0, 2 * ItemHand.ITEM_SCORE - 1), "다음 보상 점수 전에 나옴");
		check(hand.rewardDue(0, 5 * ItemHand.ITEM_SCORE), "한 번에 많이 올라도 보상은 나와야 한다");
		// 한 번 부르면 보상은 하나. 밀린 것은 다음 호출에서 하나씩 나온다. (원래 화면 동작 그대로)
		int paid = 0;
		while (hand.rewardDue(0, 5 * ItemHand.ITEM_SCORE))
			paid++;
		check(paid == 3, "밀린 보상이 하나씩 나와야 한다: " + paid);
		check(hand.rewardDue(1, ItemHand.ITEM_SCORE), "플레이어마다 따로 센다");
	}

	private static void versusOutcomes() {
		check(VersusOutcome.decide(true, false, 900, 100) == VersusOutcome.LOSE, "나만 끝나면 점수와 상관없이 짐");
		check(VersusOutcome.decide(false, true, 100, 900) == VersusOutcome.WIN, "상대만 끝나면 점수와 상관없이 이김");
		check(VersusOutcome.decide(false, false, 300, 200) == VersusOutcome.WIN, "시간 종료: 점수 높으면 이김");
		check(VersusOutcome.decide(false, false, 200, 300) == VersusOutcome.LOSE, "시간 종료: 점수 낮으면 짐");
		check(VersusOutcome.decide(false, false, 200, 200) == VersusOutcome.DRAW, "시간 종료: 같으면 비김");
		check(VersusOutcome.decide(true, true, 300, 200) == VersusOutcome.WIN, "둘 다 끝나면 점수로 가른다");
		check(VersusOutcome.WIN.payout(50) == 100 && VersusOutcome.DRAW.payout(50) == 50
				&& VersusOutcome.LOSE.payout(50) == 0, "참가비 정산");
		check(Arrays.equals(VersusOutcome.WIN.sides(), new String[] { "WIN", "LOSE" }), "WIN 의 보드별 결과");
		check(Arrays.equals(VersusOutcome.LOSE.sides(), new String[] { "LOSE", "WIN" }), "LOSE 의 보드별 결과");
		check(Arrays.equals(VersusOutcome.DRAW.sides(), new String[] { "DRAW", "DRAW" }), "DRAW 의 보드별 결과");
		check("YOU WIN".equals(VersusOutcome.WIN.title()) && "YOU LOSE".equals(VersusOutcome.LOSE.title())
				&& "DRAW".equals(VersusOutcome.DRAW.title()), "결과 제목");
		check(VersusOutcome.TIME_LIMIT == 300, "제한 시간은 5분");
	}

	private static void singleRule() {
		check(SingleRule.afterLevelClear(1) == SingleRule.AfterClear.NEXT_LEVEL, "레벨 1 다음은 다음 레벨");
		check(SingleRule.afterLevelClear(SingleRule.HIDDEN_LEVEL - 1) == SingleRule.AfterClear.NEXT_LEVEL, "레벨 4 다음은 다음 레벨");
		check(SingleRule.afterLevelClear(SingleRule.HIDDEN_LEVEL) == SingleRule.AfterClear.HIDDEN_LEVEL, "레벨 5 를 깨면 숨은 레벨");
		check("LEVEL 3 시작!".equals(SingleRule.levelStartNotice(2)), "다음 레벨 안내");
		check(Arrays.equals(SingleRule.stats("01:23", 4, 17), new String[] { "01:23", "Level 4", "Line  17" }), "결과 카드 줄");
	}

	private static void hiddenRule() {
		GameBoard[] games = { new GameBoard(), new GameBoard(), new GameBoard(), new GameBoard() };
		check(!HiddenRule.anyOver(games), "시작하자마자 끝났다고 나옴");
		check(HiddenRule.totalScore(games) == 0 && HiddenRule.totalLines(games) == 0, "처음 합계는 0");
		check(HiddenRule.totalScore(games) == games[0].getScore() + games[1].getScore()
				+ games[2].getScore() + games[3].getScore(), "점수 합계");
		Random random = new Random(1);
		boolean[] seen = new boolean[4];
		for (int i = 0; i < 200; i++)
			seen[HiddenRule.pickGimmickBoard(4, random)] = true;
		check(seen[0] && seen[1] && seen[2] && seen[3], "기믹을 걸 판이 네 판 모두 나와야 한다");
		check(Arrays.equals(HiddenRule.stats(9), new String[] { "HIDDEN LEVEL", "Line  9" }), "숨은 레벨 결과 카드 줄");
	}
}
