package kr.ac.jbnu.se.tetris.game;

import java.util.ArrayList;
import java.util.List;

/**
 * 레벨에 따라 기믹이 어떻게 달라지는지 정한다.
 *
 *   - 어떤 기믹이 몇 레벨부터 나오는지: GimmickType 의 minLevel (쉬움 2 / 중간 3 / 어려움 5)
 *   - 레벨이 오를 때 어느 단계에서 뽑는지: TIER_BY_LEVEL (레벨 2 쉬움, 3·4 중간, 5 어려움, 6부터 아무거나)
 *   - 레벨마다 동시에 켜져 있을 수 있는 기믹 수: MAX_BY_LEVEL
 *
 * 화면과 판을 모르는 계산이라 Gimmick 은 여기서 묻기만 한다. 밸런스를 바꾸고 싶으면
 * 이 파일의 표와 GimmickType 의 숫자만 고치면 된다.
 */
final class LevelPolicy {

    /** 모든 레벨의 기믹이 열린 상태로 보고 싶을 때. (숨은 레벨처럼 레벨 개념이 없는 곳) */
    static final int ALL_LEVELS = Integer.MAX_VALUE;

    /** 아이템 효과까지 합쳐 동시에 켜져 있을 수 있는 최대 수. 넘으면 가장 오래된 것이 꺼진다. */
    static final int MAX_ACTIVE = 5;

    /**
     * 레벨별로 레벨에서 저절로 걸리는 기믹이 동시에 켜질 수 있는 수. 인덱스가 레벨이고 마지막 값이 그 이상 전부.
     * 레벨 1 은 없고, 레벨이 하나 오를 때마다 하나씩 쌓인다. (레벨 2 = 1개 ... 레벨 6 이상 = 5개)
     */
    private static final int[] MAX_BY_LEVEL = { 0, 0, 1, 2, 3, 4, 5 };

    /** 레벨이 오를 때 뽑는 단계(그 단계의 minLevel). 인덱스가 레벨이고, 0 이거나 표 밖이면 열린 것 아무거나. */
    private static final int[] TIER_BY_LEVEL = { 0, 0, 2, 3, 3, 5 };

    private LevelPolicy() {
    }

    /** 그 레벨에서 나올 수 있는 기믹인지. */
    static boolean isUnlocked(GimmickType type, int level) {
        return type.minLevel() <= level;
    }

    /** 그 레벨에서 나올 수 있는 기믹 종류. (GimmickType 에 적힌 순서) */
    static List<GimmickType> unlocked(int level) {
        List<GimmickType> list = new ArrayList<>();
        for (GimmickType type : GimmickType.pool())
            if (isUnlocked(type, level))
                list.add(type);
        return list;
    }

    /** 그 레벨로 오를 때 뽑는 단계의 기믹인지. 정해진 단계가 없는 레벨이면 false. */
    static boolean inTier(GimmickType type, int level) {
        return level >= 0 && level < TIER_BY_LEVEL.length && TIER_BY_LEVEL[level] == type.minLevel();
    }

    /** 그 레벨에서 저절로 걸리는 기믹이 동시에 켜질 수 있는 수. 0 이면 아직 걸리지 않는다. */
    static int maxActive(int level) {
        if (level < 0)
            return 0;
        return MAX_BY_LEVEL[Math.min(level, MAX_BY_LEVEL.length - 1)];
    }
}
