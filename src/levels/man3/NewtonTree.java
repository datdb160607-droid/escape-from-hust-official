import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Màn 3's boss: Newton's apple tree on the roof at sunrise
final class NewtonTree extends Entity {
    static final double MAX_HEALTH = 2600;
    private static final double[] PHASE_FLOOR = {MAX_HEALTH * 0.75, MAX_HEALTH * 0.5};
    static final double SKY_Y = 104;                  // the purple field the hero walks on, upside down
    private static final int INK = 0x14161C, BARK = 0x6B4A32, BARK_DARK = 0x4A3222, LEAF = 0x3F9A4A, LEAF_DARK = 0x2C7238, LEAF_LIGHT = 0x6CC46A;

    private final double arenaLeft, arenaRight;
    private final Random random = new Random(31);
    private final List<Entity> owned = new ArrayList<>();
    private boolean started;
    private int phase = 1, step, apples;
    private double time, attackTimer, phaseShift, dying = -1;
    // Phase 2: gravity flips.
    private final Level.Span flipSpan;
    private final Level.Platform sky;
    private boolean flipped;
    private double flipClock, flipWarn;

    NewtonTree(double arenaLeft, double arenaRight) {
        super(arenaRight - 190, (110 + Level.GROUND_Y) / 2.0, 110, (Level.GROUND_Y - 110) / 2.0);
        boss = true; bossPart = true;
        this.arenaLeft = arenaLeft;
        this.arenaRight = arenaRight;
        health = MAX_HEALTH;
        solid = true;
        flipSpan = new Level.Span(arenaLeft - 60, arenaRight + 60);
        sky = new Level.Platform(arenaLeft - 60, arenaRight + 60, SKY_Y, Level.PlatformKind.BALCONY);
    }

    private double canopyX() { return x - 40; }
    private double canopyY() { return 190; }
    private double heroSpaceRight() { return x - halfWidth - 20; }

    @Override
    void update(double dt, World world) {
        super.update(dt, world);
        if (!started) {
            double hx = world.hero().x;
            if (hx < arenaLeft + 60 || hx > arenaRight) return;
            started = true;
            world.lockCamera(arenaLeft);
            for (Entity e : world.entities())
                if ((e instanceof Enemies.Enemy || e instanceof Enemies.Wave) && !e.dead) e.dead = true;
            world.banner("Môn cuối: VẬT LÝ! VÀO THI!", 2.0);
            world.playMusic(Audio.Song.BOSS);
            attackTimer = 2.4;
        }
        time += dt;
        shootable = dying < 0 && phaseShift <= 0;
        if (dying >= 0) {
            dying += dt;
            if (random.nextInt(4) == 0) world.effect(Effect.Kind.BOOM, x - 120 + random.nextDouble() * 240, 120 + random.nextDouble() * 320);
            if (dying > 2.6 && !dead) {
                dead = true;
                for (Entity e : owned) e.dead = true;
                world.bossDefeated();
                world.positivePoint(arenaLeft + 300);
            }
            return;
        }
        int wanted = health > PHASE_FLOOR[0] ? 1 : health > PHASE_FLOOR[1] ? 2 : 3;
        if (wanted != phase) {
            phase = wanted;
            phaseShift = 1.4;
            attackTimer = 1.6;
            step = 0;
            clearAttacks();
            setFlip(world, false);
            flipClock = 0;
            switch (phase) {
                case 2 -> world.banner("TRỌNG LỰC ĐẢO CHIỀU!", 1.4);
                case 3 -> world.banner("GIÓ THU", 1.4);
            }
        }
        if (phaseShift > 0) {
            phaseShift -= dt;
            return;
        }
        if (phase == 2) updateFlips(dt, world);
        owned.removeIf(e -> e.dead);
        attackTimer -= dt;
        if (attackTimer <= 0) attack(world);
    }

    private void updateFlips(double dt, World world) {
        flipClock += dt;
        double hold = flipped ? 6.5 : 4.0;
        if (flipWarn > 0) {
            flipWarn -= dt;
            if (flipWarn <= 0) {
                setFlip(world, !flipped);
                flipClock = 0;
            }
        } else if (flipClock > hold) {
            flipWarn = 1.2;
            world.announce(flipped ? "Trọng lực trở lại!" : "Trọng lực sắp đảo!");
        }
    }

    private void setFlip(World world, boolean on) {
        Level level = world.level();
        level.gravityFlips.remove(flipSpan);
        level.ceilings.remove(sky);
        if (on) {
            level.gravityFlips.add(flipSpan);
            level.ceilings.add(sky);
        }
        flipped = on;
    }

