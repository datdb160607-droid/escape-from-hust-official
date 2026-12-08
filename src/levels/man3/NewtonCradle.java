import java.awt.Graphics2D;

// Mini-boss "Con lắc Newton": five steel balls on a carriage that runs along a ceiling rail
final class NewtonCradle extends Entity {
    static final double MAX_HEALTH = 560;
    private static final double R = 42, SPACING = 2 * R, PIVOT_Y = 168, LENGTH = 150, LONG = 245;
    private static final double AMPLITUDE = Math.toRadians(72), HALF_SWING = 0.8;
    private static final double RAISE = 0.9, STOP = 3.0, DROP_WARN = 0.6;
    private static final double[] BOUNCE = {860, 700, 540};

    private enum State { WAIT, RAISE, SWING, SETTLE, MOVE, DROP, STOPPED }
    // What the current round does.
    private enum Move { SLIDE, LONG, DROP, SWEEP }

    private final double arenaLeft, railMin, railMax;
    private final Ball[] balls = new Ball[5];
    private final double[] angle = new double[5], length = new double[5];
    private State state = State.WAIT;
    private Move move = Move.SLIDE;
    private double t, hp = MAX_HEALTH, railX, railTarget, railSpeed;
    private int side = -1, rounds, clacks, pellets, step, drops;
    private boolean phase2, finished;

    NewtonCradle(double arenaLeft) {
        super(arenaLeft + Screen.WIDTH / 2.0, -500, 0, 0);
        boss = true;
        this.arenaLeft = arenaLeft;
        this.railMin = arenaLeft + 270;
        this.railMax = arenaLeft + Screen.WIDTH - 270;
        this.railX = arenaLeft + Screen.WIDTH / 2.0;
        this.railTarget = railX;
        java.util.Arrays.fill(length, LENGTH);
    }

    private double pivot(int i) {
        return railX + (i - 2) * SPACING;
    }

    private int group() {
        return phase2 ? 2 : 1;
    }

    private boolean inGroup(int i, int s) {
        return s < 0 ? i < group() : i >= 5 - group();
    }

    private double clampRail(double x) {
        return Math.max(railMin, Math.min(railMax, x));
    }

    @Override
    void update(double dt, World world) {
        if (finished) return;
        if (state == State.WAIT) {
            double hx = world.hero().x;
            if (hx < arenaLeft + 60 || hx > arenaLeft + Screen.WIDTH) return;
            world.lockCamera(arenaLeft);
            world.announce("Mini-boss: CON LẮC NEWTON!");
            world.playMusic(Audio.Song.BOSS);
            for (int i = 0; i < 5; i++) {
                balls[i] = new Ball(this, i);
                world.addEntity(balls[i]);
            }
            t = -0.8;
            startRound(world);
        }
        if (hp <= 0) {
            finish(world);
            return;
        }
        if (!phase2 && hp < MAX_HEALTH / 2) {
            phase2 = true;
            world.announce("Hai quả cùng lúc!");
        }
        t += dt;
        // The carriage runs along the rail towards its target.
        double d = railTarget - railX;
        railX += Math.signum(d) * Math.min(Math.abs(d), railSpeed * dt);

        switch (state) {
            case RAISE -> {
                double k = Math.max(0, Math.min(1, t / RAISE));
                for (int i = 0; i < 5; i++) {
                    angle[i] = inGroup(i, side) ? side * (move == Move.LONG ? AMPLITUDE * 0.8 : AMPLITUDE) * smooth(k) : ease(angle[i], dt);
                    if (move == Move.LONG && inGroup(i, side)) length[i] = LENGTH + (LONG - LENGTH) * smooth(k);
                }
                if (move == Move.LONG) for (int i = 0; i < 5; i++) if (inGroup(i, -side)) length[i] = LENGTH + (LONG - LENGTH) * smooth(k);
                balls[side < 0 ? 0 : 4].parryable = rounds % 2 == 1;
                if (t >= RAISE) {
                    state = State.SWING;
                    t = 0;
                    clacks = 0;
                }
            }
            case SWING -> swing(dt, world);
            case SETTLE -> {
                // Strings shorten back, the row comes to rest, then the next round.
                boolean still = true;
                for (int i = 0; i < 5; i++) {
                    if (balls[i].free) { still = false; continue; }
                    angle[i] = ease(angle[i], dt);
                    length[i] += (LENGTH - length[i]) * Math.min(1, dt * 4);
                    if (Math.abs(angle[i]) > 0.02 || Math.abs(length[i] - LENGTH) > 1) still = false;
                }
                if (still && t > 0.5) nextRound(world);
            }
            case MOVE -> {
                // Line up over the hero before letting go.
                railTarget = clampRail(world.hero().x);
                for (int i = 0; i < 5; i++) angle[i] = ease(angle[i], dt);
                if (Math.abs(railTarget - railX) < 6 || t > 1.4) {
                    state = State.DROP;
                    t = 0;
                    releaseDrops(world);
                }
            }
            case DROP -> {
                railTarget = railX;
                boolean any = false;
                for (Ball b : balls) if (b.free) any = true;
                if (!any && t > 0.3) nextRound(world);
            }
            case STOPPED -> {
                for (int i = 0; i < 5; i++) angle[i] = ease(angle[i], dt * 3);
                railTarget = railX;
                if (t >= STOP) {
                    for (Ball b : balls) b.stopped = false;
                    nextRound(world);
                }
            }
            default -> {}
        }
        for (Ball b : balls) if (b.free) updateFree(b, dt, world);
        place();
    }

