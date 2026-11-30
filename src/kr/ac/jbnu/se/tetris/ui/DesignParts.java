package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.game.Gimmick;
import kr.ac.jbnu.se.tetris.save.Wallet;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Figma "리팩" 화면에서 되풀이되는 부품. (어닝 상자, 타원 버튼, 제목 알약, 코인 알약,
 * 어두운 카드, 키캡, 토글, 게이지, 보드 상자)
 *
 * 좌표 변환·상자·글자는 DesignPainter(pen) 에 맡기고, 여기서는 그것들을 조합만 한다.
 * 화면 클래스는 parts.awningPanel(...) 처럼 디자인 좌표로 부른다.
 */
final class DesignParts {

	private static final Image COIN_ICON = DesignPainter.image("images/ui_coin.png");
	private static final Image OVAL = DesignPainter.image("images/ui_oval.png");
	private static final Image OVAL_SMALL = DesignPainter.image("images/ui_oval_small.png");

	private static final int GAUGE_H = 8, GAUGE_GAP = 4;
	private static final double LOW_TIME = 0.3;
	private static final double AWNING_H = 117, AWNING_CORNER = 29, AWNING_SHADOW_DY = 4;

	private final DesignPainter pen;

	DesignParts(DesignPainter pen) {
		this.pen = pen;
	}

	/**
	 * 켜져 있는 기믹을 아이콘 한 줄로 그린다. 그림이 없는 기믹은 자리를 비우지 않고 건너뛴다.
	 * 시간이 정해진 기믹은 아이콘 아래에 줄어드는 게이지를 붙인다. (모두 디자인 기준 픽셀)
	 */
	void gimmickIcons(Graphics2D g, Gimmick gimmick, int x, int y, int size, int gap) {
		List<String> icons = gimmick.activeIcons();
		List<Double> left = gimmick.activeRemaining();
		for (int i = 0; i < icons.size(); i++) {
			pen.drawImage(g, DesignPainter.image(icons.get(i)), new Rectangle(x, y, size, size));
			if (left.get(i) >= 0)
				gauge(g, new Rectangle(x, y + size + GAUGE_GAP, size, GAUGE_H), left.get(i));
			x += size + gap;
		}
	}

	/** 가로 게이지. 남은 만큼만 채운다. 얼마 안 남으면(30% 아래) 빨갛게. */
	void gauge(Graphics2D g, Rectangle r, double ratio) {
		Rectangle s = pen.screen(r);
		g.setColor(Theme.alpha(Theme.DARK_BROWN, 120));
		g.fillRect(s.x, s.y, s.width, s.height);
		g.setColor(ratio < LOW_TIME ? Theme.RED : Theme.YELLOW);
		g.fillRect(s.x, s.y, (int) Math.round(s.width * Math.min(1, ratio)), s.height);
	}

	/** 반투명 크림 상자 (Hold / Next / Score 등). */
	void panel(Graphics2D g, Rectangle r) {
		pen.box(g, r, 15, Theme.PANEL_FILL, Theme.BROWN, 10, 19, Theme.SHADOW);
	}

	/** 일시정지 / 결과 카드. */
	void darkCard(Graphics2D g, Rectangle r) {
		pen.box(g, r, 41, Theme.DARK_CARD, Theme.DARK_CARD_BORDER, 17, 7, Theme.SHADOW);
	}

	/**
	 * 가게 차양(어닝). 빨강·하양 줄이 번갈아 있고 아래 끝이 반원이다.
	 * 줄 하나는 stripe 쯤의 폭이고, 첫 줄 왼쪽 위와 끝 줄 오른쪽 위만 둥글다.
	 */
	void awning(Graphics2D g, double x, double width, double top, double stripeW) {
		int n = Math.max(2, (int) Math.round(width / stripeW));
		double sw = width / n;
		for (int i = 0; i < n; i++) {                      // 먼저 그림자를 한 줄 아래에 깔고
			g.setColor(Theme.AWNING_SHADOW);
			g.fill(stripe(x + i * sw, top + AWNING_SHADOW_DY, sw, i, n));
		}
		for (int i = 0; i < n; i++) {                      // 그 위에 빨강·하양 줄
			g.setColor(i % 2 == 0 ? Theme.AWNING : Color.WHITE);
			g.fill(stripe(x + i * sw, top, sw, i, n));
		}
	}

	/** 차양 줄 하나 (i 번째 / n 줄). 아래 끝은 반원, 위쪽은 바깥 두 줄만 둥근 모서리. */
	private Area stripe(double sx, double sy, double sw, int i, int n) {
		Area stripe = new Area(new Rectangle2D.Double(pen.px(sx), pen.py(sy + AWNING_CORNER), pen.sz(sw) + 1.0,
				pen.sz(AWNING_H - sw / 2 - AWNING_CORNER)));
		stripe.add(new Area(new Ellipse2D.Double(pen.px(sx), pen.py(sy + AWNING_H - sw), pen.sz(sw), pen.sz(sw))));
		double left = i == 0 ? AWNING_CORNER : 0;
		double right = i == n - 1 ? AWNING_CORNER : 0;
		stripe.add(new Area(topRounded(sx, sy, sw, AWNING_CORNER * 2, left, right)));
		return stripe;
	}

