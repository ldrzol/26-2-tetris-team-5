package kr.ac.jbnu.se.tetris.game;

import java.util.Random;

/**
 * 블록이 바뀔 때마다 좌우와 회전을 뒤집을지 말지를 새로 뽑는다.
 *
 * ReverseKeys 와 달리 늘 뒤집히지는 않아서, 블록이 나올 때마다 눌러 보고 알아내야 한다.
 */
class RandomKeys implements GimmickEffect {

    private final Random rand = new Random();
    private boolean swapMove, swapRotate;

    @Override public String name() { return "RANDOM KEYS"; }
    @Override public String icon() { return "images/items/gim_randomkey.png"; }

    @Override public void onActivate(GameBoard game) { reroll(); }
    @Override public void onSpawn(GameBoard game) { reroll(); }

    private void reroll() {
        swapMove = rand.nextBoolean();
        swapRotate = rand.nextBoolean();
    }

    @Override
    public Gimmick.Input remap(Gimmick.Input in) {
        Gimmick.Input out = swapMove ? KeyRemap.swapMove(in) : in;
        return swapRotate ? KeyRemap.swapRotate(out) : out;
    }
}
