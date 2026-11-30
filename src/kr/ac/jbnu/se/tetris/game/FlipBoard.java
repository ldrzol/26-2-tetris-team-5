package kr.ac.jbnu.se.tetris.game;

/**
 * 판을 180도 돌리고, 화면과 맞도록 좌↔우 입력을 뒤집는다. (회전 방향은 180도 돌려도 같아서 그대로)
 *
 * 켜지는 순간 뒤집히고, 그 뒤로 FLIP_INTERVAL_SEC 초마다 뒤집힌 상태와 원래 상태를 번갈아 바뀐다.
 * 화면과 입력이 항상 같은 상태를 보도록 flipped 하나로 둘 다 정한다.
 */
class FlipBoard extends PeriodicEffect {
    private static final int FLIP_INTERVAL_SEC = 90;
    private boolean flipped = true;

    @Override public String name() { return "FLIP 180"; }
    @Override public String icon() { return "images/items/gim_gravity.png"; }

    @Override
    public void onActivate(GameBoard game) {
        super.onActivate(game);
        flipped = true;
    }

    @Override int intervalSeconds() { return FLIP_INTERVAL_SEC; }
    @Override void fire(GameBoard game) { flipped = !flipped; }

    @Override public boolean flipsBoard() { return flipped; }

    @Override
    public Gimmick.Input remap(Gimmick.Input in) {
        return flipped ? KeyRemap.swapMove(in) : in;
    }
}
