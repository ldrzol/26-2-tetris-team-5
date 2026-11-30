package kr.ac.jbnu.se.tetris.game;

/** [아이템] 잠시 얻는 점수가 두 배가 된다. */
class ScoreBoost extends TimedEffect {
    @Override int seconds() { return 15; }
    @Override public String name() { return "SCORE x2"; }
    @Override public String icon() { return "images/items/atk_double.png"; }
    @Override public double scoreFactor() { return running() ? 2.0 : 1.0; }
}
