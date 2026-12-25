package com.dinosprint.game;

import java.util.ArrayList;
import java.util.Random;

/** Pure Java game simulation: no Android dependencies. Coordinates are logical pixels. */
final class GameEngine {
    enum State { READY, RUNNING, PAUSED, GAME_OVER }
    enum Kind { CACTUS, BOULDER, LOG }

    static final float GROUND = 417f;
    static final float PLAYER_X = 147f;
    static final float JUMP_SPEED = 780f;
    static final float GRAVITY = 1840f;

    static final class Obstacle {
        final Kind kind;
        final float width, height;
        float x;

        Obstacle(Kind kind, float x) {
            this.kind = kind;
            this.x = x;
            switch (kind) {
                case CACTUS: width = 56; height = 81; break;
                case BOULDER: width = 66; height = 55; break;
                default: width = 80; height = 49;
            }
        }
    }

    static final class Amber {
        float x;
        final float y;
        Amber(float x, float y) { this.x = x; this.y = y; }
    }

    final Random random;
    final ArrayList<Obstacle> obstacles = new ArrayList<>();
    final ArrayList<Amber> ambers = new ArrayList<>();
    State state = State.READY;
    float jumpHeight, velocity, distance, elapsed, speed = 360f, spawnTimer;
    int collected;
    private int spawnCount;

    GameEngine(Random random) { this.random = random; }

    void start(float viewWidth) {
        state = State.RUNNING;
        jumpHeight = velocity = distance = elapsed = 0;
        speed = 360;
        collected = spawnCount = 0;
        spawnTimer = 1.24f;
        obstacles.clear();
        ambers.clear();
        spawn(viewWidth);
    }

    void jump() {
        if (state == State.RUNNING && jumpHeight <= 0.01f) {
            velocity = JUMP_SPEED;
            jumpHeight = 0.1f;
        }
    }

    void pause() { if (state == State.RUNNING) state = State.PAUSED; }
    void resume() { if (state == State.PAUSED) state = State.RUNNING; }

    int score() { return (int)(distance / 18f) + collected * 30; }

    void update(float delta, float viewWidth) {
        if (state != State.RUNNING || delta <= 0) return;
        // Substeps bound collision movement even on a slow frame.
        float remaining = Math.min(delta, 0.1f);
        while (remaining > 0.00001f && state == State.RUNNING) {
            float dt = Math.min(remaining, 1f / 120f);
            step(dt, viewWidth);
            remaining -= dt;
        }
    }

    private void step(float dt, float viewWidth) {
        elapsed += dt;
        speed = Math.min(720f, 360f + elapsed * 7f);
        distance += speed * dt;
        if (jumpHeight > 0 || velocity > 0) {
            jumpHeight += velocity * dt;
            velocity -= GRAVITY * dt;
            if (jumpHeight <= 0) {
                jumpHeight = 0;
                velocity = 0;
            }
        }

        spawnTimer -= dt;
        if (spawnTimer <= 0) {
            spawn(viewWidth);
            // Gaps grow in world units as the game accelerates.
            spawnTimer += 1.12f + random.nextFloat() * 0.55f;
        }

        float playerBottom = GROUND - jumpHeight - 6;
        float playerTop = playerBottom - 73;
        float playerLeft = PLAYER_X + 18;
        float playerRight = PLAYER_X + 91;

        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obstacle o = obstacles.get(i);
            o.x -= speed * dt;
            if (o.x + o.width < -50) {
                obstacles.remove(i);
                continue;
            }
            if (overlaps(playerLeft, playerTop, playerRight, playerBottom,
                    o.x + 7, GROUND - o.height + 5,
                    o.x + o.width - 6, GROUND - 2)) {
                state = State.GAME_OVER;
                return;
            }
        }

        for (int i = ambers.size() - 1; i >= 0; i--) {
            Amber a = ambers.get(i);
            a.x -= speed * dt;
            if (a.x < -30) {
                ambers.remove(i);
            } else if (overlaps(playerLeft, playerTop, playerRight, playerBottom,
                    a.x - 12, a.y - 12, a.x + 12, a.y + 12)) {
                collected++;
                ambers.remove(i);
            }
        }
    }

    private void spawn(float width) {
        Kind kind = spawnCount == 0 ? Kind.CACTUS : Kind.values()[random.nextInt(Kind.values().length)];
        float startX = width + 44;
        Obstacle o = new Obstacle(kind, startX);
        obstacles.add(o);
        // These optional collectibles reward timing, not chance-based purchases.
        if (++spawnCount % 2 == 0) ambers.add(new Amber(startX + o.width * 0.5f, GROUND - 146));
    }

    private static boolean overlaps(float l1, float t1, float r1, float b1,
                                    float l2, float t2, float r2, float b2) {
        return l1 < r2 && r1 > l2 && t1 < b2 && b1 > t2;
    }
}
