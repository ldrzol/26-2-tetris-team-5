package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.game.Board;
import kr.ac.jbnu.se.tetris.game.GameBoard;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

/**
 * Figma 화면(2000x1422)을 그대로 옮기기 위한 공통 바탕.
 *
 * 디자인이 절대 좌표로 되어 있어서 레이아웃 매니저로 쪼개지 않고 디자인 좌표를
 * 그대로 적는다. 좌표 변환·글자는 pen(DesignPainter), 부품은 parts(DesignParts)가 맡고, 남는 여백은
 * 가운데 정렬된다. 자식 화면은 paintDesign() 안에서 pen·parts 로 디자인 좌표만 써서 그린다.
 *
 * 이 클래스에는 화면 틀(클릭 영역, 톱니·숟가락 자리, 보드 배치)만 남긴다.
 */
abstract class DesignPanel extends JPanel {

	static final int DESIGN_W = DesignPainter.DESIGN_W, DESIGN_H = DesignPainter.DESIGN_H;

	static final Image SKY = DesignPainter.image("images/bg_sky.jpg");
	static final Image CAFE = DesignPainter.image("images/bg_cafe.jpg");
	static final Image COIN_ICON = DesignPainter.image("images/ui_coin.png");
	static final Image TITLE_LOGO = DesignPainter.image("images/ui_title.png");
	private static final Image GEAR_ICON = DesignPainter.image("images/ui_gear.png");
	private static final Image SPOON_ICON = DesignPainter.image("images/ui_spoon.png");

	/** 오른쪽 위 톱니 자리 - 게임 화면은 일시정지, 나머지는 환경 설정. */
	static final Rectangle GEAR = new Rectangle(1845, 46, 108, 108);
	/** 왼쪽 위 숟가락 - 뒤로 가기. (그림자까지 포함한 크기) */
	static final Rectangle BACK = new Rectangle(47, 44, 246, 79);
	/** 톱니가 있는 화면에서 코인 알약의 오른쪽 끝. */
	static final int COIN_RIGHT = 1815, COIN_TOP = 52;

	/** 디자인 좌표로 그리는 도구. 창 크기가 바뀔 때마다 배율을 다시 맞춘다. */
	final transient DesignPainter pen = new DesignPainter(this);
	/** 버튼·카드·키캡 같은 부품. pen 위에서 그린다. */
	final transient DesignParts parts = new DesignParts(pen);

	DesignPanel() {
		setLayout(null);   // 디자인 좌표로 직접 배치한다
		setBackground(Theme.BG);
	}

	/** 남은 시간을 mm:ss 로. 0 아래로는 내려가지 않는다. */
	static String mmss(int seconds) {
		int s = Math.max(0, seconds);
		return String.format("%02d:%02d", s / 60, s % 60);
	}

	/** 어닝 아래로 보이는 상자 안쪽. 미리보기·글자를 놓는 자리다. */
	static Rectangle below(Rectangle r, int lift) {
		int top = r.y - lift + 117;
		return new Rectangle(r.x + 10, top, r.width - 20, r.y + r.height - 10 - top);
	}

	/** 토글의 왼쪽 / 오른쪽 반쪽. (마우스 영역) */
	static Rectangle toggleHalf(Rectangle r, boolean left) {
		int half = r.width / 2;
		return new Rectangle(left ? r.x : r.x + half, r.y, half, r.height);
	}

	void drawGear(Graphics2D g) {
		pen.drawImage(g, GEAR_ICON, GEAR);
	}

	/** 왼쪽 위 숟가락 (뒤로 가기). */
	void drawBack(Graphics2D g) {
		pen.drawImage(g, SPOON_ICON, BACK);
	}

	// 마우스
	private List<Rectangle> clickAreas;
	private transient List<Runnable> clickActions;

	/** 디자인 좌표의 영역을 누르면 할 일. 생성자에서 한 번만 등록한다. */
	void onClick(Rectangle designArea, Runnable action) {
		if (clickAreas == null) {
			clickAreas = new ArrayList<>();
			clickActions = new ArrayList<>();
			addMouseListener(new MouseAdapter() {
				@Override
				public void mousePressed(MouseEvent e) {
					click(e.getPoint());
				}
			});
		}
		clickAreas.add(designArea);
		clickActions.add(action);
	}

	/** 오른쪽 위 톱니를 눌렀을 때. */
	void onGear(Runnable action) {
		onClick(GEAR, action);
	}

	/** 왼쪽 위 숟가락을 눌렀을 때. */
	void onBack(Runnable action) {
		onClick(BACK, action);
	}

	private void click(Point p) {
		// 나중에 등록한 영역이 위에 있다고 본다
		for (int i = clickAreas.size() - 1; i >= 0; i--)
			if (pen.screen(clickAreas.get(i)).contains(p)) {
				clickActions.get(i).run();
				return;
			}
	}

	// 그리기 진입점
	@Override
	public void doLayout() {
		pen.update();
		layoutDesign();
	}

	/** 자식 컴포넌트(보드 등)를 디자인 좌표로 배치한다. 없으면 비워 둔다. */
	void layoutDesign() {
	}

	@Override
	protected final void paintComponent(Graphics g0) {
		super.paintComponent(g0);
		pen.update();

		Graphics2D g = (Graphics2D) g0;
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		paintDesign(g);
	}

	// 보드
	/** 보드를 그리는 화면을 만들어 이 패널에 붙인다. 보드 상자의 하늘색이 비치도록 투명하게 둔다. */
	BoardView addBoard(Board board) {
		BoardView view = new BoardView(board);
		view.setOpaque(false);
		add(view);
		return view;
	}

	/**
	 * 디자인 자리(테두리 포함 상자) 안에 10 x VISIBLE_HEIGHT 칸을 정사각형으로 채워 넣은 화면 영역.
	 * 칸 크기의 정확한 배수라서 판이 이 영역에 꽉 들어맞는다.
	 */
	Rectangle boardBounds(Rectangle box) {
		Rectangle in = new Rectangle(box);
		in.grow(-15, -15);   // 상자 테두리 안쪽
		return fit(in, GameBoard.WIDTH, GameBoard.VISIBLE_HEIGHT);
	}

	/** 디자인 자리 안에 cols x rows 정사각형 칸을 가운데 맞춰 넣은 화면 영역. (칸 크기의 정확한 배수) */
	Rectangle fit(Rectangle slot, int cols, int rows) {
		int cell = Math.max(1, Math.min(pen.sz(slot.width) / cols, pen.sz(slot.height) / rows));
		int w = cell * cols, h = cell * rows;
		return new Rectangle(pen.px(slot.x) + (pen.sz(slot.width) - w) / 2,
				pen.py(slot.y) + (pen.sz(slot.height) - h) / 2, w, h);
	}

	abstract void paintDesign(Graphics2D g);
}
