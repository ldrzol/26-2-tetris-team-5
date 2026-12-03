package kr.ac.jbnu.se.tetris.game;

import kr.ac.jbnu.se.tetris.item.Attack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 활성화된 기믹을 관리하고, 각 훅을 모아서 GameBoard / Board 에 알려 준다. */
public class Gimmick {

    /** 플레이어가 누른 방향키가 어떤 동작인지 나타낸다. */
    public enum Input { LEFT, RIGHT, ROTATE_LEFT, ROTATE_RIGHT }

    // 레벨이 오를 때 무작위로 뽑는 기믹과 그 종류. 어떤 기믹이 들어가는지는 GimmickType 에 적혀 있다.
    private final Map<GimmickEffect, GimmickType> pool = createPool();

    private final List<GimmickEffect> available = new ArrayList<>(pool.keySet());   // 아직 안 켜진 기믹
    private final List<GimmickEffect> active = new ArrayList<>();          // 지금 켜져 있는 기믹 (오래된 순)
    private final Random rand = new Random();
    private final GameBoard game;
    private int appliedLevel = 1;

    public Gimmick(GameBoard game) {
        this.game = game;
    }

    /**
     * 레벨이 오른 만큼 기믹을 무작위로 하나씩 추가한다. (Board.afterAction 에서 매번 불러도 안전)
     * 그 레벨에서 열린 기믹만 나오고, 동시에 켜지는 수도 레벨마다 다르다. (LevelPolicy)
     */
    public void applyLevel(int level) {
        while (appliedLevel < level) {
            appliedLevel++;
            addRandom(appliedLevel);
        }
    }

    /** 모든 기믹이 열린 것으로 보고 하나를 무작위로 추가한다. (숨은 레벨처럼 레벨이 없는 곳) */
    public void addRandom() {
        addRandom(LevelPolicy.ALL_LEVELS);
    }

    /** 그 레벨에서 열린 기믹 중 아직 켜지지 않은 것 하나를 무작위로 추가한다. */
    void addRandom(int level) {
        int limit = Math.min(LevelPolicy.maxActive(level), LevelPolicy.MAX_ACTIVE);
        List<GimmickEffect> candidates = unlockedAvailable(level);
        if (limit <= 0 || candidates.isEmpty()) return;
        while (activeRandomCount() >= limit)
            remove(oldestRandom());                   // 이 레벨의 개수를 넘으면 가장 오래된 것을 끈다
        add(candidates.get(rand.nextInt(candidates.size())));
    }

    /**
     * 아직 안 켜진 기믹 중 그 레벨에서 열린 것. 그 레벨에서 뽑을 단계(LevelPolicy.inTier)가
     * 남아 있으면 그것만 돌려준다. 레벨 2 쉬움, 3·4 중간, 5 어려움 순으로 쌓인다.
     */
    private List<GimmickEffect> unlockedAvailable(int level) {
        List<GimmickEffect> all = new ArrayList<>();
        List<GimmickEffect> fresh = new ArrayList<>();
        for (GimmickEffect e : available) {
            GimmickType type = pool.get(e);
            if (!LevelPolicy.isUnlocked(type, level))
                continue;
            all.add(e);
            if (LevelPolicy.inTier(type, level))
                fresh.add(e);
        }
        return fresh.isEmpty() ? all : fresh;
    }

    /** 레벨에서 저절로 걸린 기믹이 지금 몇 개 켜져 있는지. (아이템으로 건 것은 세지 않는다) */
    private int activeRandomCount() {
        int count = 0;
        for (GimmickEffect e : active)
            if (pool.containsKey(e)) count++;
        return count;
    }

    private GimmickEffect oldestRandom() {
        for (GimmickEffect e : active)
            if (pool.containsKey(e)) return e;
        return null;
    }

    /** 기믹을 추가한다. 이미 켜져 있으면 무시하고, 가득 차 있으면 가장 오래된 기믹을 끈다. */
    void add(GimmickEffect effect) {
        if (active.contains(effect)) return;
        if (active.size() >= LevelPolicy.MAX_ACTIVE)
            remove(active.get(0));
        available.remove(effect);
        active.add(effect);
        effect.onActivate(game);
    }

