package com.dinosprint.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

/** Full-screen original artwork, touch input, and game loop. */
final class RunnerView extends View {
    private static final float HEIGHT = 540f;
    private static final int INK = 0xff19383c;
    private static final int CREAM = 0xfffff4d8;
    private static final int GOLD = 0xffffce65;
    private static final int DARK = 0xff153e44;
    private final GameEngine game = new GameEngine(new Random());
    private final SharedPreferences prefs;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Typeface bold = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
    private float logicalWidth = 960f, scale = 1f, offsetY;
    private LinearGradient sky;
    private boolean active = true;
    private long lastFrame;
    private float idleTime;
    private int best;

    RunnerView(Context context) {
        super(context);
        prefs = context.getSharedPreferences("dino_sprint", Context.MODE_PRIVATE);
        best = prefs.getInt("best", 0);
        setFocusable(true);
        setClickable(true);
        setContentDescription("Dino Sprint — коснитесь экрана для игры и прыжка");
    }

    void setActive(boolean value) {
        active = value;
        lastFrame = 0;
        if (active) invalidate();
    }

    void pauseFromSystem() {
        game.pause();
        saveBest();
        lastFrame = 0;
        invalidate();
    }

    boolean handleBack() {
        if (game.state == GameEngine.State.RUNNING) {
            pauseFromSystem();
            return true;
        }
        if (game.state == GameEngine.State.PAUSED || game.state == GameEngine.State.GAME_OVER) {
            game.state = GameEngine.State.READY;
            game.obstacles.clear();
            game.ambers.clear();
            game.distance = game.jumpHeight = game.velocity = game.elapsed = 0;
            game.collected = 0;
            lastFrame = 0;
            invalidate();
            return true;
        }
        return false;
    }

