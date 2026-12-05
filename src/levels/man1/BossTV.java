import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Boss of Màn 1: an old wooden-cabinet CRT television standing on a computer case
final class BossTV extends Entity {
    static final double MAX_HEALTH = 1950;
    private static final double[] PHASE_FLOOR = {MAX_HEALTH * 0.70, MAX_HEALTH * 0.40, MAX_HEALTH * 0.15};
    private static final int WOOD = 0x8B5A2B, WOOD_DARK = 0x6B4220, WOOD_LIGHT = 0xA8743F;
    private static final int CASE = 0xD8D2C0, CASE_DARK = 0xB4AD98;
    private static final int INK = 0x14161C;

    private final double arenaLeft;
    private final double arenaRight;
    private final Random random = new Random(42);
    private boolean started;
    private int phase = 1;
    private double time;
    private double attackTimer;
    private int attackIndex;
    private double phaseShift;        // brief pause and invulnerability between phases
    private double mouthOpen;
    private double hidden;            // "404": invisible and untouchable
    private double dying = -1;
    private double formatCountdown;
    private double stun;              // Lớp tài năng: parried the pink Del key
    private final List<Entity> owned = new ArrayList<>();

    // Body layout (world units).
    private final double tvLeft, tvRight, tvTop, tvBottom;
    private final double screenL, screenR, screenT, screenB;

    BossTV(double arenaLeft, double arenaRight) {
        // Hurtbox covers the TV and the case below it, so straight shots from the ground land.
        super(arenaRight - 170, (118 + Level.GROUND_Y) / 2, 150, (Level.GROUND_Y - 118) / 2);
        boss = true; bossPart = true;
        this.arenaLeft = arenaLeft;
        this.arenaRight = arenaRight;
        tvLeft = x - 150;
        tvRight = x + 150;
        tvTop = 118;
        tvBottom = 342;
        screenL = tvLeft + 20;
        screenR = tvLeft + 210;
        screenT = tvTop + 22;
        screenB = tvBottom - 30;
        health = MAX_HEALTH;
        solid = true;
    }

    @Override
    void update(double dt, World world) {
        super.update(dt, world);
        if (!started) {
            double hx = world.hero().x;
            if (hx < arenaLeft + 60 || hx > arenaRight) return;
            started = true;
            world.lockCamera(arenaLeft);
            // Stragglers from the run (a ½ that followed you in, plus signs) leave the stage.
            for (Entity e : world.entities()) {
                if ((e instanceof Enemies.Enemy || e instanceof Enemies.Wave) && !e.dead) {
                    e.dead = true;
                    world.effect(Effect.Kind.HIT, e.x, e.y);
                }
            }
            world.banner("Sẵn sàng? VÀO THI!", 2.0);
            world.playMusic(Audio.Song.BOSS);
            attackTimer = 2.4;
        }
        time += dt;
        mouthOpen = Math.max(0, mouthOpen - dt * 3);
        hidden = Math.max(0, hidden - dt);
        shootable = hidden == 0 && dying < 0 && phaseShift <= 0;

        if (dying >= 0) {
            dying += dt;
            if (random.nextInt(4) == 0) {
                world.effect(Effect.Kind.BOOM, tvLeft + random.nextDouble() * 300, tvTop + random.nextDouble() * 330);
            }
            if (dying > 2.6 && !dead) {
                dead = true;
                for (Entity e : owned) e.dead = true;
                world.bossDefeated();
                world.positivePoint(x);
            }
            return;
        }

        int wanted = phaseFor(health);
        if (wanted != phase) {
            phase = wanted;
            phaseShift = 1.3;
            attackTimer = 1.6;
            attackIndex = 0;
            clearAttacks();
            if (phase == 4) {
                formatCountdown = 3.4;
                world.banner("FORMAT C:", 1.4);
            }
        }
        if (phaseShift > 0) {
            phaseShift -= dt;
            return;
        }
        if (stun > 0) {
            stun -= dt;
            return;
        }
        if (phase == 4 && formatCountdown > 0) {
            formatCountdown -= dt;
            return;
        }
        owned.removeIf(e -> e.dead);
        attackTimer -= dt;
        if (attackTimer <= 0) {
            attack(world);
        }
    }

    private static int phaseFor(double health) {
        if (health > PHASE_FLOOR[0]) return 1;
        if (health > PHASE_FLOOR[1]) return 2;
        if (health > PHASE_FLOOR[2]) return 3;
        return 4;
    }

    @Override
    void damage(double amount, World world) {
        if (!shootable) return;
        super.damage(stun > 0 ? amount * 1.5 : amount, world);
        if (health <= 0) {
            dead = false;              // play the breakdown before vanishing
            startDying(world);
        }
    }

    @Override
    void destroyed(World world) {}

    private void startDying(World world) {
        if (dying >= 0) return;
        dying = 0;
        health = Math.max(0, health);
        clearAttacks();
        world.banner("QUA MÔN!", 2.6);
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
        int step = attackIndex++;
        switch (phase) {
            case 1 -> {
                switch (step % 3) {
                    case 0 -> { codeVolley(world, 3); attackTimer = 3.3; }
                    case 1 -> { bracketCage(world); attackTimer = CAGE_SECONDS + 0.9; }
                    default -> { bugs(world, 2); attackTimer = 2.6; }
                }
            }
            case 2 -> {
                switch (step % 3) {
                    case 0 -> { errorWindows(world); attackTimer = 3.2; }
                    case 1 -> { infiniteLoop(world); attackTimer = 1.8 + 3 * LoopBit.BEAT + 1.0; }
                    default -> { stackOverflow(world); attackTimer = 4.2; }
                }
            }
            case 3 -> {
                switch (step % 3) {
                    case 0 -> { lasers(world); attackTimer = 4.0; }
                    case 1 -> { spawn(world, new Cursor(arenaLeft + 60, 80)); attackTimer = 4.6; }
                    default -> { vanish404(world); attackTimer = 3.6; }
                }
            }
            default -> {
                // Format C: the floor cracks, code keeps coming. Lớp tài năng adds Ctrl + Alt + Del.
                if (world.talent() && step % 3 == 2) {
                    ctrlAltDel(world);
                    attackTimer = 4.4;
                } else if (step % 2 == 0) {
                    segfault(world);
                    attackTimer = 2.3;
                } else {
                    codeVolley(world, 2);
                    attackTimer = 2.0;
                }
            }
        }
    }

