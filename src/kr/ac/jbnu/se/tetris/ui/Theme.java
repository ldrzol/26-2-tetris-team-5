package kr.ac.jbnu.se.tetris.ui;

import kr.ac.jbnu.se.tetris.Resources;
import kr.ac.jbnu.se.tetris.item.Skin;
import kr.ac.jbnu.se.tetris.save.Wallet;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;
import java.util.logging.Logger;

/**
 * 화면 전체의 색·폰트·블록 스킨을 한 곳에 모은다. (R3: 여러 파일에 흩어져 있던 색을 옮겨 왔다)
 *
 * 색 하나를 바꿀 때 이 파일만 고치면 된다. Figma "리팩" 화면들의 색을 그대로 옮겼다.
 */
final class Theme {

	/** 창 바탕 (그림이 덮지 못한 틈) */
	static final Color BG = new Color(0xBFE6F7);

	/** 상자 테두리 갈색 */
	static final Color BROWN = new Color(0xA8693F);
	/** 진한 갈색 (토글, 버튼 테두리) */
	static final Color DARK_BROWN = new Color(0x5A3424);
	/** 기본 글자 색 */
	static final Color TEXT = new Color(0x4B2E1F);
	/** 흐린 글자 색 (표 머리, 설명) */
	static final Color SUB_TEXT = new Color(0x8A6A55);
	/** 메뉴 제목 / 타원 버튼 글자 */
	static final Color TITLE_TEXT = new Color(0x3D3D3D);
	/** 점선 구분선 */
	static final Color DASH = new Color(0xD9C2A8);

	/** 크림색 바탕 (코인 알약, 제목 알약) */
	static final Color CREAM = new Color(0xFFF9EC);
	/** 상점 카드 바탕 (크림보다 조금 밝다) */
	static final Color CARD_FILL = new Color(0xFFFDF7);
	/** 반투명 크림 (Hold / Next / Score 상자 안) */
	static final Color PANEL_FILL = new Color(255, 249, 236, 204);
	/** 보드 안쪽 하늘색 */
	static final Color BOARD_FILL = new Color(0xE4F8FF);
	/** 보드 격자 (하늘색 판 위에 보이도록 연한 갈색) */
	static final Color GRID = alpha(BROWN, 60);
	/** 쓰레기 줄 블록 */
	static final Color GARBAGE = new Color(153, 153, 153);

	/** 빨강 (1P, 시작하기, 고른 줄 테두리) */
	static final Color RED = new Color(0xC9452F);
	/** 진한 빨강 (시작하기 버튼 테두리·그림자) */
	static final Color DARK_RED = new Color(0x8E2E1E);
	/** 파랑 (2P) */
	static final Color BLUE = new Color(0x2E6BC4);
	/** 노랑 (음량 눈금, 내 기록 줄) */
	static final Color YELLOW = new Color(0xFFCF5A);
	/** 진한 노랑 (대전 아이템 칸 이름표) */
	static final Color GOLD = new Color(0xF8D257);
	/** 연한 노랑 (안내 줄, 고른 스킨) */
	static final Color LIGHT_YELLOW = new Color(0xFCE9BD);
	/** 선택 화살표 빨강 */
	static final Color ARROW_RED = new Color(0xEA0000);
	/** 연분홍 (메뉴 버튼 고리) */
	static final Color PINK = new Color(0xF3A99A);
	/** 진 쪽 결과 배지 회색 */
	static final Color LOSE_FILL = new Color(0xA7A7A7);
	/** 대전 결과 배지 [0] = 1P 하늘, [1] = 2P 분홍 */
	static final Color[] PLAYER_BADGE = { new Color(0x89C8FD), new Color(0xFAB7CD) };
	/** 땅따먹기 떨어지는 블록 테두리 [0] = 1P 하늘, [1] = 2P 분홍 (배지 색을 판 위에서 보이게 조금 진하게) */
	static final Color[] PLAYER_OUTLINE = { new Color(0x4FA3EC), new Color(0xEE7FA6) };
	/** 랭킹 메달 금·은·동, 메달 없는 순위 고리 */
	static final Color[] MEDAL = { new Color(0xFFD45A), new Color(0xDDE1E6), new Color(0xE3A36B) };
	static final Color PLAIN_RING = new Color(0xE8C9B6);
	/** 꺼진 버튼 (설정 화면) */
	static final Color OFF = new Color(0x6B665C);

