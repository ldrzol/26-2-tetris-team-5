package kr.ac.jbnu.se.tetris.game;

import java.util.Random;

/** 켜지는 순간과 그 뒤로 INTERVAL_SEC 초마다, 맨 아래에 구멍 하나 뚫린 쓰레기 줄을 끼워 넣는다. */
class PlusLine extends PeriodicEffect {

    private static final int INTERVAL_SEC = 20;   // 쿨타임
    private final Random rand = new Random();

    @Override public String name() { return "PLUS LINE"; }
    @Override public String icon() { return "images/items/gim_floor.png"; }

    @Override
    public void onActivate(GameBoard game) {
        super.onActivate(game);
        addLine(game);
    }

    @Override int intervalSeconds() { return INTERVAL_SEC; }

    /** 줄 삭제 깜빡임 중에는 건드리지 않는다. */
    @Override boolean skip(GameBoard game) { return game.isClearing(); }

    @Override void fire(GameBoard game) { addLine(game); }

    private void addLine(GameBoard game) {
        int hole = rand.nextInt(GameBoard.WIDTH);
        game.field().insertGarbageRow(hole);
        game.liftPieceIfBlocked();   // 올라온 줄과 떨어지는 블록이 겹치면 블록을 위로 올린다
    }
}