    private void swing(double dt, World world) {
        double w = Math.PI / HALF_SWING;
        double amp = move == Move.LONG ? AMPLITUDE * 0.8 : AMPLITUDE;
        double theta = side * amp * Math.cos(w * t);
        for (int i = 0; i < 5; i++) {
            if (balls[i].free) continue;
            angle[i] = theta < 0 && inGroup(i, -1) ? theta : theta > 0 && inGroup(i, 1) ? theta : 0;
        }
        int passed = (int) Math.floor((w * t + Math.PI / 2) / Math.PI);
        if (passed > clacks) {
            clacks = passed;
            clack(world);
        }
        for (Ball b : balls) if (!b.free) b.parryable = false;
        int out = theta < 0 ? 0 : 4;
        balls[out].parryable = rounds % 2 == 1 && Math.abs(theta) > 0.15 && move != Move.SWEEP;
        switch (move) {
            case SLIDE -> {
                railTarget = clampRail(world.hero().x);
                railSpeed = phase2 ? 120 : 80;
            }
            case LONG -> {
                railTarget = clampRail(world.hero().x);
                railSpeed = 50;
            }
            case SWEEP -> {
                // Run the whole rail end to end while swinging: the shelves are not safe.
                if (Math.abs(railTarget - railX) < 4) railTarget = railTarget <= railMin + 1 ? railMax : railMin;
                railSpeed = 170;
            }
            default -> {}
        }
        int needed = move == Move.SLIDE ? (phase2 ? 6 : 5) : move == Move.LONG ? 4 : 6;
        if (clacks >= needed && t >= needed * HALF_SWING) {
            for (Ball b : balls) b.parryable = false;
            if (move == Move.SLIDE) {
                // At the top of its swing the end ball's string snaps and it rolls along the floor.
                int end = needed % 2 == 0 ? (side < 0 ? 0 : 4) : (side < 0 ? 4 : 0);
                Ball b = balls[end];
                b.free = true;
                b.mode = Ball.ROLL;
                b.stage = 0;
                b.vx = 0;
                b.vy = 0;
                world.effect(Effect.Kind.SPARK_OFF, pivot(end), PIVOT_Y);
                world.announce("Đứt dây!");
            }
            state = State.SETTLE;
            t = 0;
        }
    }

    private void startRound(World world) {
        Move[] cycle = phase2 ? new Move[]{Move.SLIDE, Move.DROP, Move.SWEEP, Move.LONG, Move.DROP}
            : new Move[]{Move.SLIDE, Move.DROP, Move.LONG, Move.DROP};
        move = cycle[step++ % cycle.length];
        if (move == Move.DROP) {
            state = State.MOVE;
            railSpeed = 280;
            if (t >= 0) t = 0;
            return;
        }
        state = State.RAISE;
        if (t >= 0) t = 0;
        if (move == Move.LONG) world.announce("Dây giãn!");
        if (move == Move.SWEEP) world.announce("Cả thanh ray chạy!");
    }