    private static final String[] CODE = {"for(;;)", "while(1)", "i++", "x/0", "goto 10", "NULL", "malloc()"};
    private static final double LOW_LANE = Level.GROUND_Y - 24;   // jump over
    private static final double MID_LANE = Level.GROUND_Y - 74;   // duck under

    private void codeVolley(World world, int count) {
        for (int i = 0; i < count; i++) {
            double lane = random.nextBoolean() ? LOW_LANE : MID_LANE;
            boolean pink = i == count - 1 && random.nextInt(2) == 0;
            spawn(world, new CodeLine(screenL - 10, lane, CODE[random.nextInt(CODE.length)], pink, i * 1.2));
        }
        mouthOpen = 1;
    }

    private static final double CAGE_SECONDS = BracketWall.WARN + BracketWall.FALL + BracketWall.HOLD
        + (BracketWall.GAP / 2 - 34) / BracketWall.CLOSE_SPEED + BracketWall.SNAP + BracketWall.RISE;

    private void bracketCage(World world) {
        for (Entity e : owned) {
            if (!e.dead && e.harmful) {
                e.dead = true;
                world.effect(Effect.Kind.HIT, e.x, e.y);
            }
        }
        // Always in the middle of the room, so the way out never runs into the TV.
        double center = (arenaLeft + 40 + tvLeft - 30) / 2;
        spawn(world, new BracketWall(center, -1, world.easy()));
        spawn(world, new BracketWall(center, 1, world.easy()));
    }

    private void bugs(World world, int count) {
        for (int i = 0; i < count; i++) spawn(world, new Bug(tvLeft - 20 - i * 40, i * 0.5));
        mouthOpen = 1;
    }

    // Three windows in three of four slots across the floor: the empty slot is always safe.
    private void errorWindows(World world) {
        double left = arenaLeft + 20, slot = (tvLeft - 20 - left) / 4;
        int empty = random.nextInt(4), n = 0;
        for (int s = 0; s < 4; s++) {
            if (s == empty) continue;
            double stop = n % 2 == 0 ? Level.LOW_Y : Level.LOW_Y - 70;
            spawn(world, new ErrorWindow(left + slot * (s + 0.5), stop, n * 0.45));
            n++;
        }
    }

    private void infiniteLoop(World world) {
        double cx = (screenL + screenR) / 2, cy = (screenT + screenB) / 2;
        // Fired two at a time, four beats; one of each pair is pink.
        for (int pair = 0; pair < 4; pair++) {
            int pink = random.nextInt(2);
            for (int k = 0; k < 2; k++) spawn(world, new LoopBit(cx, cy, pair * 2 + k, k == pink));
        }
    }

    // Two staggered waves of wide columns in six slots: stand between the first, then move over.
    private void stackOverflow(World world) {
        double left = arenaLeft + 20, slot = (tvLeft - 20 - left) / 6;
        int first = random.nextInt(2);
        for (int wave = 0; wave < 2; wave++)
            for (int s = (first + wave) % 2; s < 6; s += 2)
                spawn(world, new StackColumn(left + slot * (s + 0.5), slot / 2 - 4, wave * StackColumn.NEXT_WAVE));
    }

    // Four kinds of laser, heights in units above the floor (standing 84, ducking 46, a jump
    // lifts the feet about 115, a double jump about 190):
    //   0 foot laser: jump.  1 foot + waist lasers: double jump.  2 thick high laser: duck or
    //   double jump.  3 foot + ceiling lasers: one jump only, a double jump hits the top one.
    private int laserStep;

    private void lasers(World world) {
        for (int i = 0; i < 2; i++) {
            int kind = (laserStep++ + random.nextInt(2)) % 4;
            double delay = i * 1.9;
            switch (kind) {
                case 0 -> spawn(world, new ScanBeam(arenaLeft, tvLeft, 0, 24, delay, "NHẢY!"));
                case 1 -> {
                    spawn(world, new ScanBeam(arenaLeft, tvLeft, 0, 24, delay, "NHẢY ĐÔI!"));
                    spawn(world, new ScanBeam(arenaLeft, tvLeft, 95, 120, delay, null));
                }
                case 2 -> spawn(world, new ScanBeam(arenaLeft, tvLeft, 52, 125, delay, "CÚI hoặc NHẢY ĐÔI!"));
                default -> {
                    spawn(world, new ScanBeam(arenaLeft, tvLeft, 0, 24, delay, "NHẢY 1 LẦN!"));
                    spawn(world, new ScanBeam(arenaLeft, tvLeft, 215, 240, delay, null));
                }
            }
        }
    }

    private void vanish404(World world) {
        hidden = 2.2;
        spawn(world, new PlugLunge(tvLeft, arenaLeft, LOW_LANE, 0.3));
        spawn(world, new PlugLunge(tvLeft, arenaLeft, Level.GROUND_Y - 150, 1.2));
    }

    // Three giant keys slam the three parts of the floor one after another; the last one is pink.
    private void ctrlAltDel(World world) {
        world.banner("CTRL + ALT + DEL", 1.2);
        double left = arenaLeft + 20, width = (tvLeft - 20 - left) / 3;
        int first = random.nextInt(3), dir = random.nextBoolean() ? 1 : -1;
        String[] keys = {"Ctrl", "Alt", "Del"};
        for (int i = 0; i < 3; i++) {
            int zone = ((first + dir * i) % 3 + 3) % 3;
            spawn(world, new KeySlam(this, left + width * (zone + 0.5), width / 2, keys[i], 0.4 + i * 0.6, i == 2));
        }
    }

    void stun(World world) {
        stun = 2.0;
        for (Entity e : owned) if (e instanceof KeySlam) e.dead = true;
        world.banner("TV ĐƠ MÁY!", 1.2);
    }