	/** 위쪽 두 모서리만 둥근 사각형. */
	private Shape topRounded(double x, double y, double w, double h, double rl, double rr) {
		Path2D.Double p = new Path2D.Double();
		double X = pen.px(x), Y = pen.py(y), W = pen.sz(w) + 1, H = pen.sz(h), RL = pen.sz(rl), RR = pen.sz(rr);
		p.moveTo(X, Y + RL);
		p.quadTo(X, Y, X + RL, Y);
		p.lineTo(X + W - RR, Y);
		p.quadTo(X + W, Y, X + W, Y + RR);
		p.lineTo(X + W, Y + H);
		p.lineTo(X, Y + H);
		p.closePath();
		return p;
	}

	/** 어닝 위에 얹는 흰 이름표. 가운데 x 기준, 폭은 글자에 맞춰 늘어난다. */
	void label(Graphics2D g, double centerX, double top, String text) {
		float size = 48;
		int w = Math.max(197, pen.textWidth(g, text, size) + 64);
		Rectangle r = new Rectangle((int) Math.round(centerX - w / 2.0), (int) Math.round(top), w, 68);
		pen.box(g, r, 34, Color.WHITE, null, 0, 4, Theme.RED_SHADOW);
		pen.textInBox(g, text, r, size, Theme.TEXT);
	}

	/**
	 * 어닝 상자 한 벌: 상자 + 차양 + 이름표.
	 * lift 는 차양 위쪽이 상자 위쪽보다 얼마나 위에 있는지다. (작은 상자 16, 큰 상자 59)
	 */
	void awningPanel(Graphics2D g, Rectangle r, String name, int lift) {
		panel(g, r);
		double top = r.y - lift;
		awning(g, r.x - 13, r.width + 26, top, lift > 16 ? 48 : 65);   // 큰 상자는 줄이 촘촘하다
		label(g, r.x + r.width / 2.0, top + 15, name);
	}

	/** 작은 어닝 상자 (게임 화면). */
	void awningPanel(Graphics2D g, Rectangle r, String name) {
		awningPanel(g, r, name, 16);
	}

	/** 그림에 붙은 그림자 여백(Figma inset) 만큼 r 을 넓혀 그린다. */
	private void insetImage(Graphics2D g, Image img, Rectangle r, double ix, double iy, double kw, double kh) {
		pen.drawImage(g, img, new Rectangle((int) Math.round(r.x - r.width * ix), (int) Math.round(r.y - r.height * iy),
				(int) Math.round(r.width * kw), (int) Math.round(r.height * kh)));
	}

	/** 손그림 타원 버튼. 그림에 그림자가 붙어 있어서 타원 자리보다 조금 크게 그린다. */
	void ovalButton(Graphics2D g, Rectangle r, String text, float size) {
		insetImage(g, OVAL, r, 0.0268, 0.0532, 1.0541, 1.1524);
		pen.textInBox(g, text, r, size, Theme.TITLE_TEXT);
	}

	/** 작은 타원 버튼 (결과 카드의 다시하기 / 메인으로). 키보드로 고른 버튼은 글자가 빨갛다. */
	void smallOval(Graphics2D g, Rectangle r, String text, float size, boolean selected) {
		insetImage(g, OVAL_SMALL, r, 0.045, 0.0718, 1.0912, 1.205);
		pen.textInBox(g, text, r, size, selected ? Theme.RED : Color.BLACK);
	}

	/** 오른쪽을 가리키는 빨간 삼각형. (x = 오른쪽 꼭짓점, centerY = 세로 가운데) */
	void arrow(Graphics2D g, double x, double centerY, double size) {
		double h = size, w = size * 0.866;
		Path2D.Double p = new Path2D.Double();
		p.moveTo(pen.px(x), pen.py(centerY));
		p.lineTo(pen.px(x - w), pen.py(centerY - h / 2));
		p.lineTo(pen.px(x - w), pen.py(centerY + h / 2));
		p.closePath();
		g.setColor(Theme.ARROW_RED);
		g.fill(p);
	}

	/** 화면 위 가운데의 크림색 제목 알약. (환경 설정 / 랭킹 / 상점) */
	void titlePill(Graphics2D g, String text) {
		int w = pen.textWidth(g, text, 48) + 134;
		Rectangle r = new Rectangle(DesignPainter.DESIGN_W / 2 - w / 2, 24, w, 110);
		pen.box(g, r, 55, Theme.CREAM, Theme.BROWN, 7, 8, Theme.BROWN_SHADOW);
		pen.textInBox(g, text, new Rectangle(r.x, r.y + 2, r.width, r.height), 48, Theme.TEXT);
	}

