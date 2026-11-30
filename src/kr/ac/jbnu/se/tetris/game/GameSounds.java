package kr.ac.jbnu.se.tetris.game;

/**
 * 판에서 나는 효과음을 한곳에서 낸다.
 *
 * 조작 소리(이동, 회전, 드롭, 고정)는 컨트롤러가 부르고,
 * 줄 삭제, 레벨업, 게임 오버는 직전 상태와 비교해서 달라졌을 때만 낸다.
 */
final class GameSounds {

    private int lastLines = 0;
    private int lastLevel = 1;
    private boolean lastOver = false;

    /** 새 게임을 시작할 때 직전 상태를 처음으로 되돌린다. */
    void reset() {
        lastLines = 0;
        lastLevel = 1;
        lastOver = false;
    }

    void move() {
        Sfx.play(Sfx.Sound.MOVE);
    }

    void rotate() {
        Sfx.play(Sfx.Sound.ROTATE);
    }

    void drop() {
        Sfx.play(Sfx.Sound.DROP);
    }

    void lock() {
        Sfx.play(Sfx.Sound.LOCK);
    }

    /**
     * 직전 상태와 달라진 것만 골라 소리를 낸다.
     *
     * @return 이번에 레벨이 올랐으면 방금 끝낸 레벨 번호, 아니면 0
     */
    int observe(GameBoard game) {
        if (game.getLinesRemoved() > lastLines) {
            lastLines = game.getLinesRemoved();
            Sfx.play(Sfx.Sound.CLEAR);
        }
        int clearedLevel = 0;
        if (game.getLevel() > lastLevel) {
            clearedLevel = lastLevel;
            lastLevel = game.getLevel();
            Sfx.play(Sfx.Sound.LEVEL_UP);
        }
        if (game.isGameOver() && !lastOver) {
            lastOver = true;
            Sfx.play(Sfx.Sound.GAME_OVER);
        }
        return clearedLevel;
    }
}