    private void segfault(World world) {
        int sectors = 4;
        double width = (tvLeft - arenaLeft) / sectors;
        int a = random.nextInt(sectors), b = (a + 1 + random.nextInt(sectors - 1)) % sectors;
        for (int s : new int[]{a, b}) spawn(world, new FloorCrack(arenaLeft + s * width, width));
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        if (dead) return;
        Composite old = g.getComposite();
        if (hidden > 0) g.setComposite(AlphaComposite.SrcOver.derive(0.25f));
        int ox = (int) Math.round(-cameraX);
        drawCables(g, ox);
        drawCase(g, ox);
        if (stun > 0) Fonts.outlined(g, "@ @  đơ máy", Fonts.f24, (screenL + screenR) / 2 - cameraX, tvTop - 24, 0xFFE066, INK);
        drawCabinet(g, ox);
        drawScreen(g, ox);
        drawAntennas(g, ox);
        g.setComposite(old);
        if (flashing() && hidden == 0) {
            g.setColor(new Color(255, 255, 255, 120));
            g.fillRect((int) (screenL + ox), (int) screenT, (int) (screenR - screenL), (int) (screenB - screenT));
        }
    }

    private void drawCase(Graphics2D g, int ox) {
        int l = (int) (x - 70 + ox), t = (int) tvBottom, w = 140, h = (int) (Level.GROUND_Y - tvBottom);
        g.setColor(new Color(INK));
        g.fillRect(l - 3, t, w + 6, h);
        g.setColor(new Color(CASE));
        g.fillRect(l, t, w, h);
        g.setColor(new Color(CASE_DARK));
        g.fillRect(l + w - 10, t, 10, h);
        for (int i = 0; i < 2; i++) {
            g.setColor(new Color(0x8C8676));
            g.fillRect(l + 14, t + 16 + i * 18, 90, 10);
            g.setColor(new Color(0x3C3A34));
            g.fillRect(l + 18, t + 20 + i * 18, 60, 2);
        }
        g.setColor(new Color((int) (time * 2) % 2 == 0 ? 0x5CFF7A : 0x2E9C48));
        g.fillRect(l + 18, t + h - 26, 8, 6);
        g.setColor(new Color(0x8C8676));
        for (int y = t + 60; y < t + h - 32; y += 6) g.fillRect(l + 40, y, 70, 2);
    }

    private void drawCabinet(Graphics2D g, int ox) {
        int l = (int) (tvLeft + ox), t = (int) tvTop, w = (int) (tvRight - tvLeft), h = (int) (tvBottom - tvTop);
        g.setColor(new Color(INK));
        g.fillRect(l - 4, t - 4, w + 8, h + 8);
        g.setColor(new Color(WOOD));
        g.fillRect(l, t, w, h);
        g.setColor(new Color(WOOD_LIGHT));
        g.fillRect(l, t, w, 6);
        g.fillRect(l, t, 6, h);
        g.setColor(new Color(WOOD_DARK));
        g.fillRect(l, t + h - 8, w, 8);
        g.fillRect(l + w - 8, t, 8, h);
        for (int y = t + 14; y < t + h - 10; y += 18) {           // wood grain
            g.fillRect(l + 230, y, 50, 2);
        }
        // Screen bezel.
        g.setColor(new Color(0x2A2D33));
        g.fillRoundRect((int) (screenL + ox) - 8, (int) screenT - 8, (int) (screenR - screenL) + 16, (int) (screenB - screenT) + 16, 24, 24);
        // Control panel: two knobs and a speaker grille.
        int px = (int) (screenR + ox) + 22;
        for (int i = 0; i < 2; i++) {
            int ky = t + 40 + i * 52;
            g.setColor(new Color(INK));
            g.fillOval(px - 2, ky - 2, 40, 40);
            g.setColor(new Color(0xC9C4B6));
            g.fillOval(px, ky, 36, 36);
            double a = time * (i == 0 ? 1.3 : -0.8) + phase;
            g.setColor(new Color(INK));
            g.fillRect(px + 17 + (int) (Math.cos(a) * 11), ky + 17 + (int) (Math.sin(a) * 11), 4, 4);
        }
        g.setColor(new Color(WOOD_DARK));
        for (int y = t + 150; y < t + h - 16; y += 7) g.fillRect(px, y, 40, 3);
        // Brand plate.
        g.setColor(new Color(0xD9B24A));
        g.fillRect(l + 80, t + h - 22, 70, 10);
        g.setColor(new Color(WOOD_DARK));
        g.fillRect(l + 86, t + h - 19, 58, 4);
    }

