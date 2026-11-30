package kr.ac.jbnu.se.tetris.game;

/** [아이템] 잠시 새 블록이 나오지 않는다. 상대를 묶어 두는 자물쇠. */
class NoSpawn extends TimedEffect {
    @Override int seconds() { return 6; }
    @Override public String name() { return "LOCKED"; }
    @Override public String icon() { return "images/items/atk_block.png"; }
    @Override public boolean blocksSpawn() { return running(); }
}