    /**
     * 기믹을 끈다. 레벨에서 뽑는 기믹이면 다시 뽑힐 수 있게 돌려 놓고,
     * 아이템으로 생긴 일회성 효과면 그냥 버린다.
     */
    private void remove(GimmickEffect effect) {
        if (!active.remove(effect))
            return;
        if (pool.containsKey(effect))
            available.add(effect);
    }

    /** 새 게임을 시작할 때 초기화한다. */
    public void clear() {
        active.clear();
        available.clear();
        available.addAll(pool.keySet());
        appliedLevel = 1;
    }

    /** 1초마다 Board 가 호출한다. 시간이 다 된 효과는 여기서 꺼진다. */
    public void onSecond() {
        for (GimmickEffect e : new ArrayList<>(active)) {   // 도는 중에 목록이 바뀔 수 있다
            e.onSecond(game);
            if (e.expired())
                remove(e);
        }
    }

    /** 새 블록이 나올 때마다 GameBoard 가 호출한다. (블록마다 다시 뽑는 기믹용) */
    public void onSpawn() {
        for (GimmickEffect e : active) e.onSpawn(game);
    }

    /** 켜진 기믹들을 차례로 거쳐 입력을 바꾼다. */
    public Input remap(Input in) {
        for (GimmickEffect e : active) in = e.remap(in);
        return in;
    }

    public boolean blocksRotation() {
        for (GimmickEffect e : active) if (e.blocksRotation()) return true;
        return false;
    }

    public boolean hidesPiece() {
        for (GimmickEffect e : active) if (e.hidesPiece(game)) return true;
        return false;
    }

    /** true 면 판을 180도 돌려서 그린다. */
    public boolean flipsBoard() {
        for (GimmickEffect e : active) if (e.flipsBoard()) return true;
        return false;
    }

    /** true 면 새 블록이 나오지 않는다. */
    public boolean blocksSpawn() {
        for (GimmickEffect e : active) if (e.blocksSpawn()) return true;
        return false;
    }

    /** true 면 블록 두 개가 한 덩어리로 같이 떨어진다. */
    public boolean doublesPiece() {
        for (GimmickEffect e : active) if (e.doublesPiece()) return true;
        return false;
    }

    public double speedFactor() {
        double f = 1.0;
        for (GimmickEffect e : active) f *= e.speedFactor();
        return f;
    }

    /** 얻는 점수에 곱해진다. */
    public double scoreFactor() {
        double f = 1.0;
        for (GimmickEffect e : active) f *= e.scoreFactor();
        return f;
    }

    /**
     * 지금 켜져 있는 기믹들의 아이콘 경로 (오래된 순). 그림이 없는 기믹은 빠진다.
     *
     * 화면 쪽이 기믹 클래스를 직접 알 필요가 없도록 경로만 넘긴다.
     */
    public List<String> activeIcons() {
        List<String> icons = new ArrayList<>();
        for (GimmickEffect e : active)
            if (e.icon() != null)
                icons.add(e.icon());
        return icons;
    }

    /** activeIcons 와 같은 순서로, 각 기믹의 남은 시간 비율(0~1). 시간 제한이 없으면 -1. */
    public List<Double> activeRemaining() {
        List<Double> left = new ArrayList<>();
        for (GimmickEffect e : active)
            if (e.icon() != null)
                left.add(e.remaining());
        return left;
    }

    /**
     * 아이템 효과를 이 보드에 건다. 걸 기믹이 없는 아이템(교환)이면 아무 일도 하지 않는다.
     *
     * 바깥에서 기믹 클래스를 직접 만들지 않아도 되도록 여기서 한 번에 처리한다.
     * 쓸 때마다 새로 만들어야 남은 시간이 따로 돈다.
     */
    public void apply(Attack attack) {
        GimmickType type = GimmickType.of(attack);
        if (type != null)
            add(type.create());
    }

    private static Map<GimmickEffect, GimmickType> createPool() {
        Map<GimmickEffect, GimmickType> effects = new LinkedHashMap<>();
        for (GimmickType type : GimmickType.pool())
            effects.put(type.create(), type);
        return effects;
    }
}
