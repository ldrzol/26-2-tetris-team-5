package kr.ac.jbnu.se.tetris.game;

/**
 * 블록이 저절로 돌아간다. 하드 드롭으로 떨어뜨리면 그 순간의 방향 그대로 굳는다.
 *
 * 기믹용 1초 타이머에 얹어 ROTATE_INTERVAL_SEC 초에 한 번 돌린다. 더 빠르게 돌리려면
 * Board 에 짧은 타이머를 하나 더 두고 forceRotate() 를 부른다.
 */
class SpinBlock extends PeriodicEffect {
    private static final int ROTATE_INTERVAL_SEC = 2;   // 기존 1초의 2배

    @Override public String name() { return "SPIN"; }
    @Override public String icon() { return "images/items/gim_rotfix.png"; }
    @Override int intervalSeconds() { return ROTATE_INTERVAL_SEC; }
    @Override void fire(GameBoard game) { game.forceRotate(); }
}