    private void saveBest() {
        if (game.score() > best) {
            best = game.score();
            prefs.edit().putInt("best", best).apply();
        }
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w == 0 || h == 0) return;
        scale = Math.min(h / HEIGHT, w / 840f);
        logicalWidth = w / scale;
        offsetY = (h - HEIGHT * scale) / 2;
        sky = new LinearGradient(0, 0, 0, GameEngine.GROUND,
                new int[]{0xff60b9c1, 0xffb7ddd0, 0xffffdf9c},
                new float[]{0, 0.57f, 1}, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0 : Math.min(0.05f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        if (active) {
            idleTime += dt;
            GameEngine.State before = game.state;
            game.update(dt, logicalWidth);
            if (before == GameEngine.State.RUNNING && game.state == GameEngine.State.GAME_OVER) {
                saveBest();
            }
        }
        canvas.drawColor(DARK);
        canvas.save();
        canvas.translate(0, offsetY);
        canvas.scale(scale, scale);
        canvas.clipRect(0, 0, logicalWidth, HEIGHT);
        drawLandscape(canvas);

        for (GameEngine.Amber a : game.ambers) drawAmber(canvas, a.x, a.y);
        for (GameEngine.Obstacle o : game.obstacles) drawObstacle(canvas, o);
        drawDino(canvas);

        if (game.state == GameEngine.State.READY) drawStart(canvas);
        else {
            drawHud(canvas);
            if (game.state == GameEngine.State.PAUSED) drawEndCard(canvas, true);
            if (game.state == GameEngine.State.GAME_OVER) drawEndCard(canvas, false);
        }
        canvas.restore();

        if (active && (game.state == GameEngine.State.RUNNING || game.state == GameEngine.State.READY))
            postInvalidateOnAnimation();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            final float x = event.getX() / scale;
            final float y = (event.getY() - offsetY) / scale;
            if (game.state == GameEngine.State.READY || game.state == GameEngine.State.GAME_OVER) {
                game.start(logicalWidth);
            } else if (game.state == GameEngine.State.PAUSED) {
                game.resume();
            } else if (x >= logicalWidth - 94 && y <= 86 && y >= 0) {
                pauseFromSystem();
            } else {
                game.jump();
            }
            lastFrame = 0;
            invalidate();
            return true;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            performClick();
            return true;
        }
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    private void drawLandscape(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(sky);
        c.drawRect(0, 0, logicalWidth, GameEngine.GROUND, p);
        p.setShader(null);

        // Warm morning sun and its halo.
        float sx = logicalWidth * 0.76f;
        circle(c, sx, 135, 87, 0x28fff3ae);
        circle(c, sx, 135, 65, 0x44fff0a5);
        circle(c, sx, 135, 49, 0xffffe4a1);

        // Wispy clouds, distant hills and near dunes scroll at different speeds.
        float drift = game.distance * 0.055f + idleTime * 2;
        for (int i = -1; i <= (int)(logicalWidth / 370) + 1; i++) {
            float x = i * 370f - mod(drift, 370f);
            cloud(c, x + 65, 100 + ((i + 10) % 3) * 35, 0.85f, 0x72fff7dc);
        }
        ridge(c, 0xff7ea9a0, 286, 69, 262, game.distance * 0.10f, true);
        ridge(c, 0xff58958f, 345, 50, 220, game.distance * 0.19f, false);
        ridge(c, 0xff32827b, 389, 38, 205, game.distance * 0.34f, false);

        // Tiny palm silhouettes on the far edge of the foreground.
        for (int i = -1; i <= (int)(logicalWidth / 330) + 2; i++) {
            float x = i * 330f - mod(game.distance * 0.46f, 330f);
            rect(c, x+35, 357, x+39, GameEngine.GROUND, 0xff286b68);
            poly(c, 0xff286b68, x+37,361, x+12,344, x+26,342, x+38,352,
                    x+47,333, x+60,337, x+42,359, x+65,348, x+76,357);
        }

        rect(c, 0, GameEngine.GROUND, logicalWidth, HEIGHT, 0xffbe764a);
        rect(c, 0, GameEngine.GROUND, logicalWidth, GameEngine.GROUND + 17, 0xfff5bd70);
        rect(c, 0, GameEngine.GROUND + 17, logicalWidth, GameEngine.GROUND + 26, 0xffd99558);
        rect(c, 0, 499, logicalWidth, HEIGHT, 0xffa05b42);

        float offset = mod(game.distance, 76);
        for (int i = -1; i < logicalWidth / 76 + 2; i++) {
            float x = i * 76 - offset;
            line(c, x+7, 458 + ((i+100)%3)*12, x+19, 458+((i+100)%3)*12,
                    3, 0xff9f603f);
            circle(c, x+47, 485, 3, 0xffe8a263);
            line(c, x-4, 514, x+29, 514, 3, 0xffb87552);
        }
    }

    private void cloud(Canvas c, float x, float y, float s, int color) {
        c.save(); c.translate(x, y); c.scale(s, s);
        oval(c, 0, 22, 132, 53, color);
        oval(c, 20, 7, 81, 49, color);
        oval(c, 57, 0, 107, 47, color);
        c.restore();
    }

    private void ridge(Canvas c, int color, float y, float amplitude, float step, float scroll, boolean pointed) {
        path.reset();
        path.moveTo(0, GameEngine.GROUND);
        float start = -mod(scroll, step) - step;
        path.lineTo(start, y);
        for (float x = start; x < logicalWidth + step; x += step) {
            if (pointed) {
                path.lineTo(x + step * 0.45f, y-amplitude);
                path.lineTo(x + step * 0.62f, y-amplitude*0.57f);
                path.lineTo(x + step, y);
            } else {
                path.quadTo(x + step * 0.5f, y-amplitude*1.75f, x+step, y);
            }
        }
        path.lineTo(logicalWidth, GameEngine.GROUND);
        path.close();
        fillPath(c, color);
    }

    private void drawDino(Canvas c) {
        final float x = GameEngine.PLAYER_X;
        final float y = GameEngine.GROUND - game.jumpHeight;
        final boolean running = game.state == GameEngine.State.RUNNING && game.jumpHeight < 1;
        final float run = running ? (float)Math.sin(game.distance / 18f) : 0;
        final float bob = running ? Math.abs(run)*2.8f
                : game.state == GameEngine.State.READY ? (float)Math.sin(idleTime*3)*1.7f : 0;
        oval(c, x-22 + game.jumpHeight*0.05f, GameEngine.GROUND+3, x+102-game.jumpHeight*0.05f,
                GameEngine.GROUND+13, 0x38523a32);

        // Dust puffs when the feet meet the ground.
        if (running) {
            for (int i = 0; i < 4; i++) {
                float phase = mod(game.distance + i*17, 68) / 68;
                circle(c, x + 18 - phase*61, GameEngine.GROUND - 3 - phase*19,
                        3 + phase*5, ((int)(90*(1-phase))<<24)|0xffe6b2);
            }
        }
        c.save();
        c.translate(x, y-bob);

        // Hind leg, dynamic tail and a friendly dinosaur body (custom art).
        leg(c, 47, -37, -run*14, game.jumpHeight > 1, 0xffcd7743);
        poly(c, INK, -36,-52, -18,-45, 15,-54, 30,-44, 15,-22, -4,-26, -23,-35);
        poly(c, 0xffe49e51, -31,-48, -17,-41, 20,-52, 24,-44, 13,-27, -4,-31, -22,-38);
        poly(c, 0xffd87643, 3,-57, 12,-72, 23,-60, 25,-76, 39,-62, 44,-78, 56,-65);
        path.reset();
        path.moveTo(10,-49);
        path.cubicTo(23,-70, 40,-69, 54,-65);
        path.cubicTo(51,-89, 65,-98, 83,-98);
        path.cubicTo(104,-98, 116,-88, 116,-72);
        path.lineTo(116,-62);
        path.quadTo(114,-53, 101,-53);
        path.lineTo(81,-53);
        path.cubicTo(87,-38, 80,-23, 65,-22);
        path.cubicTo(43,-13, 17,-20, 10,-35);
        path.close();
        outlinedPath(c, 0xfff5b84f, INK, 3.9f);

        // Stomach highlight, a tiny forearm, cheek and expressive eye.
        path.reset();
        path.moveTo(64,-57); path.cubicTo(79,-44, 79,-29, 62,-22);
        path.cubicTo(42,-17, 32,-24, 29,-36);
        path.cubicTo(38,-44, 49,-45, 64,-57); path.close();
        fillPath(c, 0xffffdf8c);
        leg(c, 60, -37, run*14, game.jumpHeight > 1, 0xffe89b46);
        line(c, 81,-48, 91,-39, 7, INK);
        line(c, 81,-48, 91,-39, 4, 0xffffcf69);
        line(c, 91,-39, 97,-42, 3, INK);
        oval(c, 90,-80, 106,-65, 0xfffff8d9);
        circle(c, 100,-73, 5, INK);
        circle(c, 102,-75, 1.5f, Color.WHITE);
        circle(c, 111,-80, 2, INK);
        line(c, 101,-60, 112,-61, 2, INK);
        oval(c, 82,-62, 91,-57, 0xffea9655);
        c.restore();
    }

    private void leg(Canvas c, float x, float hip, float swing, boolean airborne, int color) {
        float kneeX = x + (airborne ? 8 : swing * 0.48f);
        float footX = x + (airborne ? -1 : swing);
        float footY = airborne ? -11 : -5 - Math.max(0, swing)*0.27f;
        line(c, x, hip, kneeX, -17, 15, INK);
        line(c, kneeX, -17, footX, footY, 15, INK);
        line(c, x, hip, kneeX, -17, 10, color);
        line(c, kneeX, -17, footX, footY, 10, color);
        line(c, footX-2, footY, footX+11, footY, 12, INK);
        line(c, footX-2, footY, footX+11, footY, 7, color);
    }

    private void drawObstacle(Canvas c, GameEngine.Obstacle o) {
        c.save();
        c.translate(o.x, GameEngine.GROUND);
        oval(c, -3, -1, o.width+7, 8, 0x4054392c);
        if (o.kind == GameEngine.Kind.CACTUS) {
            // Soft desert cactus; arms outlined for readability.
            round(c, 21,-81, 37,0, 8, INK);
            round(c, 24,-78, 34,-1, 6, 0xff409274);
            round(c, 4,-53, 18,-22, 7, INK);
            round(c, 7,-50, 15,-25, 4, 0xff5ca57c);
            round(c, 10,-32, 26,-20, 6, INK);
            round(c, 12,-30, 27,-23, 4, 0xff409274);
            round(c, 38,-42, 53,-14, 7, INK);
            round(c, 41,-39, 50,-17, 5, 0xff5ca57c);
            round(c, 32,-25, 48,-15, 5, 0xff409274);
            line(c, 28,-70, 28,-10, 2, 0xff8cc797);
            circle(c, 28,-79, 3, 0xffffbd63);
        } else if (o.kind == GameEngine.Kind.BOULDER) {
            path.reset();
            path.moveTo(2,0); path.lineTo(0,-21); path.lineTo(17,-47); path.lineTo(38,-55);
            path.lineTo(60,-39); path.lineTo(66,-13); path.lineTo(57,0); path.close();
            outlinedPath(c, 0xff6c7880, INK, 3);
            poly(c, 0xff9da7a2, 4,-20, 18,-44, 38,-51, 31,-23, 16,-13);
            poly(c, 0xff495b60, 31,-23, 38,-51, 58,-35, 64,-14, 54,-2);
            line(c, 16,-13, 31,-23, 2, INK);
        } else {
            round(c, 0,-46, 80,0, 17, INK);
            round(c, 3,-43, 76,-3, 15, 0xffad7044);
            line(c, 16,-35, 59,-35, 3, 0xffe4a56a);
            line(c, 14,-14, 58,-14, 3, 0xff80523c);
            oval(c, 52,-45, 80,0, INK);
            oval(c, 55,-42, 77,-3, 0xffdfac72);
            oval(c, 59,-36, 73,-9, 0xffa56c45);
            oval(c, 62,-29, 70,-16, 0xffdfac72);
        }
        c.restore();
    }

    private void drawAmber(Canvas c, float x, float y) {
        float bob = (float)Math.sin(idleTime*5 + x/100) * 4;
        y += bob;
        circle(c, x, y, 20, 0x45ffd46a);
        poly(c, INK, x,y-17, x+14,y-3, x+8,y+14, x-8,y+14, x-14,y-3);
        poly(c, GOLD, x,y-13, x+10,y-2, x+6,y+11, x-6,y+11, x-10,y-2);
        poly(c, 0xfffff4ba, x,y-13, x-10,y-2, x,y+2, x+10,y-2);
        poly(c, 0xffe49843, x,y+2, x+10,y-2, x+6,y+11, x-6,y+11);
    }

    private void drawHud(Canvas c) {
        round(c, 24, 22, 174, 82, 17, 0xd9235051);
        text(c, "СЧЁТ", 41, 43, 13, CREAM, regular, Paint.Align.LEFT);
        text(c, Integer.toString(game.score()), 40, 70, 30, Color.WHITE, bold, Paint.Align.LEFT);
        round(c, 186,22, 336,82,17, 0xd9235051);
        text(c, "РЕКОРД", 203, 43, 13, CREAM, regular, Paint.Align.LEFT);
        text(c, Integer.toString(Math.max(best, game.score())), 202, 70, 30, Color.WHITE, bold, Paint.Align.LEFT);
        round(c, 348,22, 463,82,17, 0xd9235051);
        drawAmber(c, 370, 53);
        text(c, Integer.toString(game.collected), 394, 64, 28, GOLD, bold, Paint.Align.LEFT);

        round(c, logicalWidth-78, 22, logicalWidth-24, 76, 16, 0xd9235051);
        round(c, logicalWidth-60, 37, logicalWidth-54,61,2, CREAM);
        round(c, logicalWidth-48, 37, logicalWidth-42,61,2, CREAM);

        if (game.state == GameEngine.State.RUNNING && game.elapsed < 3) {
            text(c, "Коснись экрана, чтобы прыгнуть", logicalWidth/2, 495, 20,
                    CREAM, bold, Paint.Align.CENTER);
        }
    }

    private void drawStart(Canvas c) {
        float cx = logicalWidth*0.58f;
        round(c, cx-249, 74, cx+249, 356, 25, 0x29203437);
        round(c, cx-249, 68, cx+249, 350, 25, 0xee17464b);
        text(c, "DINO SPRINT", cx, 145, 64, CREAM, bold, Paint.Align.CENTER);
        text(c, "Прыгай через препятствия", cx, 188, 24, 0xffd6e8d1, regular, Paint.Align.CENTER);
        text(c, "и собирай янтарь!", cx, 217, 24, 0xffd6e8d1, regular, Paint.Align.CENTER);
        button(c, cx, 243, "ИГРАТЬ");
        text(c, "РЕКОРД  •  " + best, cx, 326, 16, GOLD, bold, Paint.Align.CENTER);
        text(c, "Управление: одно касание для прыжка", logicalWidth/2,
                491, 20, CREAM, bold, Paint.Align.CENTER);
    }

    private void drawEndCard(Canvas c, boolean paused) {
        rect(c, 0, 0, logicalWidth, HEIGHT, 0x88103238);
        float cx = logicalWidth/2;
        round(c, cx-227, 111, cx+227, 439, 26, 0x3c0e2427);
        round(c, cx-227, 104, cx+227, 430, 26, 0xff17464b);
        text(c, paused ? "ПАУЗА" : "ЗАБЕГ ОКОНЧЕН", cx, 166, 42, CREAM, bold, Paint.Align.CENTER);
        text(c, "СЧЁТ", cx-100, 209, 15, 0xffb9ded2, regular, Paint.Align.CENTER);
        text(c, "РЕКОРД", cx+100, 209, 15, 0xffb9ded2, regular, Paint.Align.CENTER);
        text(c, Integer.toString(game.score()), cx-100, 256, 42, Color.WHITE, bold, Paint.Align.CENTER);
        text(c, Integer.toString(Math.max(best, game.score())), cx+100, 256, 42, GOLD, bold, Paint.Align.CENTER);
        text(c, "Янтарь: " + game.collected, cx, 292, 20, 0xffd6e8d1, regular, Paint.Align.CENTER);
        button(c, cx, 321, paused ? "ПРОДОЛЖИТЬ" : "ЕЩЁ РАЗ");
        text(c, "Коснись экрана", cx, 404, 15, 0xffb9ded2, regular, Paint.Align.CENTER);
    }

    private void button(Canvas c, float cx, float top, String title) {
        round(c, cx-157,top+5,cx+157,top+58,15,0xffbd8841);
        round(c, cx-157,top,cx+157,top+53,15,GOLD);
        text(c, title, cx, top+35, 25, INK, bold, Paint.Align.CENTER);
    }

    private void text(Canvas c, String value, float x, float baseline, float size, int color,
                      Typeface face, Paint.Align align) {
        p.setStyle(Paint.Style.FILL); p.setColor(color); p.setTypeface(face);
        p.setTextSize(size); p.setTextAlign(align);
        c.drawText(value, x, baseline, p);
    }

    private void rect(Canvas c, float l,float t,float r,float b,int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawRect(l,t,r,b,p);
    }

    private void oval(Canvas c,float l,float t,float r,float b,int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawOval(l,t,r,b,p);
    }

    private void circle(Canvas c,float x,float y,float radius,int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawCircle(x,y,radius,p);
    }

    private void round(Canvas c,float l,float t,float r,float b,float rad,int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawRoundRect(l,t,r,b,rad,rad,p);
    }

    private void line(Canvas c,float x1,float y1,float x2,float y2,float width,int color) {
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width); p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color); c.drawLine(x1,y1,x2,y2,p); p.setStyle(Paint.Style.FILL);
    }

    private void poly(Canvas c,int color,float... points) {
        path.reset();
        path.moveTo(points[0],points[1]);
        for (int i=2;i<points.length;i+=2) path.lineTo(points[i],points[i+1]);
        path.close(); fillPath(c,color);
    }

    private void fillPath(Canvas c,int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawPath(path,p);
    }

    private void outlinedPath(Canvas c,int fill,int stroke,float width) {
        fillPath(c,fill);
        p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(width); p.setColor(stroke); c.drawPath(path,p);
        p.setStyle(Paint.Style.FILL);
    }

    private static float mod(float n,float d) {
        return n - (float)Math.floor(n/d)*d;
    }
}
