package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.Resources;
import kr.ac.jbnu.se.tetris.game.Board;
import kr.ac.jbnu.se.tetris.game.GameBoard;
import kr.ac.jbnu.se.tetris.game.Shape;
import kr.ac.jbnu.se.tetris.game.Tetrominoes;
import kr.ac.jbnu.se.tetris.item.Skin;
import kr.ac.jbnu.se.tetris.save.Settings;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * 보드 한 판을 그리는 화면. (R2: Board 에 섞여 있던 그리기를 옮겨 왔다)
 *
 * Board 는 규칙·타이머만 갖고, 이 패널은 Board 를 읽어서 칸·고스트·떨어지는 블록·격자·
 * 줄 삭제 깜빡임을 그린다. Board 가 바뀌면 repaint 를 불러 달라고 등록해 둔다.
 */
class BoardView extends JPanel {

	/** tile.png 안에서 테두리가 차지하는 비율 (8px / 176px) */
	private static final double BORDER_RATIO = 8.0 / 176.0;
	private static final float GHOST_ALPHA = 0.3f;

	private static final BufferedImage SRC_TILE = loadTile();
	private static final BufferedImage GARBAGE_TILE = tint(SRC_TILE, Theme.GARBAGE);

	/** 스킨별로 물들인 타일. 한 번 만들어 두고 다시 쓴다. */
	private static final Map<Skin, BufferedImage[]> TILES = new EnumMap<>(Skin.class);

	private final transient Board board;

	// 이펙트: 판 위를 잠깐 색으로 덮고(번쩍임), 공격받으면 좌우로 흔든다
	private static final int EFFECT_MS = 400;
	private static final int SHAKE_PX = 8;
	private static final int EFFECT_ALPHA = 110;
	private transient Color effect;
	private boolean shake;
	private long effectEnd;
	private final transient Timer effectFrames = new Timer(30, e -> effectFrame());

	/** [다방향] 그릴 때 돌리는 횟수(90도 단위). 0 이면 보통 테트리스와 같다 */
	private int turns = 0;

	// 그리드는 칸 크기가 바뀔 때만 한 번 그려 두고, 매 프레임에는 그림 한 장만 찍는다.
	private transient BufferedImage gridCache;
	private int gridCacheW = -1;
	private int gridCacheH = -1;

	BoardView(Board board) {
		this.board = board;
		board.onView(this::repaint);
	}

	Board board() {
		return board;
	}

	/** 판을 color 로 잠깐 번쩍인다. shake 면 좌우로도 흔든다. (아이템 사용·공격받음·피버) */
	void effect(Color color, boolean shake) {
		this.effect = color;
		this.shake = shake;
		this.effectEnd = System.currentTimeMillis() + EFFECT_MS;
		effectFrames.start();
	}

	private void effectFrame() {
		if (effectLeft() <= 0)
			effectFrames.stop();
		repaint();
	}

	/** 남은 이펙트 비율. 1 = 방금 시작, 0 = 끝. */
	private double effectLeft() {
		return Math.max(0, effectEnd - System.currentTimeMillis()) / (double) EFFECT_MS;
	}

	private int shakeOffset() {
		if (!shake || effectLeft() <= 0)
			return 0;
		return (int) Math.round(Math.sin(System.currentTimeMillis() / 20.0) * SHAKE_PX * effectLeft());
	}

	private void paintEffect(Graphics g) {
		double left = effectLeft();
		if (effect == null || left <= 0)
			return;
		g.setColor(Theme.alpha(effect, (int) (EFFECT_ALPHA * left)));
		g.fillRect(0, 0, getWidth(), getHeight());
	}

	/**
	 * [다방향] 판을 90도씩 돌려 그린다. 규칙은 그대로고 보이는 방향만 바뀐다.
	 * 0 = 아래로, 1 = 왼쪽으로, 2 = 위로, 3 = 오른쪽으로 떨어져 보인다.
	 */
	void setTurns(int turns) {
		this.turns = ((turns % 4) + 4) % 4;
		repaint();
	}

	// 칸 크기는 패널의 실제 크기에서 계산하므로, 보드가 작아지면 칸도 같이 작아진다
	// (90도 돌려 그릴 때는 패널의 가로/세로가 뒤바뀐다)
	private int cellW() {
		return (sideways() ? getHeight() : getWidth()) / GameBoard.WIDTH;
	}

	private int cellH() {
		return (sideways() ? getWidth() : getHeight()) / GameBoard.VISIBLE_HEIGHT;
	}

	private boolean sideways() {
		return turns % 2 != 0;
	}