    private void drawScreen(Graphics2D g, int ox) {
        int l = (int) (screenL + ox), t = (int) screenT, w = (int) (screenR - screenL), h = (int) (screenB - screenT);
        int cx = l + w / 2, cy = t + h / 2;
        if (hidden > 0) {
            g.setColor(new Color(0x0B0D10));
            g.fillRect(l, t, w, h);
            Fonts.outlined(g, "404", Fonts.f36, cx, cy - 10, 0xFFFFFF, INK);
            return;
        }
        int shownPhase = dying >= 0 ? 0 : phase;
        switch (shownPhase) {
            case 1 -> {
                g.setColor(new Color(0x0E2A1E));
                g.fillRect(l, t, w, h);
                scanlines(g, l, t, w, h, 0x0A2017);
                int c = 0x5CFF7A;
                g.setColor(new Color(c));
                // Angry eyes and a code mouth.
                g.fillRect(cx - 52, cy - 34, 28, 18);
                g.fillRect(cx + 24, cy - 34, 28, 18);
                g.setColor(new Color(0x0E2A1E));
                g.fillRect(cx - 52, cy - 34, 28, 6);
                g.fillRect(cx + 24, cy - 34, 28, 6);
                g.setColor(new Color(c));
                if (mouthOpen > 0.1) {
                    g.fillRect(cx - 30, cy + 12, 60, 26);
                    g.setColor(new Color(0x0E2A1E));
                    g.fillRect(cx - 24, cy + 18, 48, 14);
                } else {
                    Fonts.outlined(g, (int) (time * 2) % 2 == 0 ? ">_" : "> ", Fonts.f24, cx, cy + 22, c, 0x0E2A1E);
                }
            }
            case 2 -> {
                g.setColor(new Color(0x2A2A30));
                g.fillRect(l, t, w, h);
                Random noise = new Random((long) (time * 20));
                for (int i = 0; i < 260; i++) {
                    int v = 60 + noise.nextInt(160);
                    g.setColor(new Color(v, v, v));
                    g.fillRect(l + noise.nextInt(w - 4), t + noise.nextInt(h - 4), 4, 4);
                }
                int jitter = noise.nextInt(7) - 3;
                g.setColor(new Color(0xFF4A4A));
                g.fillRect(cx - 54 + jitter, cy - 30, 26, 26);
                g.fillRect(cx + 26 - jitter, cy - 24, 20, 20);
                g.fillRect(cx - 34, cy + 22, 68, 8);
                Fonts.outlined(g, "ERROR", Fonts.f24, cx, t + 14, 0xFF4A4A, INK);
            }
            case 3 -> {
                g.setColor(new Color(0x1F5FBF));
                g.fillRect(l, t, w, h);
                Graphics2D sad = (Graphics2D) g.create();
                sad.translate(cx - 40, cy - 24);
                sad.scale(2.4, 2.4);
                Fonts.outlined(sad, ":(", Fonts.f36, 0, 0, 0xFFFFFF, 0x1F5FBF);
                sad.dispose();
                g.setColor(new Color(0xBFD4F2));
                for (int i = 0; i < 3; i++) g.fillRect(l + 18, cy + 18 + i * 12, w - 36 - i * 40, 4);
            }
            case 4 -> {
                g.setColor(new Color(0x050505));
                g.fillRect(l, t, w, h);
                String text = formatCountdown > 0 ? "C:\\> " + (int) Math.ceil(formatCountdown / 1.13) : "FORMAT C:";
                Fonts.outlined(g, text, Fonts.f24, cx, t + 26, 0xFF3B3B, INK);
                g.setColor(new Color(0xFF3B3B));
                g.fillRect(cx - 44, cy + 4, 24, 14);
                g.fillRect(cx + 20, cy + 4, 24, 14);
            }
            default -> {
                // Breaking down: static and a fading line.
                g.setColor(new Color(0x111114));
                g.fillRect(l, t, w, h);
                Random noise = new Random((long) (time * 30));
                for (int i = 0; i < 200; i++) {
                    g.setColor(new Color(noise.nextInt(0xFFFFFF)));
                    g.fillRect(l + noise.nextInt(w - 4), t + noise.nextInt(h - 4), 4, 4);
                }
                g.setColor(Color.WHITE);
                g.fillRect(l, cy - 2, w, 4);
            }
        }
        // Glass highlight.
        g.setColor(new Color(255, 255, 255, 40));
        g.fillRect(l + 8, t + 8, w / 3, 6);
    }

    private void scanlines(Graphics2D g, int l, int t, int w, int h, int rgb) {
        g.setColor(new Color(rgb));
        int offset = (int) (time * 40) % 6;
        for (int y = t + offset; y < t + h; y += 6) g.fillRect(l, y, w, 2);
    }

    private void drawAntennas(Graphics2D g, int ox) {
        int bx = (int) (x - 40 + ox), by = (int) tvTop - 4;
        double sway = Math.sin(time * 2) * 6;
        int[][] tips = {{bx - 90 + (int) sway, by - 96}, {bx + 70 - (int) sway, by - 104}};
        Stroke old = g.getStroke();
        g.setColor(new Color(INK));
        g.fillOval(bx - 16, by - 14, 32, 20);
        g.setColor(new Color(0x5C636C));
        g.fillOval(bx - 13, by - 11, 26, 14);
        for (int[] tip : tips) {
            g.setStroke(new BasicStroke(6));
            g.setColor(new Color(INK));
            g.drawLine(bx, by - 6, tip[0], tip[1]);
            g.setStroke(new BasicStroke(3));
            g.setColor(new Color(0xC9CED6));
            g.drawLine(bx, by - 6, tip[0], tip[1]);
            g.setColor(new Color(INK));
            g.fillOval(tip[0] - 7, tip[1] - 7, 14, 14);
            g.setColor(new Color(0xE0E4EA));
            g.fillOval(tip[0] - 5, tip[1] - 5, 10, 10);
        }
        g.setStroke(old);
    }

    private void drawCables(Graphics2D g, int ox) {
        Stroke old = g.getStroke();
        double sway = Math.sin(time * 1.7) * 14;
        double[][] arms = {
            {tvLeft + 4, tvTop + 120, tvLeft - 70 + sway, tvTop + 60, tvLeft - 90 + sway, Level.GROUND_Y - 30},
            {tvRight - 4, tvTop + 140, tvRight + 40, tvTop + 220, tvRight - 6, Level.GROUND_Y - 12},
        };
        for (double[] a : arms) {
            int px = (int) (a[4] + ox), py = (int) a[5];
            for (int pass = 0; pass < 2; pass++) {
                g.setStroke(new BasicStroke(pass == 0 ? 14 : 8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(pass == 0 ? INK : 0x3C4148));
                java.awt.geom.QuadCurve2D curve = new java.awt.geom.QuadCurve2D.Double(
                    a[0] + ox, a[1], a[2] + ox, a[3], px, py);
                g.draw(curve);
            }
            g.setStroke(old);
            g.setColor(new Color(INK));
            g.fillRect(px - 14, py - 12, 28, 24);
            g.setColor(new Color(0x9AA2AA));
            g.fillRect(px - 11, py - 9, 22, 18);
            g.setColor(new Color(0xD9B24A));
            g.fillRect(px - 8, py + 12, 4, 10);
            g.fillRect(px + 4, py + 12, 4, 10);
        }
        g.setStroke(old);
    }

    boolean started() { return started; }
    int phase() { return phase; }
    boolean dying() { return dying >= 0; }

    // =================================================================================
    // Attack entities
    // =================================================================================

    // A line of code flying across at foot height (jump) or chest height (duck)
    static final class CodeLine extends Entity {
        private static final double TYPING = 0.55;
        private final String text;
        private double delay;
        private double typed;

        CodeLine(double x, double y, String text, boolean pink, double delay) {
            super(x - text.length() * 7 - 10, y, text.length() * 7 + 10, 14);
            this.text = text;
            this.delay = delay;
            parryable = pink;
            erasable = true;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; harmful = false; return; }
            if (typed < TYPING) { typed += dt; harmful = false; return; }
            harmful = true;
            x -= 280 * dt;
            if (x < world.cameraX() - 200) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int l = (int) Math.round(x - halfWidth - cameraX), t = (int) Math.round(y - halfHeight);
            boolean typing = typed < TYPING;
            String shown = typing ? text.substring(0, Math.max(1, (int) (text.length() * typed / TYPING))) + "_" : text;
            g.setColor(new Color(INK));
            g.fillRect(l - 2, t - 2, (int) (halfWidth * 2) + 4, (int) (halfHeight * 2) + 4);
            g.setColor(new Color(parryable ? 0xFF5FA8 : (typing ? 0x0A1A12 : 0x0E2A1E)));
            g.fillRect(l, t, (int) (halfWidth * 2), (int) (halfHeight * 2));
            Fonts.outlined(g, shown, Fonts.f24, x - cameraX, y - 3, parryable ? 0xFFFFFF : 0x5CFF7A, INK);
        }
    }

