package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.game.Tetrominoes;
import kr.ac.jbnu.se.tetris.shared.SharedGame;
import kr.ac.jbnu.se.tetris.shared.SharedState;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JPanel;

/**
 * 땅따먹기 판 그리기. 두 사람이 한 판을 같이 쓴다.
 *
 * 칸은 1인·2인 대전과 같은 타일과 상점 스킨으로 칠한다. (예전에는 색 9개를 이 파일에 직접 적어 둬서
 * 스킨이 안 먹었다) 떨어지는 블록은 이름표와 같은 색 테두리로 누구 것인지 보여 준다.
 */
class SharedBoardView extends JPanel {

	/** 떨어지는 블록 테두리. [0] = 1P 빨강, [1] = 2P 파랑 (이름표·범례와 같다) */
	static final Color[] OWNER = { Theme.RED, Theme.BLUE };

	private transient SharedState state;

	void setState(SharedState state) {
		this.state = state;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g0) {
		super.paintComponent(g0);
		if (state == null)
			return;
		Graphics2D g = (Graphics2D) g0.create();
		drawCells(g);
		for (int p = 0; p < SharedGame.PLAYER_COUNT; p++)
			drawPiece(g, p);
		g.dispose();
	}

	private int cellW() {
		return getWidth() / SharedGame.WIDTH;
	}

	private int cellH() {
		return getHeight() / SharedGame.HEIGHT;
	}

	/** 판 좌표 y(아래가 0)를 화면 y 로. */
	private int screenY(int y) {
		int top = getHeight() - SharedGame.HEIGHT * cellH();
		return top + (SharedGame.HEIGHT - y - 1) * cellH();
	}

	/** 이미 쌓인 칸. */
	private void drawCells(Graphics2D g) {
		for (int y = 0; y < SharedGame.HEIGHT; y++)
			for (int x = 0; x < SharedGame.WIDTH; x++) {
				Tetrominoes shape = state.shapeAt(x, y);
				if (shape != Tetrominoes.NO_SHAPE)
					drawCell(g, x, y, shape);
			}
	}

	/** p 의 떨어지는 블록. 칸을 칠하고 그 사람 색으로 테두리를 두른다. */
	private void drawPiece(Graphics2D g, int p) {
		Tetrominoes type = state.pieceType(p);
		if (type == Tetrominoes.NO_SHAPE)
			return;
		g.setColor(OWNER[p]);
		g.setStroke(new BasicStroke(Math.max(2f, cellW() / 8f)));
		for (int i = 0; i < SharedGame.PIECE_CELLS; i++) {
			int x = state.pieceX(p, i);
			int y = state.pieceY(p, i);
			drawCell(g, x, y, type);
			g.drawRect(x * cellW() + 1, screenY(y) + 1, cellW() - 3, cellH() - 3);
		}
	}

	/** 모양 순서(Z, S, I, T, O, L, J)가 스킨 색 번호와 같다. 쓰레기 줄은 회색. */
	private void drawCell(Graphics g, int x, int y, Tetrominoes shape) {
		int colorId = shape == Tetrominoes.GARBAGE_SHAPE ? -1 : shape.ordinal() - 1;
		BoardView.drawTile(g, x * cellW(), screenY(y), cellW(), cellH(), colorId);
	}
}