    @Override
    void damage(double amount, World world) {
        if (!shootable) return;
        super.damage(amount, world);
        if (health <= 0) {
            dead = false;
            health = Math.max(0, health);
            dying = 0;
            clearAttacks();
            setFlip(world, false);
            world.banner("QUA MÔN VẬT LÝ!", 2.6);
        }
    }

    @Override
    void destroyed(World world) {}

    @Override
    void removed(World world) {
        setFlip(world, false);
        for (Entity e : owned) e.dead = true;
    }

    private void clearAttacks() {
        for (Entity e : owned) e.dead = true;
        owned.clear();
    }

    private void spawn(World world, Entity e) {
        owned.add(e);
        world.addEntity(e);
    }

    private void attack(World world) {
        int s = step++;
        switch (phase) {
            case 1 -> {
                if (s % 3 == 2) { rollingApple(world); attackTimer = 2.0; }
                else { appleRain(world, 4, 0.32); attackTimer = 2.4; }
            }
            case 2 -> {
                if (flipWarn > 0) { attackTimer = 0.4; return; }       // a fair moment around each flip
                if (s % 3 == 2) { rollingApple(world); attackTimer = 2.2; }
                else { appleRain(world, 3, 0.36); attackTimer = 2.3; }
            }
            case 3 -> {
                switch (s % 3) {
                    case 0 -> { spawn(world, new Branch(arenaLeft, x - halfWidth, random.nextBoolean())); attackTimer = 2.2; }
                    case 1 -> { leafSpiral(world); attackTimer = 3.0; }
                    default -> { appleRain(world, 3, 0.3); attackTimer = 2.0; }
                }
            }
        }
    }

    private void appleRain(World world, int count, double gap) {
        for (int i = 0; i < count; i++) {
            spawn(world, new Apple(this, i * gap, ++apples % 4 == 0));
        }
    }

    double heroTarget(World world) {
        return Math.max(arenaLeft + 30, Math.min(heroSpaceRight() - 10, world.hero().x));
    }

    boolean flipped() {
        return flipped;
    }

    private void rollingApple(World world) {
        spawn(world, new RollingApple(x - halfWidth - 20, flipped, arenaLeft));
    }

    private void leafSpiral(World world) {
        int turn = random.nextBoolean() ? 1 : -1;
        int pinkRing = random.nextInt(4);
        for (int ring = 0; ring < 4; ring++) {
            double base = ring * 0.39;
            for (int i = 0; i < 8; i++) {
                boolean pink = ring == pinkRing && i == 3;
                spawn(world, new Leaf(canopyX(), canopyY(), base + i * Math.PI / 4, turn, ring * 0.55, pink));
            }
        }
    }

