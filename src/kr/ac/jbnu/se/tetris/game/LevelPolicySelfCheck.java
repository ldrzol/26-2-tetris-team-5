package kr.ac.jbnu.se.tetris.game;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import kr.ac.jbnu.se.tetris.item.Attack;

/**
 * 레벨에 따라 기믹이 열리고 개수가 달라지는 규칙을 점검한다. 화면 없이 돌아간다.
 *
 * 실행: java kr.ac.jbnu.se.tetris.game.LevelPolicySelfCheck
 */
public final class LevelPolicySelfCheck {

    private static final int TRIALS = 400;

    private static int failures = 0;

    private LevelPolicySelfCheck() {
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            failures++;
            System.out.println("실패: " + message);
        }
    }

    public static void main(String[] args) {
        unlockTable();
        maxActiveTable();
        onlyUnlockedAppear();
        countGrowsWithLevel();
        noGimmickAtFirstLevel();
        allLevelsCoversEveryGimmick();
        itemsIgnoreLevel();
        clearStartsOver();
        System.out.println(failures == 0 ? "LevelPolicySelfCheck: 통과" : "LevelPolicySelfCheck: 실패 " + failures);
        System.exit(failures == 0 ? 0 : 1);
    }

    private static Set<String> iconsOf(List<GimmickType> types) {
        Set<String> icons = new HashSet<>();
        for (GimmickType type : types)
            icons.add(type.create().icon());
        return icons;
    }

    private static int active(GameBoard game) {
        return game.getGimmick().activeIcons().size();
    }

    /** 레벨마다 열리는 기믹이 표와 같고, 한 번 열린 기믹은 다음 레벨에도 남는다. */
    private static void unlockTable() {
        check(LevelPolicy.unlocked(1).isEmpty(), "레벨 1 에는 열린 기믹이 없어야 한다");
        check(LevelPolicy.unlocked(2).size() == 3, "레벨 2 는 쉬움 3개: " + LevelPolicy.unlocked(2));
        check(LevelPolicy.unlocked(3).size() == 11, "레벨 3 은 쉬움+중간 11개: " + LevelPolicy.unlocked(3));
        check(LevelPolicy.unlocked(4).size() == 11, "레벨 4 는 쉬움+중간 11개: " + LevelPolicy.unlocked(4));
        check(LevelPolicy.unlocked(5).size() == GimmickType.pool().size(), "레벨 5 는 전부 열려야 한다");
        check(LevelPolicy.unlocked(LevelPolicy.ALL_LEVELS).size() == GimmickType.pool().size(), "ALL_LEVELS 는 전부");
        for (int level = 1; level < 5; level++)
            check(LevelPolicy.unlocked(level + 1).containsAll(LevelPolicy.unlocked(level)),
                    "레벨 " + (level + 1) + " 에서 앞 레벨 기믹이 사라짐");
        for (GimmickType type : GimmickType.values())
            check(type.minLevel() >= 1, type + " 의 minLevel 이 1 보다 작다");
    }

    /** 동시에 켜지는 수가 레벨이 오를수록 같거나 커지고, 전체 한도를 넘지 않는다. */
    private static void maxActiveTable() {
        int previous = 0;
        for (int level = 0; level <= 10; level++) {
            int now = LevelPolicy.maxActive(level);
            check(now >= previous, "레벨 " + level + " 의 동시 개수가 줄었다");
            check(now <= LevelPolicy.MAX_ACTIVE, "레벨 " + level + " 이 전체 한도를 넘었다");
            previous = now;
        }
        check(LevelPolicy.maxActive(1) == 0, "레벨 1 은 0");
        check(LevelPolicy.maxActive(2) == 1, "레벨 2 는 1");
        check(LevelPolicy.maxActive(LevelPolicy.ALL_LEVELS) == LevelPolicy.MAX_ACTIVE, "ALL_LEVELS 는 최대");
        check(LevelPolicy.maxActive(-3) == 0, "음수 레벨은 0");
    }

    /** 레벨 3 에서는 열린 11개(쉬움+중간) 밖의 기믹이 한 번도 나오지 않는다. */
    private static void onlyUnlockedAppear() {
        Set<String> allowed = iconsOf(LevelPolicy.unlocked(3));
        for (int i = 0; i < TRIALS; i++) {
            GameBoard game = new GameBoard();
            game.getGimmick().addRandom(3);
            for (String icon : game.getGimmick().activeIcons())
                check(allowed.contains(icon), "레벨 3 에 열리지 않은 기믹이 나왔다: " + icon);
        }
    }

    /** 레벨이 하나씩 오를 때마다 하나씩 쌓이고(1, 2, 3, 4, 5), 레벨 2 쉬움 · 3·4 중간 · 5 어려움이 붙는다. */
    private static void countGrowsWithLevel() {
        Set<String> easy = iconsOf(LevelPolicy.unlocked(2));
        Set<String> mid = iconsOf(LevelPolicy.unlocked(3));
        mid.removeAll(easy);
        Set<String> hard = iconsOf(LevelPolicy.unlocked(5));
        hard.removeAll(easy);
        hard.removeAll(mid);
        List<Set<String>> tiers = List.of(easy, mid, mid, hard);
        for (int i = 0; i < TRIALS; i++) {
            GameBoard game = new GameBoard();
            for (int level = 2; level <= 6; level++) {
                game.getGimmick().applyLevel(level);
                check(active(game) == level - 1,
                        "레벨 " + level + " 에서 켜진 수가 " + active(game) + " (기대 " + (level - 1) + ")");
                if (level <= 5) {
                    List<String> icons = game.getGimmick().activeIcons();
                    String newest = icons.get(icons.size() - 1);
                    check(tiers.get(level - 2).contains(newest), "레벨 " + level + " 에 다른 단계 기믹이 붙었다: " + newest);
                }
            }
        }
    }

    private static void noGimmickAtFirstLevel() {
        GameBoard game = new GameBoard();
        game.getGimmick().applyLevel(1);
        game.getGimmick().addRandom(1);
        check(active(game) == 0, "레벨 1 에서 기믹이 걸렸다");
    }

    /** 레벨 개념이 없는 곳(숨은 레벨)은 13개 전부 나올 수 있다. */
    private static void allLevelsCoversEveryGimmick() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < TRIALS * 5; i++) {
            GameBoard game = new GameBoard();
            game.getGimmick().addRandom();
            seen.addAll(game.getGimmick().activeIcons());
        }
        check(seen.equals(iconsOf(GimmickType.pool())), "addRandom() 에서 안 나오는 기믹이 있다: " + seen.size());
    }

    /** 아이템으로 거는 기믹은 레벨과 상관없이 걸리고, 레벨 개수에도 들어가지 않는다. */
    private static void itemsIgnoreLevel() {
        GameBoard game = new GameBoard();
        game.getGimmick().apply(Attack.SPEED);
        check(active(game) == 1, "레벨 1 에서도 아이템 기믹은 걸려야 한다");
        game.getGimmick().addRandom(2);
        check(active(game) == 2, "아이템 기믹이 레벨 개수를 차지했다: " + active(game));
    }

    /** 새 게임으로 돌아가면 레벨 1 부터 다시 시작한다. */
    private static void clearStartsOver() {
        GameBoard game = new GameBoard();
        game.getGimmick().applyLevel(5);
        game.getGimmick().clear();
        check(active(game) == 0, "clear 뒤에 켜진 기믹이 남았다");
        game.getGimmick().applyLevel(2);
        check(active(game) == 1, "clear 뒤 레벨 2 에서 1개가 걸려야 한다: " + active(game));
    }
}
