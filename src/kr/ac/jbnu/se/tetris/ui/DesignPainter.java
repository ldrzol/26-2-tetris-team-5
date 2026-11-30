package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.Resources;
import kr.ac.jbnu.se.tetris.game.Tetrominoes;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.ImageIcon;

/**
 * DesignPanel 이 쓰는 기본 그리기 도구. (DesignPanel 에서 Extract Class)
 *
 * 디자인 좌표(2000x1422) → 화면 좌표 변환, 그림·배경·반투명 덮개, 글자, Figma 상자(box)를 맡는다.
 * 이것들을 조합한 부품(버튼·카드·키캡 등)은 DesignParts 에 있다.
 * 화면 클래스는 pen.box(...), pen.text(...) 처럼 디자인 좌표로만 부른다.
 */
final class DesignPainter {

	static final int DESIGN_W = 2000, DESIGN_H = 1422;

	/** 불러온 그림을 경로별로 기억해 둔다. 아래 그림 상수보다 먼저 선언해야 한다. */
	private static final Map<String, Image> IMAGE_CACHE = new HashMap<>();

	/** 크기(배경·덮개)와 그림 관찰자로 쓰는 화면. */
	private final Component target;
	private double scale = 1;
	private int originX, originY;

	DesignPainter(Component target) {
		this.target = target;
	}

	/** 없는 경로면 null 을 돌려준다. (drawImage 가 null 을 그냥 건너뛴다) */
	static Image image(String path) {
		if (path == null)
			return null;
		if (!IMAGE_CACHE.containsKey(path)) {   // 못 찾은 경로도 기억해서 다시 찾지 않는다
			URL url = Resources.find(path);
			IMAGE_CACHE.put(path, url == null ? null : new ImageIcon(url).getImage());
		}
		return IMAGE_CACHE.get(path);
	}

	// 좌표 변환
	/** 디자인 전체가 창 안에 들어가도록 배율을 정하고, 남는 여백만큼 가운데로 민다. */
	void update() {
		int w = target.getWidth(), h = target.getHeight();
		scale = Math.min(w / (double) DESIGN_W, h / (double) DESIGN_H);
		originX = (int) Math.round((w - DESIGN_W * scale) / 2);
		originY = (int) Math.round((h - DESIGN_H * scale) / 2);
	}

	int sz(double designLength) {
		return (int) Math.round(designLength * scale);
	}

	int px(double designX) {
		return originX + sz(designX);
	}

	int py(double designY) {
		return originY + sz(designY);
	}

	/** 디자인 사각형을 화면 사각형으로 바꾼다. */
	Rectangle screen(Rectangle r) {
		return new Rectangle(px(r.x), py(r.y), sz(r.width), sz(r.height));
	}

	/** 디자인 기준 글자 크기로 폰트를 만든다. */
	Font font(float designSize) {
		return Theme.font((float) (designSize * scale));
	}

	// 그림
	/** 배경 그림을 창에 꽉 차게 깐다. 비율은 유지하고, 넘치는 부분은 오른쪽·아래가 잘린다. */
	void background(Graphics2D g, Image img) {
		if (img == null)
			return;
		int iw = img.getWidth(target), ih = img.getHeight(target);
		if (iw <= 0 || ih <= 0)
			return;
		double k = Math.max(target.getWidth() / (double) iw, target.getHeight() / (double) ih);
		int w = (int) Math.ceil(iw * k), h = (int) Math.ceil(ih * k);
		g.drawImage(img, 0, (target.getHeight() - h) / 2, w, h, target);
	}

	void drawImage(Graphics2D g, Image img, Rectangle r) {
		if (img != null)
			g.drawImage(img, px(r.x), py(r.y), sz(r.width), sz(r.height), target);
	}

	/** 덮개 바탕 전체를 어둡게. */
	void drawScrim(Graphics2D g) {
		g.setColor(Theme.SCRIM);
		g.fillRect(0, 0, target.getWidth(), target.getHeight());
	}

	/** 상자 안쪽(테두리·어닝 아래)에 블록 미리보기를 그린다. */
	void preview(Graphics2D g, Rectangle area, Tetrominoes shape, int colorId) {
		BoardView.drawPreview(g, shape, colorId, screen(area));
	}

	// 글자
	/**
	 * drawString 대신 쓴다. 지금 글꼴에 없는 글자(← · … − 등)는 그 부분만 대체 글꼴로 그린다.
	 * (자바는 글꼴 파일에 없는 글자를 네모로 그려 버린다)
	 */
	void drawText(Graphics2D g, String s, int x, int baseline) {
		Font f = g.getFont();
		if (f.canDisplayUpTo(s) == -1) {
			g.drawString(s, x, baseline);
			return;
		}
		for (String[] run : runs(f, s)) {
			g.setFont(run[1] == null ? f : Theme.FALLBACK_FONT.deriveFont(f.getSize2D()));
			g.drawString(run[0], x, baseline);
			x += g.getFontMetrics().stringWidth(run[0]);
		}
		g.setFont(f);
	}

