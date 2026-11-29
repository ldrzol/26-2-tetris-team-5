package kr.ac.jbnu.se.tetris.ui;

import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/** 키 연결 헬퍼. (색·폰트는 Theme 으로 옮겼다) */
final class Ui {

	private Ui() {
	}

	/**
	 * 키 하나를 동작에 연결한다. WHEN_IN_FOCUSED_WINDOW 라서 포커스를 신경 쓸 필요가 없고,
	 * CardLayout 으로 가려진 화면의 바인딩은 동작하지 않는다.
	 */
	static void bind(JComponent c, int keyCode, String name, Runnable action) {
		bind(c, KeyStroke.getKeyStroke(keyCode, 0), name, action);
	}

	/** 수정키(Shift 등)가 섞인 키처럼 KeyStroke 를 직접 만들어 연결할 때. */
	static void bind(JComponent c, KeyStroke stroke, String name, Runnable action) {
		c.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, name);
		c.getActionMap().put(name, new AbstractAction() {
			public void actionPerformed(ActionEvent e) {
				action.run();
			}
		});
	}
}
