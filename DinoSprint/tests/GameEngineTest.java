package com.dinosprint.game;

import java.util.Random;

/** Runs with the JDK alone; throws an AssertionError on failure. */
public final class GameEngineTest {
    private static final float WIDTH = 960f;
    private static final float DT = 1f / 120f;

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        GameEngine g = new GameEngine(new Random(7));
        check(g.state == GameEngine.State.READY, "initial state");
        g.start(WIDTH);
        check(g.state == GameEngine.State.RUNNING && g.obstacles.size() == 1, "start");
        g.jump();
        for (int i = 0; i < 48; i++) g.update(DT, WIDTH);
        check(g.jumpHeight > 140 && g.jumpHeight < 180, "jump apex");
        float vy = g.velocity;
        g.jump();
        check(g.velocity == vy, "no unlimited air jumps");
        for (int i = 0; i < 70; i++) g.update(DT, WIDTH);
        check(g.jumpHeight == 0 && g.velocity == 0, "ground landing");
        int score = g.score();
        check(score > 0, "score increases");
        g.pause();
        g.update(0.1f, WIDTH);
        check(g.state == GameEngine.State.PAUSED && g.score() == score, "pause freezes score");
        g.resume();
        check(g.state == GameEngine.State.RUNNING, "resume");

        // A stationary dinosaur must eventually collide.
        for (int i = 0; i < 600 && g.state == GameEngine.State.RUNNING; i++) g.update(DT, WIDTH);
        check(g.state == GameEngine.State.GAME_OVER, "collision ends game");
        score = g.score();
        g.update(0.1f, WIDTH);
        check(g.score() == score, "game over freezes simulation");
        g.start(WIDTH);
        check(g.score() == 0 && g.collected == 0 && g.obstacles.size() == 1, "restart resets");
        
        // Verify a deliberately positioned amber collectible.
        g.ambers.add(new GameEngine.Amber(GameEngine.PLAYER_X + 55, GameEngine.GROUND - 40));
        g.update(DT, WIDTH);
        check(g.collected == 1 && g.score() >= 30, "amber adds score");

        // A timed jump avoids the obstacle; repeated timed jumps survive acceleration.
        g.start(WIDTH);
        for (int i = 0; i < 120 * 70; i++) {
            float playerRight = GameEngine.PLAYER_X + 91;
            for (GameEngine.Obstacle obstacle : g.obstacles) {
                float gap = obstacle.x - playerRight;
                if (g.jumpHeight == 0 && gap >= 0 && gap < g.speed * 0.22f) {
                    g.jump();
                    break;
                }
            }
            g.update(DT, WIDTH);
            check(g.state == GameEngine.State.RUNNING, "timed jump at frame " + i);
        }
        check(g.elapsed > 69 && g.speed > 700, "game accelerates");
        System.out.println("PASS: start, jump, no air jump, landing, scoring, pause, resume, collision, restart, amber, 70-second run.");
    }
}