	/** 코인 알약. right 는 알약 오른쪽 끝. 그린 사각형을 돌려준다. */
	Rectangle coins(Graphics2D g, int right, int top) {
		return coinPill(g, right, top, Wallet.coinText(), 42, 40, 84);
	}

	/** 가격 알약. (상점) */
	Rectangle coinPill(Graphics2D g, int right, int top, String value, int coin, float size, int height) {
		int w = 10 + 16 + coin + 12 + pen.textWidth(g, value, size) + 26;
		Rectangle r = new Rectangle(right - w, top, w, height);
		pen.box(g, r, height / 2.0, Theme.CREAM, Theme.BROWN, 5, 5, Theme.BROWN_SHADOW);
		pen.drawImage(g, COIN_ICON, new Rectangle(r.x + 5 + 16, top + (height - coin) / 2, coin, coin));
		pen.textInBox(g, value, new Rectangle(r.x + 5 + 16 + coin + 12, top, pen.textWidth(g, value, size), height),
				size, Theme.TEXT);
		return r;
	}

	/** 키캡 한 칸. waiting 이면 새 키를 기다리는 칸이라 노랗게 빛난다. */
	void keycap(Graphics2D g, Rectangle r, String label, float size, boolean waiting) {
		if (waiting) {
			Rectangle ring = new Rectangle(r.x - 7, r.y - 7, r.width + 14, r.height + 14);
			pen.box(g, ring, 19, Theme.PINK, null, 0, 0, null);
			pen.box(g, r, 12, Theme.YELLOW, Theme.RED, 5, 0, null);
		} else {
			pen.box(g, r, 12, Color.WHITE, Theme.BROWN, 4, 0, null);
		}
		pen.textInBox(g, label, r, size, Theme.TEXT);
	}

	/** 작은 키캡 (안내 줄). 그림자가 있다. */
	void smallKeycap(Graphics2D g, Rectangle r, String label) {
		pen.box(g, r, 8, Color.WHITE, Theme.BROWN, 3, 3, Theme.BROWN_SHADOW_MID);
		pen.textInBox(g, label, r, 20, Theme.TEXT);
	}

	/** 두 칸짜리 토글. (ON/OFF, 주간/전체) 고른 쪽만 진한 갈색으로 채운다. */
	void toggle(Graphics2D g, Rectangle r, String left, String right, boolean leftOn, float size) {
		pen.box(g, r, r.height / 2.0, Color.WHITE, Theme.DARK_BROWN, 4, 0, null);
		int half = (r.width - 18) / 2;
		Rectangle a = new Rectangle(r.x + 9, r.y + 9, half, r.height - 18);
		Rectangle b = new Rectangle(r.x + 9 + half, r.y + 9, half, r.height - 18);
		pen.box(g, leftOn ? a : b, a.height / 2.0, Theme.DARK_BROWN, null, 0, 0, null);
		pen.textInBox(g, left, a, size, leftOn ? Color.WHITE : Theme.SUB_TEXT);
		pen.textInBox(g, right, b, size, leftOn ? Theme.SUB_TEXT : Color.WHITE);
	}

	/** 점선 가로줄. */
	void dashed(Graphics2D g, double x, double y, double w) {
		g.setColor(Theme.DASH);
		float unit = Math.max(1f, pen.sz(6));
		g.setStroke(new BasicStroke(Math.max(1, pen.sz(2)), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
				new float[] { unit, unit }, 0f));
		g.drawLine(pen.px(x), pen.py(y), pen.px(x + w), pen.py(y));
	}

	/** 실선 가로줄. */
	void solid(Graphics2D g, double x, double y, double w, Color color, double thick) {
		g.setColor(color);
		g.setStroke(new BasicStroke(Math.max(1, pen.sz(thick))));
		g.drawLine(pen.px(x), pen.py(y), pen.px(x + w), pen.py(y));
	}

	/**
	 * 판(화면 좌표)에 꼭 맞춘 보드 상자. 테두리(15)를 판 바깥에 두르므로
	 * 판과 테두리 사이에 빈틈이 생기지 않는다.
	 */
	void boardFrame(Graphics2D g, Rectangle b, Color border) {
		int bw = Math.max(1, pen.sz(15)), arc = pen.sz(30), dy = pen.sz(19);
		Shape outer = new RoundRectangle2D.Double(b.x - bw, b.y - bw, b.width + bw * 2, b.height + bw * 2, arc, arc);
		Area shadow = new Area(new RoundRectangle2D.Double(b.x - bw, b.y - bw + dy, b.width + bw * 2,
				b.height + bw * 2, arc, arc));
		shadow.subtract(new Area(outer));
		g.setColor(Theme.SHADOW);
		g.fill(shadow);
		g.setColor(border);
		g.fill(outer);
		g.setColor(Theme.BOARD_FILL);
		g.fill(b);
	}}
