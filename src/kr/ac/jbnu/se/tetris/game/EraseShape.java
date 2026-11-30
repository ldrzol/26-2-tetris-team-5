package kr.ac.jbnu.se.tetris.game;

import java.util.Random;

/** 일정 시간마다 쌓인 블록 하나를 중심으로 모양대로 지우는 기믹의 공통 부분. */
abstract class EraseShape extends PeriodicEffect {
    private static final int INTERVAL_SEC = 16;   // 기존 8초의 2배
    private static final Random RANDOM = new Random();

    /** 중심 기준 상대 좌표(dx, dy) 목록. 지울 때마다 호출된다. */
    abstract int[][] offsets();

    @Override public String icon() { return "images/items/atk_bomb.png"; }

    @Override int intervalSeconds() { return INTERVAL_SEC; }

    /** 줄 삭제 깜빡임 중에는 건드리지 않는다. */
    @Override boolean skip(GameBoard game) { return game.isClearing(); }

    @Override
    void fire(GameBoard game) {
        int[] c = game.randomStackedCell();
        if (c == null) return;
        for (int[] o : offsets())
            game.eraseCell(c[0] + o[0], c[1] + o[1]);
    }

    /** 폭탄이 한 번 터지는 모양. 한 칸 / 십자 / 정사각 / 일자 4줄 중 하나를 고른다. */
    static int[][] randomOffsets() {
        EraseShape[] shapes = { new EraseDot(), new EraseCross(), new EraseSquare(), new EraseLine() };
        return shapes[RANDOM.nextInt(shapes.length)].offsets();
    }
}
