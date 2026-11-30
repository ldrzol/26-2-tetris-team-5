package kr.ac.jbnu.se.tetris.game;

/** 기믹 하나가 구현하는 인터페이스. 필요한 훅만 오버라이드하면 된다. */
interface GimmickEffect {

    /** 이름 (상태 표시용). */
    String name();

    /** 화면에 띄울 아이콘 경로. 그림이 아직 없으면 null 이고, 그때는 안 그린다. */
    default String icon() { return null; }

    /** 남은 시간 비율 (1 = 방금 걸림, 0 = 곧 꺼짐). 시간 제한이 없는 효과는 -1. (화면의 게이지용) */
    default double remaining() { return -1; }

    /** 이 기믹이 켜지는 순간 한 번 호출된다. (일회성 효과용) */
    default void onActivate(GameBoard game) {}

    /** 켜져 있는 동안 1초마다 호출된다. */
    default void onSecond(GameBoard game) {}

    /** 새 블록이 나올 때마다 호출된다. (블록마다 다시 뽑는 기믹용) */
    default void onSpawn(GameBoard game) {}

    /** true 면 효과가 끝난 것으로 보고 Gimmick 이 꺼 준다. 시간 제한이 없으면 늘 false. */
    default boolean expired() { return false; }

    /** 입력 변환. 바꿀 게 없으면 그대로 돌려준다. */
    default Gimmick.Input remap(Gimmick.Input in) { return in; }

    /** true 면 회전이 막힌다. */
    default boolean blocksRotation() { return false; }

    /** true 면 떨어지는 블록과 고스트가 화면에서 숨겨진다. */
    default boolean hidesPiece(GameBoard game) { return false; }

    /** true 면 판이 180도 돌아간다. (화면만 돌고 게임 규칙은 그대로) */
    default boolean flipsBoard() { return false; }

    /** true 면 새 블록이 나오지 않는다. */
    default boolean blocksSpawn() { return false; }

    /** true 면 블록 두 개가 한 덩어리로 같이 떨어진다. */
    default boolean doublesPiece() { return false; }

    /** 낙하 간격에 곱해진다. 1.0보다 작을수록 빨라진다. */
    default double speedFactor() { return 1.0; }

    /** 얻는 점수에 곱해진다. */
    default double scoreFactor() { return 1.0; }
}
