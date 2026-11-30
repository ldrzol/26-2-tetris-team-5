package kr.ac.jbnu.se.tetris.game;

/** [아이템] 잠시 블록이 두 개씩 한 덩어리로 떨어진다. */
class TwinPieces extends TimedEffect {
    @Override int seconds() { return 12; }
    @Override public String name() { return "TWIN"; }
    @Override public String icon() { return "images/items/atk_twin.png"; }
    @Override public boolean doublesPiece() { return running(); }
}
