package kr.ac.jbnu.se.tetris.game;

/** 정사각형 : 중심 주변 3x3. */
class EraseSquare extends EraseShape {
    @Override public String name() { return "ERASE SQUARE"; }
    @Override int[][] offsets() {
        int[][] o = new int[9][];
        int n = 0;
        for (int dy = -1; dy <= 1; dy++)
            for (int dx = -1; dx <= 1; dx++)
                o[n++] = new int[] { dx, dy };
        return o;
    }
}
