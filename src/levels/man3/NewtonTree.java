import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Màn 3's boss: Newton's apple tree on the roof at sunrise
final class NewtonTree extends Entity {
    static final double MAX_HEALTH = 2600;
    private static final double[] PHASE_FLOOR = {MAX_HEALTH * 0.75, MAX_HEALTH * 0.5, MAX_HEALTH * 0.25};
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
        int wanted = health > PHASE_FLOOR[0] ? 1 : health > PHASE_FLOOR[1] ? 2 : health > PHASE_FLOOR[2] ? 3 : 4;
        if (wanted != phase) {
            phase = wanted;
            phaseShift = 1.4;
            attackTimer = 1.6;
            step = 0;
            clearAttacks(world);
            setFlip(world, false);
            flipClock = 0;
            switch (phase) {
                case 2 -> world.banner("TRỌNG LỰC ĐẢO CHIỀU!", 1.4);
                case 3 -> world.banner("GIÓ THU", 1.4);
                default -> world.banner("ĐỀ CUỐI KỲ!", 1.6);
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
            clearAttacks(world);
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

    private void clearAttacks(World world) {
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
            default -> {
                if (world.talent() && s % 3 == 2) {
                    universalGravity(world);
                    attackTimer = GravityWell.TOTAL + 0.6;
                    return;
                }
                switch (s % 5) {
                    case 0 -> { formulaLines(world); attackTimer = 2.6; }
                    case 1 -> { answers(world); attackTimer = 2.4; }
                    case 2 -> {
                        CasioBoss.GraphLaser.Kind[] kinds = CasioBoss.GraphLaser.Kind.values();
                        spawn(world, new CasioBoss.GraphLaser(arenaLeft, kinds[random.nextInt(kinds.length)], world.hero().x));
                        attackTimer = 2.8;
                    }
                    case 3 -> {
                        boolean low = random.nextBoolean();
                        spawn(world, new BossTV.ScanBeam(arenaLeft, heroSpaceRight(), low, 0));
                        spawn(world, new BossTV.ScanBeam(arenaLeft, heroSpaceRight(), !low, 1.0));
                        attackTimer = 2.8;
                    }
                    default -> { appleRain(world, 5, 0.26); attackTimer = 2.4; }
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

    private void formulaLines(World world) {
        String[] f = {"F = ma", "p = mv", "E = mc²", "v = s/t", "W = F·s", "F = kx", "a = F/m"};
        double right = heroSpaceRight();
        for (int i = 0; i < 3; i++) {
            boolean low = random.nextBoolean();
            double y = low ? Level.GROUND_Y - 20 : Level.GROUND_Y - 96;
            spawn(world, new BossTV.CodeLine(right, y, f[random.nextInt(f.length)], i == 2, i * 0.75));
        }
    }

    private void answers(World world) {
        String[] abcd = {"A", "B", "C", "D"};
        int right = random.nextInt(4);
        for (int i = 0; i < 4; i++) {
            double sx = x - 60 + random.nextDouble() * 60, sy = 160 + random.nextDouble() * 120;
            double tx = world.hero().x + (i - 1.5) * 80, ty = world.hero().bodyCenterY();
            double flight = 0.9 + i * 0.1;
            double vx = (tx - sx) / flight, vy = (ty - sy) / flight - 900 * flight / 2;
            spawn(world, new CasioBoss.FlyingKey(sx, sy, vx, vy, abcd[i], i == right, i * 0.15));
        }
    }

    // Lớp tài năng: "Vạn vật hấp dẫn", the paper pulls the hero in while apples circle it.
    private void universalGravity(World world) {
        world.banner("VẠN VẬT HẤP DẪN", 1.2);
        GravityWell well = new GravityWell(this);
        spawn(world, well);
        int pink = random.nextInt(8);
        for (int i = 0; i < 8; i++) {
            OrbitApple apple = new OrbitApple(well, i * Math.PI / 4, i == pink);
            well.apples.add(apple);
            spawn(world, apple);
        }
    }

    int phase() { return phase; }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        if (phase == 2 && started) drawSky(g, cameraX, clock);
        double shake = phaseShift > 0 || dying >= 0 ? Math.sin(clock * 60) * 3 : 0;
        if (phase == 4 && dying < 0) drawPaper(g, cameraX + shake, clock);
        else drawTree(g, cameraX + shake, clock);
    }

    private void drawSky(Graphics2D g, double cameraX, double clock) {
        int l = (int) (arenaLeft - cameraX), r = (int) (arenaRight - cameraX), y = (int) SKY_Y;
        boolean warn = flipWarn > 0 && (int) (clock * 8) % 2 == 0;
        int a = flipped ? 200 : warn ? 220 : 90;
        g.setColor(new Color(150, 90, 230, a / 3));
        g.fillRect(l, y - 40, r - l, 40);
        g.setColor(new Color(200, 150, 255, a));
        g.fillRect(l, y - 4, r - l, 4);
        if (flipped || warn) {
            g.setColor(new Color(190, 130, 255, flipped ? 70 : 120));
            for (int i = 0; i < 16; i++) {
                double k = (clock * 0.6 + i * 0.37) % 1;
                int ax = l + 30 + (i * 61) % Math.max(1, r - l - 60);
                int ay = (int) (Level.GROUND_Y - 20 - k * (Level.GROUND_Y - SKY_Y - 40));
                g.fillPolygon(new int[]{ax - 6, ax + 6, ax}, new int[]{ay + 5, ay + 5, ay - 6}, 3);
            }
        }
        Fonts.outlined(g, flipped ? "g ↑" : "g ↓", Fonts.f24, l + 50, y + 26, 0xD8B8FF, INK);
    }

    private void drawTree(Graphics2D g, double cameraX, double clock) {
        int cx = (int) (x - cameraX), base = (int) Level.GROUND_Y;
        double sway = Math.sin(clock * 1.3) * 4 + (phase == 3 ? Math.sin(clock * 7) * 3 : 0);
        // Roots and trunk.
        g.setColor(new Color(INK));
        g.fillPolygon(new int[]{cx - 92, cx + 96, cx + 58, cx + 50, cx - 46, cx - 56}, new int[]{base, base, base - 40, base - 260, base - 260, base - 40}, 6);
        g.setColor(new Color(flashing() ? 0x9A7A5A : BARK));
        g.fillPolygon(new int[]{cx - 86, cx + 90, cx + 54, cx + 46, cx - 42, cx - 52}, new int[]{base - 2, base - 2, base - 40, base - 258, base - 258, base - 40}, 6);
        g.setColor(new Color(BARK_DARK));
        for (int i = 0; i < 6; i++) g.fillRect(cx - 34 + i * 14, base - 250 + (i * 37) % 60, 3, 70 + (i * 23) % 50);
        // Face in the bark.
        int fy = base - 170;
        boolean hurt = flashing() || dying >= 0;
        g.setColor(new Color(INK));
        g.fillOval(cx - 34, fy - 14, 26, 24);
        g.fillOval(cx + 8, fy - 14, 26, 24);
        g.setColor(Color.WHITE);
        if (dying >= 0) {
            Fonts.outlined(g, "x   x", Fonts.f24, cx, fy - 2, 0xFFFFFF, INK);
        } else {
            g.fillOval(cx - 30, fy - 10, 18, 16);
            g.fillOval(cx + 12, fy - 10, 18, 16);
            g.setColor(new Color(INK));
            int look = -3;
            g.fillRect(cx - 24 + look, fy - 5, 7, 7);
            g.fillRect(cx + 18 + look, fy - 5, 7, 7);
        }
        g.setColor(new Color(INK));
        g.fillRect(cx - 40, fy - 24, 30, 6);           // heavy brows
        g.fillRect(cx + 10, fy - 24, 30, 6);
        if (hurt) g.fillOval(cx - 14, fy + 26, 28, 24);
        else g.fillRect(cx - 22, fy + 32, 44, 8);
        // Branch arms.
        g.setColor(new Color(BARK));
        Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(16, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(cx - 30, base - 240, cx - 150, (int) (base - 320 + sway));
        g.drawLine(cx + 20, base - 250, cx + 110, (int) (base - 340 + sway));
        g.setStroke(old);
        // Canopy.
        int ccx = (int) (canopyX() - cameraX), ccy = (int) (canopyY() + sway);
        int[][] blobs = {{-170, 10, 120, 80}, {-60, -40, 150, 100}, {80, -10, 130, 90}, {-120, 60, 120, 70}, {40, 70, 140, 70}, {-20, 20, 170, 110}};
        for (int[] b : blobs) {
            g.setColor(new Color(INK));
            g.fillOval(ccx + b[0] - b[2] / 2 - 3, ccy + b[1] - b[3] / 2 - 3, b[2] + 6, b[3] + 6);
        }
        for (int[] b : blobs) {
            g.setColor(new Color(phase == 3 ? 0xC98A2A : LEAF));
            g.fillOval(ccx + b[0] - b[2] / 2, ccy + b[1] - b[3] / 2, b[2], b[3]);
            g.setColor(new Color(phase == 3 ? 0xE0A84A : LEAF_LIGHT));
            g.fillOval(ccx + b[0] - b[2] / 3, ccy + b[1] - b[3] / 2 + 6, b[2] / 2, b[3] / 3);
        }
        g.setColor(new Color(phase == 3 ? 0xA06A1E : LEAF_DARK));
        for (int i = 0; i < 14; i++) g.fillOval(ccx - 200 + (i * 53) % 380, ccy - 30 + (i * 29) % 110, 14, 10);
        // Apples still hanging.
        for (int i = 0; i < 9; i++) {
            int ax = ccx - 190 + (i * 47) % 360, ay = ccy - 10 + (i * 31) % 100;
            Apple.drawApple(g, ax, ay, 9, false);
        }
        Fonts.outlined(g, "F = G·m·M/r²", Fonts.f12, ccx - 30, ccy - 80, 0xFFFFFF, INK);
    }

    private void drawPaper(Graphics2D g, double cameraX, double clock) {
        int cx = (int) (x - cameraX), top = 110, bottom = (int) Level.GROUND_Y;
        Graphics2D p = (Graphics2D) g.create();
        p.rotate(Math.sin(clock * 1.5) * 0.03, cx, (top + bottom) / 2.0);
        p.setColor(new Color(INK));
        p.fillRect(cx - 124, top - 4, 248, bottom - top + 4);
        p.setColor(new Color(flashing() ? 0xFFE0E0 : 0xF7F3E8));
        p.fillRect(cx - 120, top, 240, bottom - top - 2);
        p.setColor(new Color(0xD8D2C0));
        for (int y = top + 90; y < bottom - 10; y += 18) p.fillRect(cx - 104, y, 208, 1);
        Fonts.outlined(p, "ĐỀ THI CUỐI KỲ", Fonts.f24, cx, top + 24, 0xCD1628, 0xF7F3E8);
        Fonts.outlined(p, "Vật lý đại cương", Fonts.f12, cx, top + 50, 0x2A2D33, 0xF7F3E8);
        Fonts.outlined(p, "Thời gian: 90 phút", Fonts.f12, cx, top + 68, 0x5C636C, 0xF7F3E8);
        String[] q = {"Câu 1. F = ?", "Câu 2. p = ?", "Câu 3. g = ?", "Câu 4. E = ?"};
        for (int i = 0; i < q.length; i++) Fonts.outlined(p, q[i], Fonts.f12, cx - 50, top + 104 + i * 54, 0x2A2D33, 0xF7F3E8);
        // Face: furious eyes in red pen.
        int fy = top + 170;
        p.setColor(new Color(0xCD1628));
        p.setStroke(new BasicStroke(5));
        p.drawLine(cx + 10, fy - 20, cx + 40, fy - 10);
        p.drawLine(cx + 100, fy - 20, cx + 70, fy - 10);
        p.fillOval(cx + 18, fy - 6, 16, 16);
        p.fillOval(cx + 76, fy - 6, 16, 16);
        p.drawArc(cx + 30, fy + 30, 50, 30, 20, 140);
        Fonts.outlined(p, "0đ", Fonts.f36, cx + 56, bottom - 46, 0xCD1628, 0xF7F3E8);
        p.dispose();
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
            g.setColor(new Color(0, 0, 0, (int) (50 + 80 * k)));
            g.fillOval(cx - sw, sy - 5, sw * 2, 10);
            if (t >= WARN) drawApple(g, cx, (int) Math.round(y), 16, parryable);
        }

        static void drawApple(Graphics2D g, int cx, int cy, int r, boolean pink) {
            g.setColor(new Color(INK));
            g.fillOval(cx - r - 2, cy - r - 2, 2 * r + 4, 2 * r + 4);
            g.setColor(new Color(pink ? 0xFF5FA8 : 0xD8262E));
            g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            g.setColor(new Color(255, 255, 255, 140));
            g.fillOval(cx - r / 2, cy - r / 2 - 2, Math.max(2, r / 2), Math.max(2, r / 3));
            g.setColor(new Color(BARK_DARK));
            g.fillRect(cx - 1, cy - r - 5, 3, 6);
            g.setColor(new Color(LEAF));
            g.fillOval(cx + 1, cy - r - 6, Math.max(4, r / 2), Math.max(3, r / 4));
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
            Graphics2D r = (Graphics2D) g.create();
            r.rotate(spin, cx, cy);
            if (onSky) r.rotate(Math.PI, cx, cy);
            Apple.drawApple(r, cx, cy, 28, false);
            r.dispose();
        }
    }

    // A leaf flying out of the canopy along a spiral
    // Pulls the hero towards the tree for a few seconds; ends early if the golden apple is parried
    static final class GravityWell extends Entity {
        static final double WARN = 0.8, PULL = 4.0, TOTAL = WARN + PULL;
        private static final double STRENGTH = 230;
        final List<OrbitApple> apples = new ArrayList<>();
        final double cx, cy, radius = 230;
        private double t;

        GravityWell(NewtonTree tree) {
            super(tree.x, 330, 0, 0);
            cx = tree.x;
            cy = 330;
        }

        double time() {
            return t;
        }

        void end(World world) {
            if (dead) return;
            dead = true;
            for (OrbitApple a : apples) {
                a.dead = true;
                world.effect(Effect.Kind.SHATTER, a.x, a.y);
            }
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            if (t >= WARN) {
                Hero h = world.hero();
                h.nudge(Math.signum(cx - h.x) * STRENGTH * dt);
            }
            if (t >= TOTAL) end(world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int x0 = (int) (cx - cameraX);
            g.setColor(new Color(150, 90, 230, t < WARN ? 150 : 80));
            for (int i = 0; i < 3; i++) {
                double k = ((clock * -0.9 + i / 3.0) % 1 + 1) % 1;
                int r = (int) (60 + k * 520);
                g.drawOval(x0 - r, (int) cy - r / 2, 2 * r, r);
            }
            if (t >= WARN) {
                g.setColor(new Color(200, 150, 255, 160));
                for (int i = 0; i < 6; i++) {
                    int ax = x0 - 140 - ((int) (clock * 260) + i * 90) % 520, ay = 300 + (i % 3) * 60;
                    g.fillPolygon(new int[]{ax + 10, ax - 2, ax - 2}, new int[]{ay, ay - 6, ay + 6}, 3);
                }
            }
        }
    }

    // An apple circling the tree during Vạn vật hấp dẫn; the golden one can be parried to end it
    static final class OrbitApple extends Entity {
        private final GravityWell well;
        private final double phase;

        OrbitApple(GravityWell well, double phase, boolean pink) {
            super(well.cx, well.cy, 14, 14);
            this.well = well;
            this.phase = phase;
            parryable = pink;
        }

        @Override
        void update(double dt, World world) {
            double t = well.time();
            double grow = Math.min(1, t / GravityWell.WARN);
            double a = phase + t * 1.6;
            x = well.cx + Math.cos(a) * well.radius * grow;
            y = well.cy + Math.sin(a) * well.radius * grow * 0.75;
            harmful = t >= GravityWell.WARN;
            if (well.dead) dead = true;
        }

        @Override
        void parried(World world) {
            world.effect(Effect.Kind.PARRY, x, y);
            well.end(world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            Apple.drawApple(g, (int) Math.round(x - cameraX), (int) Math.round(y), 16, parryable);
        }
    }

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
            Graphics2D r = (Graphics2D) g.create();
            r.rotate(t * 6, cx, cy);
            r.setColor(new Color(INK));
            r.fillOval(cx - 12, cy - 7, 24, 14);
            r.setColor(new Color(parryable ? 0xFF5FA8 : 0xE0A84A));
            r.fillOval(cx - 10, cy - 5, 20, 10);
            r.setColor(new Color(parryable ? 0xFFC6E0 : 0xA06A1E));
            r.fillRect(cx - 9, cy - 1, 18, 2);
            r.dispose();
        }
    }

    // A branch shooting out of the trunk across the arena
    static final class Branch extends Entity {
        private static final double WARN = 0.9, OUT = 0.22, HOLD = 0.45, BACK = 0.35;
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
            harmful = r > 10;
            if (t > WARN + OUT + HOLD + BACK) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cy = (int) y;
            if (t < WARN) {
                g.setColor(new Color((int) (t * 12) % 2 == 0 ? 0xFFE066 : 0xF08A24));
                for (double wx = left + 10; wx < root; wx += 24) g.fillRect((int) (wx - cameraX) - 4, cy - 2, 8, 4);
                Fonts.outlined(g, low ? "NHẢY!" : "ĐỨNG IM!", Fonts.f12, (left + root) / 2 - cameraX, cy - 26, 0xFFE066, INK);
                return;
            }
            int l = (int) (root - reach() - cameraX), r = (int) (root - cameraX);
            g.setColor(new Color(INK));
            g.fillRoundRect(l - 3, cy - 17, r - l + 6, 34, 16, 16);
            g.setColor(new Color(BARK));
            g.fillRoundRect(l, cy - 14, r - l, 28, 14, 14);
            g.setColor(new Color(BARK_DARK));
            for (int bx = r - 30; bx > l + 10; bx -= 46) g.fillRect(bx, cy - 4, 18, 3);
            g.setColor(new Color(LEAF));
            for (int bx = r - 60; bx > l; bx -= 70) {
                g.fillOval(bx - 10, cy - 28, 22, 16);
                g.fillOval(bx + 10, cy + 12, 22, 16);
            }
        }
    }
}