    int phase() { return phase; }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        if (phase == 2 && started) drawSky(g, cameraX, clock);
        double shake = phaseShift > 0 || dying >= 0 ? Math.sin(clock * 60) * 3 : 0;
        drawTree(g, cameraX + shake, clock);
    }

    private void drawSky(Graphics2D g, double cameraX, double clock) {
        int l = (int) (arenaLeft - cameraX), r = (int) (arenaRight - cameraX), y = (int) SKY_Y;
        boolean warn = flipWarn > 0 && (int) (clock * 8) % 2 == 0;
        int a = flipped ? 200 : warn ? 220 : 90;
        Art.fill(g, (a / 3) << 24 | 0x965AE6, l, y - 40, r - l, 40);
        Art.fill(g, a << 24 | 0xC896FF, l, y - 4, r - l, 4);
        if (flipped || warn) {
            int arrowAlpha = flipped ? 70 : 120;
            for (int i = 0; i < 16; i++) {
                double k = (clock * 0.6 + i * 0.37) % 1;
                int ax = l + 30 + (i * 61) % Math.max(1, r - l - 60);
                int ay = (int) (Level.GROUND_Y - 20 - k * (Level.GROUND_Y - SKY_Y - 40));
                Art.draw(g, "boss/newton-up-arrow-" + arrowAlpha, ax, ay);
            }
        }
        Fonts.outlined(g, flipped ? "g ↑" : "g ↓", Fonts.f24, l + 50, y + 26, 0xD8B8FF, INK);
    }

    // --- The tree, in the backgrounds' pixel art (2 world units per art pixel) ---------------------
    // Canvas: 260 x 200 art pixels, its bottom on the roof, the trunk at art x 150 (the hitbox centre).
    private static final int ART_W = 260, ART_H = 200, TRUNK_X = 150;
    private static final int OUT = 0x1A120C;
    private static java.awt.image.BufferedImage trunkArt, trunkFlash, canopyGreen, canopyAutumn;
    // Apples hanging in the canopy, art pixels.
    private static final int[][] APPLES = {{48, 96}, {82, 62}, {104, 108}, {126, 40}, {150, 84}, {174, 112}, {196, 58}, {214, 96}, {66, 118}, {236, 76}};

    private static void buildArt() {
        if (trunkArt != null) return;
        trunkArt = Art.get("boss/newton-trunk");
        trunkFlash = Art.get("boss/newton-trunk-flash");
        canopyGreen = Art.get("boss/newton-canopy");
        canopyAutumn = Art.get("boss/newton-canopy-autumn");
    }

    private void drawTree(Graphics2D g, double cameraX, double clock) {
        buildArt();
        double shake = phaseShift > 0 || dying >= 0 ? Math.sin(clock * 60) * 3 : 0;
        int left = (int) Math.round(x - TRUNK_X * 2 - cameraX + shake), top = (int) Level.GROUND_Y - ART_H * 2;
        g.drawImage(flashing() ? trunkFlash : trunkArt, left, top, ART_W * 2, ART_H * 2, null);
        // The face: one picture per expression.
        boolean hurt = flashing();
        int look = (int) Math.signum(Math.sin(clock * 0.7));
        String face = dying >= 0 ? "dead" : hurt ? "hurt" : "phase" + phase + "-look" + look;
        int fx = TRUNK_X - 24, fy = 140;
        Art.draw(g, "boss/newton-face-" + face, left + fx * 2, top + fy * 2);
        // The canopy sways (more in the autumn wind), apples bob with it.
        double sway = Math.sin(clock * 1.3) * 1.5 + (phase == 3 ? Math.sin(clock * 6) * 1.5 : 0);
        int cl = left + (int) Math.round(sway * 2);
        g.drawImage(phase == 3 ? canopyAutumn : canopyGreen, cl, top, ART_W * 2, 280, null);
        for (int i = 0; i < APPLES.length; i++) {
            double ay = APPLES[i][1] + Math.sin(clock * 2 + i) * 0.8;
            Art.draw(g, "boss/newton-apple-small", cl + (APPLES[i][0] - 3) * 2, top + (int) Math.round(ay * 2) - 8);
        }
        // A wooden plaque hanging under the canopy.
        int sx = left + 196 * 2, sy = top + 126 * 2;
        Art.draw(g, "boss/newton-plaque", sx, sy);
        // Autumn: leaves blowing off the tree.
        if (phase == 3) {
            for (int i = 0; i < 14; i++) {
                double k = (clock * 0.35 + i * 0.27) % 1;
                double lx = left + (30 + (i * 37) % 220) * 2 - k * 260 + Math.sin(clock * 3 + i) * 10, ly = top + 120 + k * 280;
                int c = i % 2 == 0 ? 0xE89A32 : 0xC9701E;
                Art.draw(g, String.format("boss/newton-falling-leaf-%06x", c), (int) lx, (int) ly);
            }
        }
    }
    // An apple aimed at where the hero stands
    static final class Apple extends Entity {
        private static final double WARN = 0.7;
        private final NewtonTree tree;
        private double delay, t, vy;
        private int dir;
        private double surface;
        private boolean aimed;

        Apple(NewtonTree tree, double delay, boolean pink) {
            super(0, -100, 14, 14);
            this.tree = tree;
            this.delay = delay;
            parryable = pink;
            erasable = !pink;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            if (!aimed) {
                aimed = true;
                dir = tree.flipped() ? -1 : 1;
                x = tree.heroTarget(world);
                surface = dir > 0 ? Level.GROUND_Y - halfHeight : SKY_Y + halfHeight;
                y = dir > 0 ? -30 : Screen.HEIGHT + 30;
            }
            t += dt;
            if (t < WARN) return;
            harmful = true;
            vy += 2600 * dt;
            y += dir * (300 + vy) * dt;
            if ((dir > 0 && y >= surface) || (dir < 0 && y <= surface)) {
                world.effect(Effect.Kind.HIT, x, surface);
                dead = true;
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (!aimed) return;
            int cx = (int) Math.round(x - cameraX);
            // The growing shadow where it will land.
            double k = Math.min(1, t / WARN);
            int sw = (int) (12 + 30 * k), sy = (int) (dir > 0 ? Level.GROUND_Y : SKY_Y);
            int alpha = (int) (50 + 80 * (sw - 12) / 30.0);
            Art.draw(g, "boss/newton-apple-shadow-" + sw, cx - sw, sy - 5);
            if (t >= WARN) drawApple(g, cx, (int) Math.round(y), 16, parryable);
        }

        static void drawApple(Graphics2D g, int cx, int cy, int r, boolean pink) {
            Art.draw(g, "boss/newton-apple-" + r + (pink ? "-pink" : ""), cx, cy);
        }
    }

    // A big apple rolling along the floor (or along the sky while gravity is flipped)
    static final class RollingApple extends Entity {
        private final double stopX;
        private final boolean onSky;
        private double spin, t;

        RollingApple(double x, boolean onSky, double stopX) {
            super(x, onSky ? SKY_Y + 30 : Level.GROUND_Y - 30, 26, 28);
            this.stopX = stopX;
            this.onSky = onSky;
            erasable = false;
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            if (t < 0.5) return;                   // wobbles at the trunk first
            harmful = true;
            x -= 360 * dt;
            spin -= 360 * dt / 30;
            if (x < stopX - 60) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX + (t < 0.5 ? Math.sin(clock * 50) * 3 : 0)), cy = (int) Math.round(y);
            // Rolling, in steps small enough that its edge moves at most a unit.
            int steps = Art.turnSteps(34), frame = Art.turnStep(spin + (onSky ? Math.PI : 0), steps);
            Art.drawTurned(g, "boss/newton-rolling-apple", steps, frame, cx, cy);
        }
    }

    // A leaf flying out of the canopy along a spiral
    static final class Leaf extends Entity {
        private final double ox, oy, angle0;
        private final int turn;
        private double delay, t;

        Leaf(double ox, double oy, double angle0, int turn, double delay, boolean pink) {
            super(ox, oy, 9, 9);
            this.ox = ox;
            this.oy = oy;
            this.angle0 = angle0;
            this.turn = turn;
            this.delay = delay;
            parryable = pink;
            erasable = !pink;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            harmful = true;
            double r = 40 + 170 * t, a = angle0 + turn * 0.9 * t;
            x = ox + Math.cos(a) * r;
            y = oy + Math.sin(a) * r;
            if (r > 1000) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            // Spinning, in steps small enough that its tips move at most a unit.
            int steps = Art.turnSteps(12), frame = Art.turnStep(t * 6, steps);
            boolean pink = parryable;
            Art.drawTurned(g, "boss/newton-leaf" + (pink ? "-pink" : ""), steps, frame, cx, cy);
        }
    }

    // A branch shooting out of the trunk across the arena
    static final class Branch extends Entity {
        private static final double WARN = 0.9, OUT = 0.22, HOLD = 0.3, BACK = 0.16;
        private final double left, root;
        private final boolean low;
        private double t;

        Branch(double left, double root, boolean low) {
            super(root, low ? Level.GROUND_Y - 18 : Level.GROUND_Y - 120, 0, 16);
            this.left = left;
            this.root = root;
            this.low = low;
        }

        private double reach() {
            double full = root - left;
            if (t < WARN) return 0;
            double u = t - WARN;
            if (u < OUT) return full * u / OUT;
            u -= OUT;
            if (u < HOLD) return full;
            u -= HOLD;
            return full * Math.max(0, 1 - u / BACK);
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            double r = reach();
            halfWidth = r / 2;
            x = root - r / 2;
            harmful = r > 10 && t < WARN + OUT + HOLD;      // pulling back it no longer hurts
            if (t > WARN + OUT + HOLD + BACK) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cy = (int) y;
            if (t < WARN) {
                int c = (int) (t * 12) % 2 == 0 ? 0xFFFFE066 : 0xFFF08A24;
                for (double wx = left + 10; wx < root; wx += 24) Art.fill(g, c, (int) (wx - cameraX) - 4, cy - 2, 8, 4);
                Fonts.outlined(g, low ? "NHẢY!" : "ĐỨNG IM!", Fonts.f12, (left + root) / 2 - cameraX, cy - 26, 0xFFE066, INK);
                return;
            }
            int l = (int) (root - reach() - cameraX), r = (int) (root - cameraX);
            // The bark bar: its rounded ends as drawn, the middle stretched to the reach.
            Art.stretch(g, "boss/newton-branch", l - 3, cy - 17, r - l + 6, 34, 11);
            for (int bx = r - 30; bx > l + 10; bx -= 46) Art.fill(g, 0xFF000000 | BARK_DARK, bx, cy - 4, 18, 3);
            for (int bx = r - 60; bx > l; bx -= 70) {
                Art.draw(g, "boss/newton-branch-leaves", bx, cy);
            }
        }
    }
}