    private void nextRound(World world) {
        rounds++;
        side = -side;
        t = 0;
        startRound(world);
    }

    private void releaseDrops(World world) {
        int[] which = phase2 ? new int[]{2, 1, 3} : new int[]{2};
        drops++;
        for (int k = 0; k < which.length; k++) {
            Ball b = balls[which[k]];
            b.free = true;
            b.mode = Ball.WARN;
            b.timer = -k * 0.35;
            b.bounces = 0;
            b.vx = 0;
            b.vy = 0;
            b.parryable = k == 0 && drops % 2 == 0;
        }
        world.announce(phase2 ? "Thả ba bi!" : "Thả bi!");
    }

    private void updateFree(Ball b, double dt, World world) {
        double floor = Level.GROUND_Y - R;
        double wallL = arenaLeft + R + 4, wallR = arenaLeft + Screen.WIDTH - R - 4;
        b.timer += dt;
        switch (b.mode) {
            case Ball.WARN -> {
                // Hangs and shakes over its red shadow, then the string lets go.
                b.x = pivot(b.index) + (b.timer > 0 ? Math.sin(b.timer * 60) * 3 : 0);
                b.y = PIVOT_Y + length[b.index];
                if (b.timer >= DROP_WARN) {
                    b.mode = Ball.BOUNCE;
                    world.effect(Effect.Kind.SPARK_OFF, pivot(b.index), PIVOT_Y);
                }
            }
            case Ball.BOUNCE -> {
                // Elastic bounces that lose height, drifting towards the hero.
                b.vy += 2400 * dt;
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                if (b.x < wallL || b.x > wallR) {
                    b.x = Math.max(wallL, Math.min(wallR, b.x));
                    b.vx = -b.vx;
                }
                if (b.y >= floor && b.vy > 0) {
                    b.y = floor;
                    world.effect(Effect.Kind.BOOM, b.x, Level.GROUND_Y - 10);
                    if (b.bounces < BOUNCE.length) {
                        // Aims at the hero on the first bounce, then keeps going that way.
                        if (b.bounces == 0) b.vx = (world.hero().x < b.x ? -1 : 1) * (phase2 ? 200 : 160);
                        b.vy = -BOUNCE[b.bounces++];
                    } else {
                        b.mode = Ball.RETURN;
                        b.timer = 0;
                        b.fromX = b.x;
                        b.fromY = b.y;
                    }
                }
                b.spin += b.vx * dt / R;
            }
            case Ball.ROLL -> {
                int outward = b.x < railX ? -1 : 1;
                if (b.stage == 0) {
                    b.vy += 2400 * dt;
                    b.y += b.vy * dt;
                    if (b.y >= floor) {
                        b.y = floor;
                        b.stage = 1;
                        b.vx = outward * 320;
                        world.effect(Effect.Kind.BOOM, b.x, Level.GROUND_Y - 10);
                    }
                } else {
                    b.x += b.vx * dt;
                    if (b.x <= wallL || b.x >= wallR) {
                        b.x = Math.max(wallL, Math.min(wallR, b.x));
                        world.effect(Effect.Kind.SPARK_OFF, b.x, b.y);
                        if (b.stage == 1) {
                            b.vx = -Math.signum(b.vx) * 430;
                            b.stage = 2;
                        } else {
                            b.mode = Ball.RETURN;
                            b.timer = 0;
                            b.fromX = b.x;
                            b.fromY = b.y;
                        }
                    }
                    b.spin += b.vx * dt / R;
                }
            }
            default -> {
                // Pulled back up to its place on a new string.
                double k = Math.min(1, b.timer / 0.9);
                b.ghost = true;
                b.harmful = false;
                b.parryable = false;
                b.x = b.fromX + (pivot(b.index) - b.fromX) * smooth(k);
                b.y = b.fromY + (PIVOT_Y + length[b.index] - b.fromY) * smooth(k);
                if (k >= 1) {
                    b.free = false;
                    b.ghost = false;
                    b.harmful = true;
                    angle[b.index] = 0;
                }
            }
        }
    }

    private static double smooth(double k) {
        return k * k * (3 - 2 * k);
    }

