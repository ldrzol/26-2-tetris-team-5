package kr.ac.jbnu.se.tetris.game;

import java.util.Random;

/** 일자 : 4칸을 가로 또는 세로로 무작위로 지운다. */
class EraseLine extends EraseShape {
    private final Random rand = new Random();
    @Override public String name() { return "ERASE LINE"; }
    @Override int[][] offsets() {
        boolean horizontal = rand.nextBoolean();
        int[][] o = new int[4][];
        for (int i = 0; i < 4; i++)
            o[i] = horizontal ? new int[] { i, 0 } : new int[] { 0, i };
        return o;
    }
}