    // One side of the bracket cage: "{" on the left, "}" on the right
    static final class BracketWall extends Entity {
        static final double WARN = 1.3, FALL = 0.3, HOLD = 0.6, CLOSE_SPEED = 62, SNAP = 0.45, RISE = 0.5;
        static final double GAP = 440;
        // Khó: top at GROUND_Y - 236, two orbs to parry out. Thường: a little lower (210), one orb.
        static final double HALF_HEIGHT = 118, EASY_HALF_HEIGHT = 105;
        private final double centerX, landX;
        private final int side;                      // -1 left "{", +1 right "}"
        private double t;
        private double snapTime = -1, riseTime = -1;
        private final List<Entity> orbs = new ArrayList<>();
        private final boolean easy;

        BracketWall(double centerX, int side) {
            this(centerX, side, false);
        }

        BracketWall(double centerX, int side, boolean easy) {
            super(centerX + side * GAP / 2, -260, 30, easy ? EASY_HALF_HEIGHT : HALF_HEIGHT);
            this.easy = easy;
            this.centerX = centerX;
            this.side = side;
            this.landX = x;
        }

        boolean closing() {
            return t >= WARN + FALL + HOLD && snapTime < 0 && riseTime < 0;
        }

        double top() {
            return y - halfHeight;
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            double ground = Level.GROUND_Y - halfHeight;
            if (t < WARN) {
                y = -260;
                harmful = false;
            } else if (t < WARN + FALL) {
                double k = (t - WARN) / FALL;
                y = -260 + (ground + 260) * k * k;
                harmful = true;
                if (t - dt < WARN + FALL && t + dt >= WARN + FALL) world.effect(Effect.Kind.BOOM, x, Level.GROUND_Y - 10);
            } else if (riseTime >= 0) {
                riseTime += dt;
                harmful = false;
                y = ground - (ground + 260) * Math.min(1, riseTime / RISE);
                if (riseTime >= RISE) dead = true;
            } else if (snapTime >= 0) {
                snapTime += dt;
                y = ground;
                if (snapTime >= SNAP) riseTime = 0;
            } else {
                y = ground;
                harmful = true;
                if (t >= WARN + FALL + HOLD) {
                    if (side < 0 && orbs.isEmpty()) {
                        // The way out. Khó: one orb a jump up, one higher above it. Thường: one orb near the top of a jump.
                        if (easy) {
                            orbs.add(new ParryOrb(centerX, Level.GROUND_Y - 200));
                        } else {
                            orbs.add(new ParryOrb(centerX, Level.GROUND_Y - 160));
                            orbs.add(new ParryOrb(centerX, Level.GROUND_Y - 280));
                        }
                        for (Entity orb : orbs) {
                            world.addEntity(orb);
                            world.effect(Effect.Kind.PARRY, orb.x, orb.y);
                        }
                    }
                    double stop = centerX + side * (halfWidth + 4);
                    x += -side * CLOSE_SPEED * dt;
                    if ((side < 0 && x >= stop) || (side > 0 && x <= stop)) {
                        x = stop;
                        snapTime = 0;
                        if (side < 0) world.effect(Effect.Kind.BOOM, centerX, Level.GROUND_Y - halfHeight);
                    }
                }
            }
            if (riseTime >= 0 || dead) for (Entity orb : orbs) orb.dead = true;
        }

