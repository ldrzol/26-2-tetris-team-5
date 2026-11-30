package kr.ac.jbnu.se.tetris.game;

/** 십자가 : 중심과 상하좌우 한 칸씩. */
class EraseCross extends EraseShape {
    @Override public String name() { return "ERASE CROSS"; }
    @Override int[][] offsets() {
        return new int[][] { { 0, 0 }, { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
    }
}
