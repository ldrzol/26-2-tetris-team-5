package kr.ac.jbnu.se.tetris.game;

/**
 * 시간이 지나면 저절로 꺼지는 효과의 공통 부분. 아이템으로 거는 효과들이 쓴다.
 *
 * 남은 시간은 1초 타이머로 센다. onActivate 에서 다시 채우므로 같은 아이템을
 * 또 맞으면 시간이 새로 시작한다.
 */
abstract class TimedEffect implements GimmickEffect {

    private int left;

    /** 몇 초 동안 이어질지. */
    abstract int seconds();

    /** 아직 효과가 살아 있는지. */
    boolean running() { return left > 0; }

    @Override public void onActivate(GameBoard game) { left = seconds(); }
    @Override public void onSecond(GameBoard game) { left--; }
    @Override public boolean expired() { return left <= 0; }
    @Override public double remaining() { return seconds() <= 0 ? -1 : Math.max(0, left) / (double) seconds(); }
}
