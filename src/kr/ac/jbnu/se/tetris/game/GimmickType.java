package kr.ac.jbnu.se.tetris.game;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

import kr.ac.jbnu.se.tetris.item.Attack;

/**
 * 기믹의 종류 목록. 어떤 기믹이 있는지, 어떤 아이템이 어떤 기믹을 거는지가 여기 한곳에 적혀 있다.
 *
 * 새 기믹은 효과 클래스를 하나 만들고 여기에 한 줄만 추가한다.
 * 레벨이 오를 때 무작위로 뽑는 기믹(pool)은 위쪽에, 아이템에서만 걸리는 기믹은 아래쪽에 둔다.
 * 맨 뒤 숫자는 몇 레벨부터 무작위로 뽑히는지다. (쉬움 2 / 중간 3 / 어려움 5)
 * 아이템 전용 기믹은 레벨과 상관없어서 1 을 적는다.
 * 레벨마다 동시에 켜지는 개수는 LevelPolicy 가 정한다.
 * 아이템 전용 효과(잠그기, 점수 2배 등)는 pool 에 넣지 않는다. 혼자 하는 판에서 저절로
 * 걸리면 곤란하기 때문이다.
 */
enum GimmickType {

    // ---- 레벨에서 무작위로 뽑히는 기믹 (이 순서가 pool 순서) ----
    SPEED_UP(SpeedUp::new, Attack.SPEED, true, 2),
    FADE_BLOCKS(FadeBlocks::new, Attack.FADE, true, 3),
    NO_ROTATE(NoRotate::new, Attack.NO_ROTATE, true, 5),
    REVERSE_KEYS(ReverseKeys::new, Attack.REVERSE, true, 3),
    INVISIBLE(InvisiblePiece::new, Attack.INVISIBLE, true, 3),
    FLIP_BOARD(FlipBoard::new, Attack.GRAVITY, true, 3),
    PLUS_LINE(PlusLine::new, Attack.FLOOR, true, 2),
    RANDOM_KEYS(RandomKeys::new, Attack.RANDOM_KEYS, true, 3),
    SPIN_BLOCK(SpinBlock::new, Attack.SPIN, true, 5),
    ERASE_DOT(EraseDot::new, Attack.TINY, true, 2),
    ERASE_CROSS(EraseCross::new, null, true, 3),
    ERASE_SQUARE(EraseSquare::new, null, true, 3),
    ERASE_LINE(EraseLine::new, null, true, 3),

    // ---- 아이템에서만 걸리는 기믹 ----
    BOMB(GimmickType::randomBomb, Attack.BOMB, false, 1),
    NO_SPAWN(NoSpawn::new, Attack.LOCK, false, 1),
    TWIN_PIECES(TwinPieces::new, Attack.TWIN, false, 1),
    SCORE_BOOST(ScoreBoost::new, Attack.SCORE_X2, false, 1),
    REST_SPAWN(RestSpawn::new, Attack.REST, false, 1);

    private static final Random RANDOM = new Random();
    private static final Map<Attack, GimmickType> BY_ATTACK = new EnumMap<>(Attack.class);

    static {
        for (GimmickType type : values()) {
            if (type.attack != null)
                BY_ATTACK.put(type.attack, type);
        }
    }

    private final Supplier<GimmickEffect> factory;
    private final Attack attack;       // 이 기믹을 거는 아이템. 아이템이 없으면 null
    private final boolean inPool;      // 레벨이 오를 때 무작위로 뽑히는지
    private final int minLevel;        // 이 레벨부터 무작위로 뽑힌다. (아이템으로 거는 데는 영향 없음)

    GimmickType(Supplier<GimmickEffect> factory, Attack attack, boolean inPool, int minLevel) {
        this.factory = factory;
        this.attack = attack;
        this.inPool = inPool;
        this.minLevel = minLevel;
    }

    /** 이 기믹이 무작위로 뽑히기 시작하는 레벨. */
    int minLevel() {
        return minLevel;
    }

    /** 새 기믹을 만든다. 쓸 때마다 새로 만들어야 남은 시간이 따로 돈다. */
    GimmickEffect create() {
        return factory.get();
    }

    /** 레벨이 오를 때 무작위로 뽑히는 기믹 종류. (선언한 순서대로) */
    static List<GimmickType> pool() {
        List<GimmickType> pool = new ArrayList<>();
        for (GimmickType type : values()) {
            if (type.inPool)
                pool.add(type);
        }
        return pool;
    }

    /**
     * 아이템 하나가 거는 기믹의 종류. 걸 기믹이 없으면 null 이다.
     *
     * 블록 교환(SWAP)은 그 자리에서 한 번에 끝나므로 걸 기믹이 없다.
     */
    static GimmickType of(Attack attack) {
        return BY_ATTACK.get(attack);
    }

    /** 폭탄은 터지는 모양을 무작위로 고른다. (한 칸짜리는 1X1 아이템이 따로 있다) */
    private static GimmickEffect randomBomb() {
        GimmickEffect[] shapes = { new EraseCross(), new EraseSquare(), new EraseLine() };
        return shapes[RANDOM.nextInt(shapes.length)];
    }
}
