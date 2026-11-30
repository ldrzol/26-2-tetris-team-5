package kr.ac.jbnu.se.tetris.game;

/** 떨어지는 블록과 고스트를 3초 보였다가 2초 숨기기를 되풀이한다. */
class InvisiblePiece implements GimmickEffect {
    private static final int VISIBLE_SEC = 3;   // 보이는 시간
    private static final int HIDDEN_SEC = 2;    // 숨는 시간
    private int sec = 0;

    @Override public String name() { return "INVISIBLE"; }
    @Override public String icon() { return "images/items/gim_invisible.png"; }
    @Override public void onActivate(GameBoard game) { sec = 0; }
    @Override public void onSecond(GameBoard game) { sec++; }
    @Override public boolean hidesPiece(GameBoard game) {
        return sec % (VISIBLE_SEC + HIDDEN_SEC) >= VISIBLE_SEC;
    }
}
