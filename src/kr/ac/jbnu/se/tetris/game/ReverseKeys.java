package kr.ac.jbnu.se.tetris.game;

/** 좌↔우, 반시계↔시계 회전 입력을 서로 바꾼다. */
class ReverseKeys implements GimmickEffect {
    @Override public String name() { return "REVERSE KEYS"; }
    @Override public String icon() { return "images/items/atk_reverse.png"; }

    @Override
    public Gimmick.Input remap(Gimmick.Input in) {
        return KeyRemap.swapRotate(KeyRemap.swapMove(in));
    }
}
