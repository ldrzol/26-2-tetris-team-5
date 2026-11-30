package kr.ac.jbnu.se.tetris.game;

import kr.ac.jbnu.se.tetris.game.Gimmick.Input;

/** 입력을 뒤집는 기믹들이 같이 쓰는 변환. 바꿀 입력이 아니면 그대로 돌려준다. */
final class KeyRemap {

    private KeyRemap() {
    }

    /** 좌 ↔ 우를 서로 바꾼다. */
    static Input swapMove(Input in) {
        switch (in) {
            case LEFT:  return Input.RIGHT;
            case RIGHT: return Input.LEFT;
            default:    return in;
        }
    }

    /** 반시계 ↔ 시계 회전을 서로 바꾼다. */
    static Input swapRotate(Input in) {
        switch (in) {
            case ROTATE_LEFT:  return Input.ROTATE_RIGHT;
            case ROTATE_RIGHT: return Input.ROTATE_LEFT;
            default:           return in;
        }
    }
}
