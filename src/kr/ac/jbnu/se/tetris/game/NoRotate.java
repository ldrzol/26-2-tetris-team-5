package kr.ac.jbnu.se.tetris.game;

/** 블록 3개마다 1개는 회전할 수 없다. (3번째, 6번째, 9번째 블록...) */
class NoRotate implements GimmickEffect {
    private static final int EVERY = 3;   // 몇 개마다 하나씩 회전을 막을지
    private int spawned = 0;              // 이 효과가 켜진 뒤 나온 블록 수

    @Override public String name() { return "NO ROTATE"; }
    @Override public String icon() { return "images/items/gim_norotate.png"; }
    @Override public void onActivate(GameBoard game) { spawned = 0; }
    @Override public void onSpawn(GameBoard game) { spawned++; }
    @Override public boolean blocksRotation() { return spawned > 0 && spawned % EVERY == 0; }
}
