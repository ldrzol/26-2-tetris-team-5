package training.compare;

import kr.ac.jbnu.se.tetris.ai.Evaluator;
import kr.ac.jbnu.se.tetris.ai.HeuristicEvaluator;
import kr.ac.jbnu.se.tetris.ai.Move;
import kr.ac.jbnu.se.tetris.ai.NeuralEvaluator;
import kr.ac.jbnu.se.tetris.ai.NeuralNet;
import kr.ac.jbnu.se.tetris.ai.TetrisAI;
import kr.ac.jbnu.se.tetris.game.GameBoard;
import kr.ac.jbnu.se.tetris.game.Shape;
import kr.ac.jbnu.se.tetris.game.Tetrominoes;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class AiCompare {

    private static final int GAMES = 20;
    private static final int FIRST_SEED = 5000;   // 11/23 파이썬 비교(1000~1019)와 다른 시드

    private static final Tetrominoes[] PIECES = {
            Tetrominoes.Z_SHAPE, Tetrominoes.S_SHAPE, Tetrominoes.LINE_SHAPE, Tetrominoes.T_SHAPE,
            Tetrominoes.SQUARE_SHAPE, Tetrominoes.L_SHAPE, Tetrominoes.MIRRORED_L_SHAPE };

    private static class Bot {
        final String name;
        final TetrisAI ai;
        final double mistakeRate;

        Bot(String name, Evaluator evaluator, double mistakeRate) {
            this.name = name;
            this.ai = new TetrisAI(evaluator);
            this.mistakeRate = mistakeRate;
        }
    }

    private static class Result {
        int lines;
        int blocks;
        int maxHeight;
        boolean survived;
        long thinkNanos;
        long slowestNanos;
        int thinks;
    }

    /** 시드가 같으면 늘 같은 순서로 나오는 7-bag. */
    private static class Bag {
        private final Deque<Tetrominoes> queue = new ArrayDeque<>();
        private final Random random;

        Bag(long seed) {
            random = new Random(seed);
        }

        Tetrominoes next() {
            if (queue.isEmpty()) {
                List<Tetrominoes> all = new ArrayList<>(Arrays.asList(PIECES));
                Collections.shuffle(all, random);
                queue.addAll(all);
            }
            return queue.poll();
        }
    }

    public static void main(String[] args) throws IOException {
        int cap = args.length > 1 ? Integer.parseInt(args[1]) : 3000;

        // 가중치를 못 읽으면 여기서 바로 멈춘다 (기존 식으로 몰래 바뀌지 않게)
        Evaluator strong = new NeuralEvaluator(new NeuralNet(NeuralNet.WEIGHTS));
        Evaluator weak = new NeuralEvaluator(new NeuralNet("model/weights_easy.txt"));

        List<Bot> bots = new ArrayList<>();
        bots.add(new Bot("기존 AI (휴리스틱)", new HeuristicEvaluator(), 0.0));
        bots.add(new Bot("신경망 AI", strong, 0.0));
        // 아래 실수 확률은 AIplayer.Level 과 같은 숫자 (바꾸면 여기도 바꾸기)
        bots.add(new Bot("게임 쉬움 (실수 5%)", weak, 0.05));
        bots.add(new Bot("게임 보통 (실수 3%)", strong, 0.03));
        // 게임 어려움은 실수 0% 라서 "신경망 AI" 와 같다

        for (Bot bot : bots) {
            play(bot, 1, 300);   // 준비 운동: 자바는 처음 몇 번이 느려서 시간 재기 전에 돌려 둔다
        }

        List<Result[]> table = new ArrayList<>();
        try (PrintWriter csv = new PrintWriter(args[0], "UTF-8")) {
            csv.print('\uFEFF');
            csv.println("AI,seed,지운 줄,놓은 블록,최대 높이,끝까지 버팀,한 수 평균 ms(Java),한 수 최대 ms(Java)");
            System.out.println("한 판 최대 " + cap + "블록, " + GAMES + "판씩");
            for (Bot bot : bots) {
                Result[] results = new Result[GAMES];
                for (int i = 0; i < GAMES; i++) {
                    long seed = FIRST_SEED + (long) i;
                    Result r = play(bot, seed, cap);
                    results[i] = r;
                    csv.printf("%s,%d,%d,%d,%d,%s,%.4f,%.4f%n", bot.name, seed, r.lines, r.blocks, r.maxHeight,
                            r.survived ? "O" : "X", ms(r.thinkNanos) / r.thinks, ms(r.slowestNanos));
                }
                table.add(results);
                report(bot.name, results);
            }
        }
        duel(table.get(0), table.get(1));
        System.out.println("저장: " + args[0]);
    }

    private static Result play(Bot bot, long seed, int cap) {
        Bag bag = new Bag(seed);
        Random mistakes = new Random(seed * 31 + 7);
        Result r = new Result();
        GameBoard game = new GameBoard();
        game.setLevelProgression(false);
        game.setNext(bag.next());
        game.spawn();

        while (!game.isGameOver() && r.blocks < cap) {
            game.setNext(bag.next());   // 이 블록 다음에 나올 블록을 정해 둔다
            Move move = think(bot, game, mistakes, r);
            if (move != null) {
                steer(game, move);
            }
            game.hardDrop();
            r.blocks++;
            if (game.isClearing()) {
                game.finishClear();
                game.tick();            // 줄이 지워진 다음 블록은 다음 틱에 나온다
            }
            r.maxHeight = Math.max(r.maxHeight, stackHeight(game));
        }
        r.lines = game.getLinesRemoved();
        r.survived = !game.isGameOver();
        return r;
    }

    private static Move think(Bot bot, GameBoard game, Random mistakes, Result r) {
        Shape piece = game.getCurPiece();
        if (mistakes.nextDouble() < bot.mistakeRate) {
            return bot.ai.findRandomMove(game, piece);   // 일부러 실수
        }
        long start = System.nanoTime();
        Move move = bot.ai.findBestMove(game, piece);
        long spent = System.nanoTime() - start;
        r.thinkNanos += spent;
        r.slowestNanos = Math.max(r.slowestNanos, spent);
        r.thinks++;
        return move;
    }

    /** AIplayer.doOneAction 과 같은 순서로 블록을 옮긴다. */
    private static void steer(GameBoard game, Move move) {
        int rotations = move.rotationCount;
        while (rotations > 0) {
            if (game.rotateRight()) {
                rotations--;
            } else if (!game.moveDown()) {
                rotations = 0;
            }
        }
        while (game.getCurX() != move.x) {
            boolean moved = game.getCurX() < move.x ? game.moveRight() : game.moveLeft();
            if (!moved) {
                return;   // 길이 막히면 지금 자리에 떨어뜨린다
            }
        }
    }

    private static int stackHeight(GameBoard game) {
        for (int y = GameBoard.HEIGHT - 1; y >= 0; y--) {
            for (int x = 0; x < GameBoard.WIDTH; x++) {
                if (game.shapeAt(x, y) != Tetrominoes.NO_SHAPE) {
                    return y + 1;
                }
            }
        }
        return 0;
    }

    private static void report(String name, Result[] results) {
        double lines = 0;
        double blocks = 0;
        double height = 0;
        double nanos = 0;
        double thinks = 0;
        int min = Integer.MAX_VALUE;
        int survived = 0;
        for (Result r : results) {
            lines += r.lines;
            blocks += r.blocks;
            height += r.maxHeight;
            nanos += r.thinkNanos;
            thinks += r.thinks;
            min = Math.min(min, r.lines);
            survived += r.survived ? 1 : 0;
        }
        System.out.printf("%s | 평균 줄 %.1f | 최소 줄 %d | 평균 블록 %.1f | 평균 최대 높이 %.1f | 끝까지 %d/%d | 한 수 %.3f ms%n",
                name, lines / GAMES, min, blocks / GAMES, height / GAMES, survived, GAMES, nanos / thinks / 1e6);
    }

    /** 같은 블록 순서에서: 더 오래 버틴 쪽이 이기고, 똑같이 버텼으면 줄을 더 지운 쪽이 이긴다. */
    private static void duel(Result[] old, Result[] neural) {
        int win = 0;
        int lose = 0;
        int draw = 0;
        for (int i = 0; i < GAMES; i++) {
            int c = Integer.compare(neural[i].blocks, old[i].blocks);
            if (c == 0) {
                c = Integer.compare(neural[i].lines, old[i].lines);
            }
            if (c > 0) {
                win++;
            } else if (c < 0) {
                lose++;
            } else {
                draw++;
            }
        }
        System.out.printf("신경망 vs 기존: %d승 %d패 %d무%n", win, lose, draw);
    }

    private static double ms(long nanos) {
        return nanos / 1e6;
    }
}
