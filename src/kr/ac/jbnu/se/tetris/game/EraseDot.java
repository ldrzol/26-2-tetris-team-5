package kr.ac.jbnu.se.tetris.game;

/** 1x1 : 한 칸만 지운다. */
class EraseDot extends EraseShape {
    @Override public String name() { return "ERASE 1x1"; }
    @Override public String icon() { return "images/items/atk_tiny.png"; }
    @Override int[][] offsets() { return new int[][] { { 0, 0 } }; }
}
