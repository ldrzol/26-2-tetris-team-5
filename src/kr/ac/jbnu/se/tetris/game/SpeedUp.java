package kr.ac.jbnu.se.tetris.game;

/** 낙하 간격을 절반으로 줄인다. */
class SpeedUp implements GimmickEffect {
    @Override public String name() { return "SPEED UP"; }
    @Override public String icon() { return "images/items/atk_speed.png"; }
    @Override public double speedFactor() { return 0.5; }
}