        @Override
        void removed(World world) {
            for (Entity orb : orbs) orb.dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX);
            if (t < WARN + FALL) {
                // Red warning ring on the ground: a faint outline of where it lands, and a
                // thick ring growing out to it, meeting the outline the moment the bracket hits.
                int lx = (int) Math.round(landX - cameraX);
                double k = Math.min(1, t / (WARN + FALL));
                int fullW = (int) halfWidth + 22, fullH = 16;
                int groundY = (int) Level.GROUND_Y - 2;
                Stroke old = g.getStroke();
                g.setColor(new Color(230, 30, 45, 70));
                g.fillOval(lx - fullW, groundY - fullH / 2, fullW * 2, fullH);
                g.setStroke(new BasicStroke(1.5f));
                g.setColor(new Color(230, 30, 45, 160));
                g.drawOval(lx - fullW, groundY - fullH / 2, fullW * 2, fullH);
                int w = (int) Math.round(6 + (fullW - 6) * k), h = (int) Math.round(3 + (fullH - 3) * k);
                boolean blink = t > WARN * 0.6 && (int) (t * 14) % 2 == 0;
                g.setStroke(new BasicStroke(3f));
                g.setColor(blink ? new Color(255, 235, 235) : new Color(230, 30, 45));
                g.drawOval(lx - w, groundY - h / 2, w * 2, h);
                g.setStroke(old);
            }
            if (y > -230) {
                Graphics2D b = (Graphics2D) g.create();
                b.translate(cx, y + (easy ? 18 : 6));
                b.scale(4.2, easy ? 6.4 * EASY_HALF_HEIGHT / 118 : 7.6);
                Fonts.outlined(b, side < 0 ? "{" : "}", Fonts.f36, 0, -2, closing() && (int) (clock * 6) % 2 == 0 ? 0xA8FFB8 : 0x5CFF7A, INK);
                b.dispose();
            }
        }
    }

    // A little bug that crawls across the square
    static final class Bug extends Entity {
        private double delay;
        private double age;

        Bug(double x, double delay) {
            super(x, Level.GROUND_Y - 14, 22, 14);
            this.delay = delay;
            shootable = true;
            harmful = true;
            health = 5;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (delay > 0) { delay -= dt; return; }
            age += dt;
            x -= 140 * dt;
            if (x < world.cameraX() - 80) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            int step = (int) (age * 12) % 2;
            g.setColor(new Color(INK));
            for (int i = -1; i <= 1; i++) {
                g.fillRect(cx + i * 12 - 2, cy + 6 + (i + step) % 2 * 3, 4, 10);
            }
            g.fillOval(cx - 24, cy - 16, 48, 30);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0x3E9C5A));
            g.fillOval(cx - 21, cy - 13, 42, 24);
            g.setColor(new Color(INK));
            g.fillRect(cx - 1, cy - 13, 2, 24);
            g.fillOval(cx - 30, cy - 10, 14, 14);
            g.setColor(new Color(0xFF3B3B));
            g.fillRect(cx - 27, cy - 6, 4, 4);
            Fonts.outlined(g, "BUG", Fonts.f12, cx + 6, cy - 2, 0xFFFFFF, INK);
        }
    }

    // An error window: drops from the sky, then hangs as a temporary platform
    static final class ErrorWindow extends Entity {
        private final double stopY;
        private double delay;
        private double life = 4.2;
        private boolean landed;
        private Level.Platform platform;
        private CloseButton button;

        ErrorWindow(double x, double stopY, double delay) {
            super(x, -80, 80, 40);
            this.stopY = stopY;
            this.delay = delay;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            if (!landed) {
                harmful = true;
                y += 900 * dt;
                if (y - halfHeight >= stopY) {
                    y = stopY + halfHeight;
                    landed = true;
                    harmful = false;
                    platform = new Level.Platform(x - halfWidth, x + halfWidth, stopY, Level.PlatformKind.TEMPORARY);
                    world.level().platforms.add(platform);
                    button = new CloseButton(this);
                    world.addEntity(button);
                }
                return;
            }
            life -= dt;
            if (life <= 0) dead = true;
            if (dead) cleanup(world);
        }

        void cleanup(World world) {
            if (platform != null) world.level().platforms.remove(platform);
            if (button != null) button.dead = true;
        }

        @Override
        void removed(World world) {
            cleanup(world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) {
                int cx = (int) Math.round(x - cameraX);
                g.setColor(new Color(255, 80, 80, 140));
                g.fillRect(cx - 4, 6, 8, 26);
                g.fillRect(cx - 4, 38, 8, 8);
                return;
            }
            boolean fading = landed && life < 0.8 && (int) (life * 10) % 2 == 0;
            if (fading) return;
            int l = (int) Math.round(x - halfWidth - cameraX), t = (int) Math.round(y - halfHeight);
            int w = (int) (halfWidth * 2), h = (int) (halfHeight * 2);
            g.setColor(new Color(INK));
            g.fillRect(l - 2, t - 2, w + 4, h + 4);
            g.setColor(new Color(0xE6E6E6));
            g.fillRect(l, t, w, h);
            g.setColor(new Color(0x2F6DB5));
            g.fillRect(l, t, w, 16);
            Fonts.outlined(g, "Lỗi!", Fonts.f12, l + 26, t + 7, 0xFFFFFF, 0x2F6DB5);
            g.setColor(new Color(0xD9413A));
            g.fillOval(l + 12, t + 26, 26, 26);
            Fonts.outlined(g, "X", Fonts.f24, l + 25, t + 37, 0xFFFFFF, 0xD9413A);
            g.setColor(new Color(0x8C8C8C));
            g.fillRect(l + 48, t + 28, w - 60, 4);
            g.fillRect(l + 48, t + 38, w - 80, 4);
            g.setColor(new Color(0xC8C8C8));
            g.fillRect(l + w - 52, t + h - 18, 40, 12);
        }
    }

    // The pink close button on an error window: parry it to close the window and gain a card
    static final class CloseButton extends Entity {
        private final ErrorWindow window;

        CloseButton(ErrorWindow window) {
            super(window.x + window.halfWidth - 10, window.y - window.halfHeight + 8, 12, 12);
            this.window = window;
            parryable = true;
        }

        @Override
        void update(double dt, World world) {
            if (window.dead) dead = true;
        }

        @Override
        void parried(World world) {
            dead = true;
            window.dead = true;
            window.cleanup(world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(INK));
            g.fillRect(cx - 11, cy - 9, 22, 18);
            g.setColor(new Color(0xFF5FA8));
            g.fillRect(cx - 9, cy - 7, 18, 14);
            Fonts.outlined(g, "×", Fonts.f12, cx, cy - 1, 0xFFFFFF, 0xFF5FA8);
        }
    }

    // One bit of the infinite loop: orbits the screen, then shoots out at the hero
    static final class LoopBit extends Entity {
        static final double BEAT = 2.0;          // seconds between the pairs
        private final double cx, cy;
        private final int index;
        private double t;
        private double vx, vy;
        private boolean launched;
        private double flying;

        LoopBit(double cx, double cy, int index, boolean pink) {
            super(cx, cy, 13, 15);
            this.cx = cx;
            this.cy = cy;
            this.index = index;
            parryable = pink;
            erasable = true;
            harmful = true;
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            if (!launched) {
                double r = Math.min(175, t * 300);
                double a = index * Math.PI / 4 + t * 2.6;
                x = cx + Math.cos(a) * r;
                y = cy + Math.sin(a) * r;
                if (t > 1.8 + (index / 2) * LoopBit.BEAT) {
                    launched = true;
                    Hero h = world.hero();
                    double ang = Math.atan2(h.bodyCenterY() - y, h.x - x);
                    vx = Math.cos(ang) * 290;
                    vy = Math.sin(ang) * 290;
                }
            } else {
                x += vx * dt;
                y += vy * dt;
                flying += dt;
                if (flying > 6 || y > Screen.HEIGHT + 40 || y < -40) dead = true;
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int px = (int) Math.round(x - cameraX), py = (int) Math.round(y);
            g.setColor(new Color(parryable ? 0xFF5FA8 : 0x0E2A1E));
            g.fillRect(px - 13, py - 15, 26, 30);
            Fonts.outlined(g, index % 2 == 0 ? "0" : "1", Fonts.f24, px, py - 2,
                parryable ? 0xFFFFFF : 0x5CFF7A, INK);
        }
    }

    // Stack overflow: the floor glows, then a stack of frames shoots up and sinks back
    static final class StackColumn extends Entity {
        private double delay;
        private double t;
        private static final double WARN = 0.9, UP = 0.18, STAY = 0.6, DOWN = 0.3, HEIGHT = 150;
        static final double NEXT_WAVE = 1.7;        // the second wave's warning shows while the first is up

        StackColumn(double x, double halfWidth, double delay) {
            super(x, Level.GROUND_Y + 100, halfWidth, HEIGHT / 2);
            this.delay = delay;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            double rise;
            if (t < WARN) rise = 0;
            else if (t < WARN + UP) rise = (t - WARN) / UP;
            else if (t < WARN + UP + STAY) rise = 1;
            else if (t < WARN + UP + STAY + DOWN) rise = 1 - (t - WARN - UP - STAY) / DOWN;
            else { dead = true; return; }
            double top = Level.GROUND_Y - HEIGHT * rise;
            y = top + halfHeight;
            harmful = rise > 0.2;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cx = (int) Math.round(x - cameraX);
            if (t < WARN) {
                boolean blink = (int) (t * 12) % 2 == 0;
                g.setColor(new Color(blink ? 0xFF8A3A : 0xFFE066));
                int w = (int) halfWidth;
                g.fillRect(cx - w, (int) Level.GROUND_Y - 6, w * 2, 6);
                return;
            }
            int top = (int) Math.round(y - halfHeight), w = (int) halfWidth;
            for (int by = top; by < Level.GROUND_Y; by += 30) {
                int h = (int) Math.min(28, Level.GROUND_Y - by);
                g.setColor(new Color(INK));
                g.fillRect(cx - w, by, w * 2, h);
                g.setColor(new Color(0x6F5BD6));
                g.fillRect(cx - w + 3, by + 2, w * 2 - 6, h - 4);
                if (h > 14) Fonts.outlined(g, "f()", Fonts.f12, cx, by + 12, 0xFFFFFF, INK);
            }
        }
    }

    // A CRT scan line: a thin warning line, then a beam across the whole square
    static final class ScanBeam extends Entity {
        private double delay;
        private double t;
        private final double active;
        private final String hint;
        private static final double WARN = 0.9, ACTIVE = 0.5;

        ScanBeam(double arenaLeft, double rightEdge, boolean low, double delay) {
            super((arenaLeft + rightEdge) / 2, low ? Level.GROUND_Y - 26 : Level.GROUND_Y - 112,
                (rightEdge - arenaLeft) / 2, 12);
            this.delay = delay;
            this.active = ACTIVE;
            this.hint = null;
        }

        // A beam between two heights above the floor, with a hint shown while it warns.
        ScanBeam(double arenaLeft, double rightEdge, double bottom, double top, double delay, String hint) {
            super((arenaLeft + rightEdge) / 2, Level.GROUND_Y - (bottom + top) / 2, (rightEdge - arenaLeft) / 2, (top - bottom) / 2);
            this.delay = delay;
            this.active = 0.4;
            this.hint = hint;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            harmful = t >= WARN && t < WARN + active;
            if (t >= WARN + active) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int l = (int) Math.round(x - halfWidth - cameraX), w = (int) (halfWidth * 2), cy = (int) Math.round(y);
            int half = (int) halfHeight;
            if (t < WARN) {
                // Dotted lines along both edges of the coming beam.
                g.setColor(new Color((int) (t * 14) % 2 == 0 ? 0x7FB2FF : 0xFFFFFF));
                for (int px = l; px < l + w; px += 16) {
                    g.fillRect(px, cy - half, 10, 2);
                    g.fillRect(px, cy + half - 2, 10, 2);
                }
                if (hint != null) Fonts.outlined(g, hint, Fonts.f24, l + w / 2.0, 150, 0xFFE066, INK);
            } else {
                g.setColor(new Color(0x7FB2FF));
                g.fillRect(l, cy - half, w, half * 2);
                g.setColor(Color.WHITE);
                g.fillRect(l, cy - Math.max(2, half / 3), w, Math.max(4, half * 2 / 3));
            }
        }
    }

    // A giant mouse pointer: drifts after the hero and now and then "clicks" (lunges)
    static final class Cursor extends Entity {
        private double t;
        private double clickTimer = 1.1;
        private double lungeX, lungeY, lunge;

        Cursor(double x, double y) {
            super(x, y, 22, 30);
            shootable = true;
            health = 18;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            t += dt;
            Hero h = world.hero();
            harmful = lunge > 0;          // it only hurts while clicking
            if (lunge > 0) {
                lunge -= dt;
                x += lungeX * dt;
                y += lungeY * dt;
            } else {
                double a = Math.atan2(h.bodyCenterY() - y, h.x - x);
                x += Math.cos(a) * 120 * dt;
                y += Math.sin(a) * 120 * dt;
                clickTimer -= dt;
                if (clickTimer <= 0) {
                    lungeX = Math.cos(a) * 560;
                    lungeY = Math.sin(a) * 560;
                    lunge = 0.3;
                    clickTimer = 1.2;
                }
            }
            if (t > 7) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int px = (int) Math.round(x - cameraX - 18), py = (int) Math.round(y - 30);
            String[] arrow = {
                "#.........", "##........", "#o#.......", "#oo#......", "#ooo#.....", "#oooo#....",
                "#ooooo#...", "#oooooo#..", "#ooooooo#.", "#oooo####.", "#oo#o#....", "#o#.#o#...",
                "##..#o#...", "#....#o#..", ".....##..."};
            boolean warn = lunge <= 0 && clickTimer < 0.4 && (int) (clickTimer * 16) % 2 == 0;
            int fill = flashing() ? 0xFFFFFF : (warn ? 0xFF5050 : 0xF4F4F4);
            for (int r = 0; r < arrow.length; r++)
                for (int c = 0; c < arrow[r].length(); c++) {
                    char ch = arrow[r].charAt(c);
                    if (ch == '.') continue;
                    g.setColor(new Color(ch == '#' ? INK : fill));
                    g.fillRect(px + c * 4, py + r * 4, 4, 4);
                }
        }
    }

    // During "404" a plug lunges across the square at one height
    static final class PlugLunge extends Entity {
        private final double fromX, toX;
        private double delay;
        private double t;
        private static final double WARN = 0.7, OUT = 0.45, BACK = 0.5;

        PlugLunge(double fromX, double toX, double y, double delay) {
            super(fromX, y, 26, 14);
            this.fromX = fromX;
            this.toX = toX;
            this.delay = delay;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            if (t < WARN) { x = fromX; harmful = false; }
            else if (t < WARN + OUT) { x = fromX + (toX - fromX) * (t - WARN) / OUT; harmful = true; }
            else if (t < WARN + OUT + BACK) { x = toX + (fromX - toX) * (t - WARN - OUT) / BACK; harmful = false; }
            else dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cy = (int) Math.round(y);
            if (t < WARN) {
                g.setColor(new Color((int) (t * 16) % 2 == 0 ? 0xFFE066 : 0xFF5050));
                for (int px = (int) (fromX - cameraX) - 20; px > (int) (toX - cameraX); px -= 26) g.fillRect(px, cy - 2, 12, 4);
                return;
            }
            int head = (int) Math.round(x - cameraX);
            g.setColor(new Color(INK));
            g.fillRect(head, cy - 6, (int) (fromX - x), 12);
            g.setColor(new Color(0x3C4148));
            g.fillRect(head, cy - 3, (int) (fromX - x), 6);
            g.setColor(new Color(INK));
            g.fillRect(head - 30, cy - 16, 34, 32);
            g.setColor(new Color(0x9AA2AA));
            g.fillRect(head - 27, cy - 13, 28, 26);
            g.setColor(new Color(0xD9B24A));
            g.fillRect(head - 42, cy - 9, 14, 5);
            g.fillRect(head - 42, cy + 4, 14, 5);
        }
    }

    // Segmentation fault: a floor sector cracks (warning), then sparks for a moment
    // One giant key of Ctrl + Alt + Del: a red shadow, a slam, a moment down, then up again
    static final class KeySlam extends Entity {
        private static final double WARN = 0.8, DOWN = 0.5, UP = 0.35, HEIGHT = 100;
        private final BossTV tv;
        private final String label;
        private final boolean pink;
        private double delay, t, top = -HEIGHT;

        KeySlam(BossTV tv, double x, double halfW, String label, double delay, boolean pink) {
            super(x, Level.GROUND_Y - HEIGHT / 2, halfW - 6, HEIGHT / 2);
            this.tv = tv;
            this.label = label;
            this.delay = delay;
            this.pink = pink;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            double ground = Level.GROUND_Y - HEIGHT;
            if (t < WARN) {
                top = -HEIGHT;
            } else if (top < ground && t < WARN + DOWN) {
                top = Math.min(ground, top + 1800 * dt);
                if (top >= ground) world.effect(Effect.Kind.BOOM, x, Level.GROUND_Y - 10);
            } else if (t < WARN + DOWN + 0.25) {
                top = ground;
            } else {
                top -= HEIGHT * 4 * dt / UP;
                if (top < -HEIGHT) dead = true;
            }
            y = top + HEIGHT / 2;
            boolean live = t >= WARN && t < WARN + DOWN + 0.25;
            harmful = live;
            parryable = pink && live;
        }

        @Override
        void parried(World world) {
            dead = true;
            world.effect(Effect.Kind.PARRY, x, y);
            tv.stun(world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cx = (int) Math.round(x - cameraX), w = (int) halfWidth;
            if (t < WARN + DOWN) {
                double k = Math.min(1, t / WARN);
                g.setColor(new Color(255, 50, 40, (int) (70 + 110 * k)));
                g.fillOval(cx - (int) (w * k), (int) Level.GROUND_Y - 8, (int) (w * 2 * k), 16);
            }
            int ty = (int) Math.round(top);
            if (ty + HEIGHT < 0) return;
            g.setColor(new Color(INK));
            g.fillRoundRect(cx - w - 4, ty - 4, w * 2 + 8, (int) HEIGHT + 8, 18, 18);
            g.setColor(new Color(pink ? 0xFF5FA8 : 0xE9E6DC));
            g.fillRoundRect(cx - w, ty, w * 2, (int) HEIGHT, 14, 14);
            g.setColor(new Color(pink ? 0xD9408A : 0xB9B4A6));
            g.fillRect(cx - w + 4, ty + (int) HEIGHT - 16, w * 2 - 8, 12);
            Fonts.outlined(g, label, Fonts.f36, cx, ty + HEIGHT / 2 - 6, pink ? 0xFFFFFF : 0x2A2D33, INK);
        }
    }

    static final class FloorCrack extends Entity {
        private double t;
        private static final double WARN = 1.0, ACTIVE = 1.2;

        FloorCrack(double left, double width) {
            super(left + width / 2, Level.GROUND_Y - 14, width / 2 - 4, 14);
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            harmful = t >= WARN && t < WARN + ACTIVE;
            if (t >= WARN + ACTIVE) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int l = (int) Math.round(x - halfWidth - cameraX), w = (int) (halfWidth * 2), floor = (int) Level.GROUND_Y;
            if (t < WARN) {
                g.setColor(new Color((int) (t * 10) % 2 == 0 ? 0xFF3B3B : 0x8C1A1A));
                for (int i = 0; i < 6; i++) {
                    int cx = l + 10 + i * (w - 20) / 5;
                    g.fillRect(cx, floor, 4, 10);
                    g.fillRect(cx + 4, floor + 8, 10, 4);
                }
                return;
            }
            g.setColor(new Color(0x14161C));
            g.fillRect(l, floor, w, 16);
            Random r = new Random((long) (t * 25) + l);
            for (int i = 0; i < 18; i++) {
                g.setColor(new Color(r.nextBoolean() ? 0xFF3B3B : 0xFFE066));
                g.fillRect(l + r.nextInt(w), floor - r.nextInt(30), 4, 4);
            }
            Fonts.outlined(g, "SEGFAULT", Fonts.f12, x - cameraX, floor - 36, 0xFF3B3B, INK);
        }
    }
}
