package kr.ac.jbnu.se.tetris.ui;

import java.awt.Graphics2D;

/**
 * 대전 화면을 이루는 조각. (R4 Composite)
 *
 * VersusPanel 은 조각 목록을 차례로 그리기만 한다. 1P·2P 판(PlayerView)과 가운데 줄(CenterView)이
 * 같은 모양으로 그려지므로, 조각을 더하거나 빼도 VersusPanel 의 그리기 코드는 바뀌지 않는다.
 */
interface VersusPart {

	/** d 의 그리기 도구(디자인 좌표 → 화면 좌표)로 자기 자리를 그린다. */
	void paint(DesignPanel d, Graphics2D g);
}