	/** drawText 로 그렸을 때의 화면 폭. */
	int stringWidth(Graphics2D g, String s) {
		Font f = g.getFont();
		if (f.canDisplayUpTo(s) == -1)
			return g.getFontMetrics().stringWidth(s);
		int w = 0;
		for (String[] run : runs(f, s))
			w += g.getFontMetrics(run[1] == null ? f : Theme.FALLBACK_FONT.deriveFont(f.getSize2D()))
					.stringWidth(run[0]);
		return w;
	}

	/** 글꼴로 그릴 수 있는 조각과 없는 조각으로 나눈다. [1] 이 null 이면 그릴 수 있는 조각이다. */
	private static List<String[]> runs(Font f, String s) {
		List<String[]> out = new ArrayList<>();
		int i = 0;
		while (i < s.length()) {
			boolean ok = f.canDisplay(s.codePointAt(i));
			int j = i;
			while (j < s.length() && f.canDisplay(s.codePointAt(j)) == ok)
				j += Character.charCount(s.codePointAt(j));
			out.add(new String[] { s.substring(i, j), ok ? null : "fallback" });
			i = j;
		}
		return out;
	}

	/** 글자를 화면 x 에서 시작해 디자인 top(글상자 위쪽)에 놓는다. 글꼴·색을 먼저 맞춘다. */
	private void place(Graphics2D g, String s, int screenX, double designTop) {
		drawText(g, s, screenX, py(designTop) + g.getFontMetrics().getAscent());
	}

	private void pick(Graphics2D g, float size, Color color) {
		g.setColor(color);
		g.setFont(font(size));
	}

	/** 글자를 디자인 좌표 (x, top) 에 놓는다. top 은 글상자 위쪽. */
	void text(Graphics2D g, String s, double designX, double designTop, float size, Color color) {
		pick(g, size, color);
		place(g, s, px(designX), designTop);
	}

	/** 글자 가운데를 designCenterX 에 맞춘다. */
	void textAt(Graphics2D g, String s, double designCenterX, double designTop, float size, Color color) {
		pick(g, size, color);
		place(g, s, px(designCenterX) - stringWidth(g, s) / 2, designTop);
	}

	/** 글자를 화면 가로 가운데에 놓는다. */
	void textCentered(Graphics2D g, String s, double designTop, float size, Color color) {
		textAt(g, s, DESIGN_W / 2.0, designTop, size, color);
	}

	/** 오른쪽 끝을 기준으로 글자를 놓는다. */
	void textRight(Graphics2D g, String s, double designRight, double designTop, float size, Color color) {
		pick(g, size, color);
		place(g, s, px(designRight) - stringWidth(g, s), designTop);
	}

	/** 상자 한가운데에 글자를 놓는다. */
	void textInBox(Graphics2D g, String s, Rectangle box, float size, Color color) {
		pick(g, size, color);
		int x = px(box.x) + (sz(box.width) - stringWidth(g, s)) / 2;
		FontMetrics fm = g.getFontMetrics();
		drawText(g, s, x, py(box.y) + (sz(box.height) + fm.getAscent() - fm.getDescent()) / 2);
	}

	/** 디자인 기준 글자 폭. */
	int textWidth(Graphics2D g, String s, float size) {
		g.setFont(font(size));
		return (int) Math.ceil(stringWidth(g, s) / scale);
	}

	/** 메뉴 화면의 큰 제목. */
	void menuTitle(Graphics2D g, String text, int top) {
		textCentered(g, text, top, 128, Theme.TITLE_TEXT);
	}

	// 부품 - 모양
	/** 디자인 좌표의 둥근 사각형을 화면 좌표 도형으로. */
	private Shape rr(double x, double y, double w, double h, double radius) {
		double r = Math.min(radius, Math.min(w, h) / 2);
		return new RoundRectangle2D.Double(px(x), py(y), sz(w), sz(h), sz(r * 2), sz(r * 2));
	}

	/**
	 * Figma 상자 하나. 테두리는 상자 '안쪽'에 그려지고, 그림자는 아래로 밀린 같은 모양이
	 * 상자 밖으로 삐져나온 부분만 보인다. (CSS box-shadow 와 같다)
	 * fill / border 가 null 이면 그 부분을 건너뛴다.
	 */
	void box(Graphics2D g, Rectangle r, double radius, Color fill, Color border, double borderW,
			double shadowDy, Color shadow) {
		Shape outer = rr(r.x, r.y, r.width, r.height, radius);
		if (shadow != null && shadowDy > 0) {
			Area s = new Area(rr(r.x, r.y + shadowDy, r.width, r.height, radius));
			s.subtract(new Area(outer));
			g.setColor(shadow);
			g.fill(s);
		}
		Shape inner = rr(r.x + borderW, r.y + borderW, r.width - borderW * 2, r.height - borderW * 2,
				Math.max(0, radius - borderW));
		if (fill != null) {
			g.setColor(fill);
			g.fill(border == null ? outer : inner);
		}
		if (border != null && borderW > 0) {
			Area ring = new Area(outer);
			ring.subtract(new Area(inner));
			g.setColor(border);
			g.fill(ring);
		}
	}
}