    private static double ease(double a, double dt) {
        return a * Math.max(0, 1 - dt * 6);
    }

    private void place() {
        for (int i = 0; i < 5; i++) {
            Ball b = balls[i];
            if (b == null || b.free) continue;
            b.x = pivot(i) + Math.sin(angle[i]) * length[i];
            b.y = PIVOT_Y + Math.cos(angle[i]) * length[i];
        }
    }

    private void clack(World world) {
        world.effect(Effect.Kind.SPARK_OFF, railX + (balls[0].x < pivot(0) - 4 ? -1.5 : 1.5) * SPACING, PIVOT_Y + length[2]);
        if (!phase2 || move != Move.SLIDE) return;
        // Each clack spits a pellet at the hero; every third is pink.
        Hero h = world.hero();
        double sx = railX, sy = PIVOT_Y + LENGTH + R;
        double dx = h.x - sx, dy = h.bodyCenterY() - sy, len = Math.max(1, Math.hypot(dx, dy));
        world.addEntity(new Enemies.EnemyShot(sx, sy, dx / len * 280, dy / len * 280, ++pellets % 3 == 0));
    }

    void stopRow(World world) {
        if (state == State.STOPPED) return;
        state = State.STOPPED;
        t = 0;
        for (Ball b : balls) {
            b.parryable = false;
            b.stopped = true;
            if (b.free && b.mode != Ball.RETURN) {
                b.mode = Ball.RETURN;
                b.timer = 0;
                b.fromX = b.x;
                b.fromY = b.y;
            }
        }
        world.announce("Đứng yên! Bắn đi!");
    }

    void hurt(double amount, World world) {
        if (state == State.WAIT || finished) return;
        hp -= amount * (state == State.STOPPED ? 1.5 : 1);
    }

    private void finish(World world) {
        finished = true;
        dead = true;
        for (Ball b : balls) {
            if (b == null) continue;
            b.dead = true;
            world.effect(Effect.Kind.BOOM, b.x, b.y);
        }
        double bx = Math.max(arenaLeft + 80, Math.min(arenaLeft + Screen.WIDTH - 80, railX));
        world.effect(Effect.Kind.BIG_BOOM, railX, PIVOT_Y + LENGTH);
        world.unlockCamera();
        world.gainCards(2);
        world.playMusic(world.level().music);
        world.positivePoint(bx);
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        drawRail(g, cameraX, clock);
        if (balls[0] == null) {
            for (int i = 0; i < 5; i++) {
                int bx = (int) (pivot(i) - cameraX), by = (int) (PIVOT_Y + LENGTH);
                strings(g, (int) (pivot(i) - cameraX), bx, by);
                Ball.drawBall(g, bx, by, 0, i == 2, false, false, false, clock);
            }
            return;
        }
        boolean blink = (int) (t * 10) % 2 == 0;
        // The red path of the ball about to be let go.
        if (state == State.RAISE) {
            int c = blink ? 0xBEFF503C : 0x6EFF503C;
            int end = side < 0 ? 0 : 4;
            double len = move == Move.LONG ? LONG : LENGTH;
            for (double a = 0; a <= AMPLITUDE; a += 0.08) {
                double px = pivot(end) + side * Math.sin(a) * len, py = PIVOT_Y + Math.cos(a) * len;
                Art.fill(g, c, (int) (px - cameraX) - 3, (int) py - 3, 6, 6);
            }
        }
        for (int i = 0; i < 5; i++) {
            Ball b = balls[i];
            int px = (int) (pivot(i) - cameraX);
            if (!b.free || b.mode == Ball.WARN) {
                strings(g, px, (int) (b.x - cameraX), (int) b.y);
            } else {
                // A snapped string dangling from the bar.
                Art.draw(g, "boss/cradle-snapped-string", px, (int) PIVOT_Y);
            }
            if (b.free && b.mode == Ball.WARN && b.timer > -0.1) {
                // Red shadow where it will land.
                int sw = (int) (20 + 30 * Math.min(1, Math.max(0, b.timer) / DROP_WARN));
                Art.draw(g, "boss/cradle-shadow-" + sw + (blink ? "-bright" : ""), (int) (b.x - cameraX) - sw, (int) Level.GROUND_Y - 6);
            }
        }
        int w = 300, x0 = (int) (railX - cameraX) - w / 2;
        Art.fill(g, 0xFF000000 | Enemies.OUTLINE, x0 - 2, (int) PIVOT_Y - 42, w + 4, 10);
        Art.fill(g, 0xFFE2402F, x0, (int) PIVOT_Y - 40, (int) (w * Math.max(0, hp) / MAX_HEALTH), 6);
    }

