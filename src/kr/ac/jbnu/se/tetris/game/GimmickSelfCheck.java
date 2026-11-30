package kr.ac.jbnu.se.tetris.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import kr.ac.jbnu.se.tetris.Resources;
import kr.ac.jbnu.se.tetris.item.Attack;

/**
 * 기믹 클래스들을 점검한다. (예전에 Gimmick.main 에 있던 점검을 옮기고 늘렸다)
 *
 * 아이콘은 없어도 그냥 안 그려지기만 해서 오타를 눈으로 잡기 어렵다. 그래서 적어 둔 경로가
 * 실제로 있는지, 아이템마다 거는 기믹이 있는지를 확인한다.
 *
 * 실행: java kr.ac.jbnu.se.tetris.game.GimmickSelfCheck
 */
public final class GimmickSelfCheck {

    private static int failures = 0;

    private GimmickSelfCheck() {
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            failures++;
            System.out.println("실패: " + message);
        }
    }

    public static void main(String[] args) {
        poolKeepsOrder();
        everyAttackHasEffect();
        attackMapsToSameEffectAsBefore();
        effectsAreCreatedFresh();
        iconsExist();
        keyRemaps();
        periodicEffectsFireOnTime();
        plusLineAddsRowOnActivate();
        System.out.println(failures == 0 ? "GimmickSelfCheck: 통과" : "GimmickSelfCheck: 실패 " + failures);
        System.exit(failures == 0 ? 0 : 1);
    }

    private static List<String> names(List<GimmickType> types) {
        List<String> names = new ArrayList<>();
        for (GimmickType t : types)
            names.add(t.create().name());
        return names;
    }

    /** 레벨에서 뽑는 기믹 13개와 그 순서가 분리 전과 같다. */
    private static void poolKeepsOrder() {
        List<String> expected = Arrays.asList("SPEED UP", "FADE", "NO ROTATE", "REVERSE KEYS", "INVISIBLE",
                "FLIP 180", "PLUS LINE", "RANDOM KEYS", "SPIN", "ERASE 1x1", "ERASE CROSS",
                "ERASE SQUARE", "ERASE LINE");
        check(expected.equals(names(GimmickType.pool())), "pool 의 기믹 목록이 달라짐: " + names(GimmickType.pool()));
    }

    /** 교환(SWAP)만 빼고 모든 아이템에 거는 기믹이 있다. */
    private static void everyAttackHasEffect() {
        for (Attack a : Attack.values()) {
            GimmickType type = GimmickType.of(a);
            if (a == Attack.SWAP)
                check(type == null, "SWAP 은 걸 기믹이 없어야 한다");
            else
                check(type != null, a.label + " 에 대응하는 기믹이 없다");
        }
    }

    /** 아이템이 거는 기믹이 분리 전 switch 문과 같다. */
    private static void attackMapsToSameEffectAsBefore() {
        expectName(Attack.TINY, "ERASE 1x1");
        expectName(Attack.SPEED, "SPEED UP");
        expectName(Attack.REVERSE, "REVERSE KEYS");
        expectName(Attack.LOCK, "LOCKED");
        expectName(Attack.TWIN, "TWIN");
        expectName(Attack.SCORE_X2, "SCORE x2");
        expectName(Attack.REST, "REST");
        expectName(Attack.RANDOM_KEYS, "RANDOM KEYS");
        expectName(Attack.SPIN, "SPIN");
        expectName(Attack.FADE, "FADE");
        expectName(Attack.GRAVITY, "FLIP 180");
        expectName(Attack.FLOOR, "PLUS LINE");
        expectName(Attack.INVISIBLE, "INVISIBLE");
        expectName(Attack.NO_ROTATE, "NO ROTATE");
        for (int i = 0; i < 30; i++) {
            String name = GimmickType.of(Attack.BOMB).create().name();
            check(Arrays.asList("ERASE CROSS", "ERASE SQUARE", "ERASE LINE").contains(name),
                    "폭탄이 한 칸짜리를 던짐: " + name);
        }
    }

    private static void expectName(Attack attack, String expected) {
        String actual = GimmickType.of(attack).create().name();
        check(expected.equals(actual), attack.label + " 가 " + expected + " 가 아니라 " + actual);
    }

    /** 쓸 때마다 새로 만들어야 남은 시간이 따로 돈다. */
    private static void effectsAreCreatedFresh() {
        check(GimmickType.SCORE_BOOST.create() != GimmickType.SCORE_BOOST.create(),
                "create 가 같은 객체를 돌려줌");
        Gimmick a = new GameBoard().getGimmick();
        a.apply(Attack.SCORE_X2);
        a.onSecond();
        Gimmick b = new GameBoard().getGimmick();
        b.apply(Attack.SCORE_X2);
        check(a.scoreFactor() == 2.0 && b.scoreFactor() == 2.0, "아이템 효과가 안 걸림");
    }

    private static void iconsExist() {
        List<GimmickEffect> all = new ArrayList<>();
        for (GimmickType t : GimmickType.values())
            all.add(t.create());
        for (Attack a : Attack.values())
            check(Resources.find(a.icon) != null, a.label + " 의 아이콘 파일이 없다: " + a.icon);
        for (GimmickEffect e : all)
            check(e.icon() == null || Resources.find(e.icon()) != null,
                    e.name() + " 의 아이콘 파일이 없다: " + e.icon());
    }

    private static void keyRemaps() {
        swapsAreInverses();
        reverseKeysFlipsAll();
        randomKeysCoversAllCases();
        flipBoardToggles();
    }

    private static void swapsAreInverses() {
        for (Gimmick.Input in : Gimmick.Input.values()) {
            check(KeyRemap.swapMove(KeyRemap.swapMove(in)) == in, "swapMove 를 두 번 하면 원래대로");
            check(KeyRemap.swapRotate(KeyRemap.swapRotate(in)) == in, "swapRotate 를 두 번 하면 원래대로");
        }
        check(KeyRemap.swapMove(Gimmick.Input.LEFT) == Gimmick.Input.RIGHT, "swapMove LEFT");
        check(KeyRemap.swapMove(Gimmick.Input.ROTATE_LEFT) == Gimmick.Input.ROTATE_LEFT, "swapMove 는 회전을 안 바꿈");
        check(KeyRemap.swapRotate(Gimmick.Input.ROTATE_LEFT) == Gimmick.Input.ROTATE_RIGHT, "swapRotate ROTATE_LEFT");
        check(KeyRemap.swapRotate(Gimmick.Input.LEFT) == Gimmick.Input.LEFT, "swapRotate 는 이동을 안 바꿈");
    }

    private static void reverseKeysFlipsAll() {
        ReverseKeys reverse = new ReverseKeys();
        check(reverse.remap(Gimmick.Input.LEFT) == Gimmick.Input.RIGHT
                && reverse.remap(Gimmick.Input.RIGHT) == Gimmick.Input.LEFT
                && reverse.remap(Gimmick.Input.ROTATE_LEFT) == Gimmick.Input.ROTATE_RIGHT
                && reverse.remap(Gimmick.Input.ROTATE_RIGHT) == Gimmick.Input.ROTATE_LEFT,
                "ReverseKeys 는 네 입력을 모두 뒤집어야 한다");
    }

    /** 무작위 키: 이동과 회전을 각각 뒤집거나 그대로 두는 경우가 모두 나온다. */
    private static void randomKeysCoversAllCases() {
        RandomKeys random = new RandomKeys();
        GameBoard game = new GameBoard();
        boolean[] seen = new boolean[4];   // 이동 뒤집힘, 이동 그대로, 회전 뒤집힘, 회전 그대로
        for (int i = 0; i < 200; i++) {
            random.onSpawn(game);
            Gimmick.Input move = random.remap(Gimmick.Input.LEFT);
            Gimmick.Input rotate = random.remap(Gimmick.Input.ROTATE_LEFT);
            check(move == Gimmick.Input.LEFT || move == Gimmick.Input.RIGHT, "RandomKeys 이동 결과가 이상함");
            check(rotate == Gimmick.Input.ROTATE_LEFT || rotate == Gimmick.Input.ROTATE_RIGHT,
                    "RandomKeys 회전 결과가 이상함");
            seen[move == Gimmick.Input.RIGHT ? 0 : 1] = true;
            seen[rotate == Gimmick.Input.ROTATE_RIGHT ? 2 : 3] = true;
        }
        check(seen[0] && seen[1] && seen[2] && seen[3], "RandomKeys 가 뒤집기와 그대로를 모두 뽑아야 한다");
    }

    /** 판 뒤집기: 켜지면 좌우만 뒤집고, 90초 뒤 원래대로, 다시 90초 뒤 뒤집힌다. */
    private static void flipBoardToggles() {
        GameBoard game = new GameBoard();
        FlipBoard flip = new FlipBoard();
        flip.onActivate(game);
        check(flip.flipsBoard() && flip.remap(Gimmick.Input.LEFT) == Gimmick.Input.RIGHT
                && flip.remap(Gimmick.Input.ROTATE_LEFT) == Gimmick.Input.ROTATE_LEFT,
                "FlipBoard 는 켜지는 순간 뒤집혀야 하고 회전은 그대로여야 한다");
        passSeconds(flip, game, 89);
        check(flip.flipsBoard(), "FlipBoard 가 89초에 벌써 돌아옴");
        flip.onSecond(game);
        check(!flip.flipsBoard() && flip.remap(Gimmick.Input.LEFT) == Gimmick.Input.LEFT,
                "FlipBoard 가 90초에 원래대로 돌아와야 한다");
        passSeconds(flip, game, 90);
        check(flip.flipsBoard(), "FlipBoard 가 180초에 다시 뒤집혀야 한다");
    }

    private static void passSeconds(GimmickEffect effect, GameBoard game, int seconds) {
        for (int i = 0; i < seconds; i++)
            effect.onSecond(game);
    }

    /** PeriodicEffect: 정해진 초마다 한 번, 켤 때마다 센 초는 처음부터. */
    private static void periodicEffectsFireOnTime() {
        // 지울 블록 하나를 놓고 16초마다 EraseDot 가 지우는지 본다
        GameBoard g = new GameBoard();
        g.field().set(3, 0, Tetrominoes.T_SHAPE, 0);
        EraseDot dot = new EraseDot();
        dot.onActivate(g);
        for (int i = 0; i < 15; i++)
            dot.onSecond(g);
        check(g.shapeAt(3, 0) != Tetrominoes.NO_SHAPE, "EraseDot 가 16초 전에 지움");
        dot.onSecond(g);
        check(g.shapeAt(3, 0) == Tetrominoes.NO_SHAPE, "EraseDot 가 16초에 지워야 한다");

        // 다시 켜면 센 초가 처음으로 돌아간다
        g.field().set(3, 0, Tetrominoes.T_SHAPE, 0);
        for (int i = 0; i < 8; i++)
            dot.onSecond(g);
        dot.onActivate(g);
        for (int i = 0; i < 15; i++)
            dot.onSecond(g);
        check(g.shapeAt(3, 0) != Tetrominoes.NO_SHAPE, "다시 켠 뒤에도 옛 초를 이어서 셈");
        dot.onSecond(g);
        check(g.shapeAt(3, 0) == Tetrominoes.NO_SHAPE, "다시 켠 뒤 16초에 지워야 한다");

        // 쌓인 블록이 없으면 아무 일도 없다
        GameBoard empty = new GameBoard();
        EraseCross cross = new EraseCross();
        cross.onActivate(empty);
        for (int i = 0; i < 16; i++)
            cross.onSecond(empty);
        check(stacked(empty) == 0, "빈 판에서 EraseCross 가 무언가 지움");

        // 폭탄 모양: 4가지 모양의 칸 수가 1, 5, 9, 4 중 하나
        for (int i = 0; i < 50; i++) {
            int n = EraseShape.randomOffsets().length;
            check(n == 1 || n == 4 || n == 5 || n == 9, "폭탄 모양 칸 수가 이상함: " + n);
        }
    }

    private static int stacked(GameBoard g) {
        int n = 0;
        for (int y = 0; y < GameBoard.HEIGHT; y++)
            for (int x = 0; x < GameBoard.WIDTH; x++)
                if (g.shapeAt(x, y) != Tetrominoes.NO_SHAPE)
                    n++;
        return n;
    }

    /** PlusLine: 켜지는 순간 한 줄, 그 뒤 20초마다 한 줄. */
    private static void plusLineAddsRowOnActivate() {
        GameBoard g = new GameBoard();
        PlusLine plus = new PlusLine();
        plus.onActivate(g);
        check(stacked(g) == GameBoard.WIDTH - 1, "켜지는 순간 구멍 하나짜리 줄이 한 줄 생겨야 한다: " + stacked(g));
        for (int i = 0; i < 19; i++)
            plus.onSecond(g);
        check(stacked(g) == GameBoard.WIDTH - 1, "20초 전에 줄이 더 생김");
        plus.onSecond(g);
        check(stacked(g) == 2 * (GameBoard.WIDTH - 1), "20초에 한 줄이 더 생겨야 한다: " + stacked(g));
    }
}
