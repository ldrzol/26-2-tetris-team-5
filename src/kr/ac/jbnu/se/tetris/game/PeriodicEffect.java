package kr.ac.jbnu.se.tetris.game;

/**
 * 일정한 초마다 한 번씩 무언가 하는 효과의 공통 부분.
 *
 * 1초 타이머마다 초를 세고, 정해진 초가 차면 fire 를 부른다.
 * 켜질 때마다 세던 초는 처음으로 돌아간다.
 */
abstract class PeriodicEffect implements GimmickEffect {

    private int sec = 0;

    /** 몇 초마다 fire 를 부를지. */
    abstract int intervalSeconds();

    /** 정해진 초가 찼을 때 할 일. */
    abstract void fire(GameBoard game);

    /** true 인 동안은 초도 세지 않고 쉰다. 기본은 쉬지 않는다. */
    boolean skip(GameBoard game) { return false; }

    @Override public void onActivate(GameBoard game) { sec = 0; }

    @Override
    public void onSecond(GameBoard game) {
        if (skip(game)) return;
        if (++sec < intervalSeconds()) return;
        sec = 0;
        fire(game);
    }
}
