package kr.ac.jbnu.se.tetris.game;

/** [아이템] 블록을 멈추는 것은 같고, 내가 한숨 돌리려고 쓴다. 이름과 그림만 다르다. */
class RestSpawn extends NoSpawn {
    @Override public String name() { return "REST"; }
    @Override public String icon() { return "images/items/atk_nopiece.png"; }
}
