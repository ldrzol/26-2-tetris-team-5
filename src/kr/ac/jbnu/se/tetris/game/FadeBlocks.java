package kr.ac.jbnu.se.tetris.game;

/** 쌓인 블록이 놓인 지 FADE_LIFE_SECONDS 초가 지나면 사라진다. (쓰레기 줄은 제외) */
class FadeBlocks extends PeriodicEffect {

    private static final int FADE_LIFE_SECONDS = 30;

    @Override public String name() { return "FADE"; }
    @Override public String icon() { return "images/items/gim_fade.png"; }

    @Override int intervalSeconds() { return 1; }

    /** 줄 삭제 깜빡임 중에는 건드리지 않는다. */
    @Override boolean skip(GameBoard game) { return game.isClearing(); }

    @Override void fire(GameBoard game) { game.field().ageAndFade(FADE_LIFE_SECONDS); }
}