    private void drawRail(Graphics2D g, double cameraX, double clock) {
        int railY = (int) Level3Art.CEILING_Y + 6;
        int l = (int) (arenaLeft + 40 - cameraX), r = (int) (arenaLeft + Screen.WIDTH - 40 - cameraX);
        int rw = r - l;
        Art.draw(g, "boss/cradle-rail-" + rw, l, railY);
        int cl = (int) (pivot(0) - cameraX) - 60, cr = (int) (pivot(4) - cameraX) + 60, y = (int) PIVOT_Y;
        int cw = cr - cl;
        // The carriage, its wheels turning on the rail.
        int spin = (int) (railX / 6) % 2;
        Art.draw(g, "boss/cradle-carriage-" + cw + "-" + spin, cl, y);
        // Arrows on the carriage while it is on the move.
        double d = railTarget - railX;
        if (Math.abs(d) > 8) {
            int dir = (int) Math.signum(d), ax = (cl + cr) / 2 + dir * ((int) (clock * 80) % 40);
            Art.draw(g, "boss/cradle-arrow" + (dir < 0 ? "-left" : ""), ax, y - 16);
        }
        Fonts.outlined(g, "p = mv", Fonts.f12, (cl + cr) / 2.0, y + 4, 0xFFFFFF, Enemies.OUTLINE);
    }

    private void strings(Graphics2D g, int px, int bx, int by) {
        Art.line(g, 0xFF5C636C, px - 12, (int) PIVOT_Y, bx, by - (int) R + 4, 1);
        Art.line(g, 0xFF5C636C, px + 12, (int) PIVOT_Y, bx, by - (int) R + 4, 1);
    }

    // One steel ball: shootable and harmful; hits go to the cradle's shared health
    static final class Ball extends Entity {
        static final int WARN = 1, BOUNCE = 2, ROLL = 3, RETURN = 4;
        private final NewtonCradle cradle;
        final int index;
        boolean stopped, ghost, free;
        int mode, stage, bounces;
        double spin, vx, vy, timer, fromX, fromY;

        Ball(NewtonCradle cradle, int index) {
            super(cradle.pivot(index), PIVOT_Y + LENGTH, 36, 36);
            bossPart = true;
            this.cradle = cradle;
            this.index = index;
            harmful = true;
            shootable = true;
            health = 1e9;
        }

        @Override
        void damage(double amount, World world) {
            if (ghost) return;
            super.damage(0, world);
            cradle.hurt(amount, world);
        }

        @Override
        void parried(World world) {
            cradle.stopRow(world);
        }

        @Override
        void destroyed(World world) {}

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            drawBall(g, (int) Math.round(x - cameraX), (int) Math.round(y), spin, index == 2, parryable, stopped || flashing(), ghost, clock);
        }

        static void drawBall(Graphics2D g, int cx, int cy, double spin, boolean face, boolean pink, boolean lit, boolean ghost, double clock) {
            int r = (int) R;
            int alpha = ghost ? 120 : 255;
            int body = pink ? 0xFF5FA8 : lit ? 0xCFE6FF : 0x9AA6B2;
            String look = (ghost ? "ghost-" : "") + (pink ? "pink" : lit ? "lit" : "steel");
            Art.draw(g, "boss/cradle-ball-" + look, cx, cy);
            Art.draw(g, "boss/cradle-ball-dot" + (ghost ? "-ghost" : ""), cx + (int) (Math.cos(spin) * r * 0.6) - 4, cy + (int) (Math.sin(spin) * r * 0.6) - 4);
            if (face) {
                Art.draw(g, "boss/cradle-ball-face", cx, cy);
            }
            if (lit && !pink) {
                boolean bright = (int) (clock * 8) % 2 == 0;
                Art.draw(g, "boss/cradle-ball-glow" + (bright ? "-bright" : ""), cx, cy);
            }
        }
    }
}