	/** 어닝(가게 차양) 빨강과 그 아래 그림자 */
	static final Color AWNING = new Color(0xF97860);
	static final Color AWNING_SHADOW = new Color(0xDDC590);

	/** 일시정지 / 결과 카드 */
	static final Color DARK_CARD = new Color(0x3A3934);
	static final Color DARK_CARD_BORDER = new Color(0xA8641A);

	/** 대전 점수판 칠판 초록 */
	static final Color CHALK = new Color(0x004701);

	/** 그림자 */
	static final Color SHADOW = new Color(0, 0, 0, 64);
	/** 옅은 그림자 (작은 토글) */
	static final Color SOFT_SHADOW = new Color(0, 0, 0, 38);
	/** 빨간 그림자 (흰 알약 버튼) */
	static final Color RED_SHADOW = new Color(200, 0, 0, 64);
	/** 덮개 뒤를 어둡게 */
	static final Color SCRIM = new Color(29, 29, 29, 82);

	/** 갈색 그림자. 진하기만 다르게 여러 곳에서 쓴다. */
	static final Color BROWN_SHADOW = alpha(BROWN, 230);
	static final Color BROWN_SHADOW_MID = alpha(BROWN, 204);
	static final Color BROWN_SHADOW_LIGHT = alpha(BROWN, 153);

	/**
	 * 프로젝트에 같이 넣은 글꼴. 앞에서부터 쓴다.
	 *  - 학교안심 둥근미소 B (KERIS, OFL, font/OFL-Dunggeunmiso.txt) : 통통하고 둥근 글씨
	 *  - 주아체 (OFL, font/OFL.txt) : 예전 글꼴, 위 파일을 못 읽을 때
	 */
	private static final String[] FONT_FILES = { "font/HakgyoansimDunggeunmiso-B.ttf", "font/Jua-Regular.ttf" };

	/** 파일이 없을 때 찾아볼, 이 컴퓨터에 설치된 폰트 이름. */
	private static final String SYSTEM_FONT_NAME = "배달의민족 주아";

	private static final Font BASE = loadFont();

	/** 글꼴에 없는 기호(← · … − 등)를 대신 그릴 글꼴. 크기는 쓰는 쪽에서 deriveFont 로 맞춘다. */
	static final Font FALLBACK_FONT = new Font(Font.DIALOG, Font.BOLD, 12);

	private Theme() {
	}

	/** 같은 색에 투명도만 다르게. */
	static Color alpha(Color c, int alpha) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
	}

	static Font font(float size) {
		return BASE.deriveFont(size);
	}

	/** 블록을 칠할 스킨. 상점에서 고른 것을 쓴다. (화면이 Wallet 을 직접 읽지 않게 여기만 거친다) */
	static Skin skin() {
		return Wallet.skin();
	}

	/**
	 * 폰트를 구하는 순서:
	 *   1) 프로젝트 안의 폰트 파일       - 팀원 모두에게 똑같이 보인다
	 *   2) 설치된 SYSTEM_FONT_NAME     - 내 화면에서만 보인다
	 *   3) 기본 폰트                   - 최후의 수단
	 */
	private static Font loadFont() {
		for (String file : FONT_FILES) {
			try (InputStream in = Resources.open(file)) {
				if (in != null)
					return Font.createFont(Font.TRUETYPE_FONT, in);
			} catch (IOException | FontFormatException ignored) {
				// 다음 후보로 넘어간다
			}
		}
		Font installed = new Font(SYSTEM_FONT_NAME, Font.PLAIN, 12);
		if (installed.getFamily().equals(SYSTEM_FONT_NAME))
			return installed;

		Logger.getLogger(Theme.class.getName()).warning("폰트를 찾지 못했습니다. 기본 폰트로 실행합니다.");
		return new Font(Font.SANS_SERIF, Font.BOLD, 12);
	}
}