	/** 화면 그리기. 격자 -> 쌓인 블록 -> 고스트 -> 떨어지는 블록 -> 줄 삭제 깜빡임 순서. */
	@Override
	protected void paintComponent(Graphics g0) {
		super.paintComponent(g0);
		GameBoard game = board.getGame();
		Graphics2D g = boardSpace(g0, game);

		if (Settings.grid())                 // [설정] 그리드 표시
			drawGrid(g);
		drawStack(g, game);
		if (!game.getGimmick().hidesPiece())   // [기믹] INVISIBLE 이면 블록과 고스트를 둘 다 숨긴다
			drawPiece(g, game);
		board.flash().draw(g, 0, cellW(), cellH());
		g.dispose();
		paintEffect(g0);
	}

	/** 판을 패널 한가운데에 놓고, [다방향]·[FLIP] 이면 돌린 좌표계. 판 왼쪽 위가 (0, 0) 이다. */
	private Graphics2D boardSpace(Graphics g0, GameBoard game) {
		int boardW = GameBoard.WIDTH * cellW();
		int boardH = GameBoard.VISIBLE_HEIGHT * cellH();

		Graphics2D g = (Graphics2D) g0.create();
		// 이동량을 정수로 맞춘다. 소수 좌표가 끼면 선이 반 픽셀씩 흔들려 번쩍거린다.
		g.translate(getWidth() / 2 + shakeOffset(), getHeight() / 2);
		if (turns != 0)
			g.rotate(Math.PI / 2 * turns);
		g.translate(-(boardW / 2), -(boardH / 2));
		// 판 위쪽(숨김 줄)에 있는 블록의 테두리가 판 안으로 1px 삐져나오지 않게 위를 자른다
		g.clipRect(-boardW, 0, boardW * 3, boardH * 2);

		if (game.getGimmick().flipsBoard())   // [기믹] FLIP: 판 가운데를 기준으로 180도
			g.rotate(Math.PI, boardW / 2.0, boardH / 2.0);
		return g;
	}

	private void drawGrid(Graphics2D g) {
		int sw = cellW();
		int sh = cellH();
		int w = GameBoard.WIDTH * sw;
		int h = GameBoard.VISIBLE_HEIGHT * sh;
		if (w <= 0 || h <= 0)
			return;
		if (gridCache == null || gridCacheW != w || gridCacheH != h) {
			gridCache = gridImage(w, h, sw, sh);
			gridCacheW = w;
			gridCacheH = h;
		}
		g.drawImage(gridCache, 0, 0, null);
	}

	private static BufferedImage gridImage(int w, int h, int sw, int sh) {
		BufferedImage img = new BufferedImage(w + 1, h + 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D gc = img.createGraphics();
		gc.setColor(Theme.GRID);
		for (int j = 0; j <= GameBoard.WIDTH; j++)
			gc.drawLine(j * sw, 0, j * sw, h);
		for (int i = 0; i <= GameBoard.VISIBLE_HEIGHT; i++)
			gc.drawLine(0, i * sh, w, i * sh);
		gc.dispose();
		return img;
	}

	/** 이미 바닥에 쌓인 블록. */
	private void drawStack(Graphics2D g, GameBoard game) {
		for (int i = 0; i < GameBoard.VISIBLE_HEIGHT; ++i)
			for (int j = 0; j < GameBoard.WIDTH; ++j) {
				int y = GameBoard.VISIBLE_HEIGHT - i - 1;
				Tetrominoes shape = game.shapeAt(j, y);
				if (shape != Tetrominoes.NO_SHAPE)
					drawSquare(g, j, i, shape, game.colorAt(j, y));
			}
	}

	/** 고스트(설정이 켜져 있을 때)와 지금 떨어지는 블록. 숨김 줄(y >= VISIBLE_HEIGHT)은 위로 벗어나 잘린다. */
	private void drawPiece(Graphics2D g, GameBoard game) {
		Tetrominoes type = game.currentType();
		if (type == Tetrominoes.NO_SHAPE)
			return;
		if (Settings.ghost()) {
			Graphics2D ghost = (Graphics2D) g.create();
			ghost.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, GHOST_ALPHA));
			drawFalling(ghost, game, board.dropDistance());
			ghost.dispose();
		}
		drawFalling(g, game, 0);
	}

	/** 떨어지는 블록을 drop 칸 아래로 내려서 그린다. (0 이면 지금 자리) */
	private void drawFalling(Graphics2D g, GameBoard game, int drop) {
		for (int i = 0; i < game.pieceCount(); i++) {
			int row = GameBoard.VISIBLE_HEIGHT - (game.pieceY(i) - drop) - 1;
			drawSquare(g, game.pieceX(i), row, game.currentType(), game.getCurColor());
		}
	}

	/**
	 * 한 칸(정사각형)을 그린다. 쓰레기 블록만 회색 고정, 나머지는 색 번호를 따른다.
	 *
	 * 칸 크기보다 테두리 두께만큼 크게, 그 절반만큼 왼쪽/위로 밀어서 그린다.
	 * 그래야 테두리가 칸 경계선 위에 걸쳐져서, 블록끼리 붙어도 선이 겹쳐 그려질 뿐
	 * 두꺼워지지 않는다.
	 */
	private void drawSquare(Graphics g, int col, int row, Tetrominoes shape, int colorId) {
		int sw = cellW();
		int sh = cellH();
		drawTile(g, col * sw, row * sh, sw, sh, shape == Tetrominoes.GARBAGE_SHAPE ? -1 : colorId);
	}

	/** 화면 좌표 (x, y) 에 w x h 칸 하나. colorId 가 -1 이면 쓰레기 줄 회색. (땅따먹기 판도 쓴다) */
	static void drawTile(Graphics g, int x, int y, int w, int h, int colorId) {
		BufferedImage tile = colorId < 0 ? GARBAGE_TILE : tiles()[colorId];
		int border = Math.max(1, (int) Math.round(w * BORDER_RATIO));
		g.drawImage(tile, x - border / 2, y - border / 2, w + border, h + border, null);
	}

	/**
	 * Hold / Next 상자 안에 블록 모양 하나를 가운데 맞춰 그린다.
	 * 칸 크기는 상자에 맞춰 정하고, 사방에 반 칸씩 여백을 둔다.
	 */
	static void drawPreview(Graphics g, Tetrominoes shape, int colorId, Rectangle area) {
		if (shape == Tetrominoes.NO_SHAPE || shape == Tetrominoes.GARBAGE_SHAPE)
			return;

		Shape piece = new Shape();
		piece.setShape(shape);
		Rectangle span = span(piece);
		int cell = Math.max(1, Math.min(area.width / (span.width + 1), area.height / (span.height + 1)));
		int originX = area.x + (area.width - span.width * cell) / 2;
		int originY = area.y + (area.height - span.height * cell) / 2;

		BufferedImage tile = tiles()[colorId];
		int border = Math.max(1, (int) Math.round(cell * BORDER_RATIO));
		for (int i = 0; i < piece.size(); i++) {
			// 보드와 같은 규칙: y 가 클수록 아래쪽이다
			int x = originX + (piece.x(i) - span.x) * cell;
			int y = originY + (piece.y(i) - span.y) * cell;
			g.drawImage(tile, x - border / 2, y - border / 2, cell + border, cell + border, null);
		}
	}

	/** 블록이 차지하는 칸 범위. x, y = 가장 작은 칸, width, height = 칸 수. */
	private static Rectangle span(Shape piece) {
		int minX = piece.x(0);
		int maxX = minX;
		int minY = piece.y(0);
		int maxY = minY;
		for (int i = 1; i < piece.size(); i++) {
			minX = Math.min(minX, piece.x(i));
			maxX = Math.max(maxX, piece.x(i));
			minY = Math.min(minY, piece.y(i));
			maxY = Math.max(maxY, piece.y(i));
		}
		return new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
	}

	// 타일

	/** 지금 장착한 스킨의 타일. (흰 부분만 색이 되고 검은 테두리는 남는다) */
	private static BufferedImage[] tiles() {
		return TILES.computeIfAbsent(Theme.skin(), BoardView::makeTiles);
	}

	private static BufferedImage loadTile() {
		try {
			return ImageIO.read(Resources.find("blocks/tile.png"));
		} catch (IOException | IllegalArgumentException e) {
			throw new IllegalStateException("blocks/tile.png 를 찾을 수 없습니다", e);
		}
	}

	private static BufferedImage[] makeTiles(Skin skin) {
		BufferedImage[] tiles = new BufferedImage[GameBoard.COLOR_COUNT];
		for (int i = 0; i < tiles.length; i++)
			tiles[i] = tint(SRC_TILE, skin.colors[i]);
		return tiles;
	}

	/** 흰 부분에만 색이 입혀지도록 픽셀을 곱한다. (검은 테두리는 검은 채로 남는다) */
	private static BufferedImage tint(BufferedImage src, Color c) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++)
			for (int x = 0; x < src.getWidth(); x++)
				out.setRGB(x, y, tintPixel(src.getRGB(x, y), c));
		return out;
	}

	private static int tintPixel(int p, Color c) {
		int r = ((p >> 16) & 255) * c.getRed() / 255;
		int g = ((p >> 8) & 255) * c.getGreen() / 255;
		int b = (p & 255) * c.getBlue() / 255;
		return (p & 0xFF000000) | (r << 16) | (g << 8) | b;
	}
}
