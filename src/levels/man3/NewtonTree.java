import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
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

    // --- The tree, in the backgrounds' pixel art (2 world units per art pixel) ---------------------
    // Canvas: 260 x 200 art pixels, its bottom on the roof, the trunk at art x 150 (the hitbox centre).
    private static final int ART_W = 260, ART_H = 200, TRUNK_X = 150;
    private static final int OUT = 0x1A120C;
    private static java.awt.image.BufferedImage trunkArt, trunkFlash, canopyGreen, canopyAutumn;
    // Apples hanging in the canopy, art pixels.
    private static final int[][] APPLES = {{48, 96}, {82, 62}, {104, 108}, {126, 40}, {150, 84}, {174, 112}, {196, 58}, {214, 96}, {66, 118}, {236, 76}};

    private static void buildArt() {
        if (trunkArt != null) return;
        trunkArt = trunk();
        trunkFlash = brighten(trunkArt);
        canopyGreen = canopy(0x14261A, CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT, CampusArt.LEAF_HI);
        canopyAutumn = canopy(0x3A1A0A, 0x8A3E12, 0xC9701E, 0xE89A32, 0xF6C65A);
    }

    private static java.awt.image.BufferedImage trunk() {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(ART_W, ART_H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        int bark = 0x6B4E38, dark = 0x4A3424, light = 0x8C6A4C, groove = 0x3A281B;
        // Branches up into the canopy (the canopy hides their ends).
        int[][] branches = {{TRUNK_X - 4, 84, 58, 40}, {TRUNK_X + 6, 80, 228, 38}, {TRUNK_X, 76, 140, 18}, {TRUNK_X - 8, 92, 96, 60}};
        for (int pass = 0; pass < 2; pass++)
            for (int[] br : branches)
                for (double k = 0; k <= 1; k += 0.02) {
                    double bx = br[0] + (br[2] - br[0]) * k, by = br[1] + (br[3] - br[1]) * k - Math.sin(k * Math.PI) * 8;
                    double r = 8 - 4 * k;
                    if (pass == 0) p.blob(bx, by, r + 1.5, r + 1.5, OUT);
                    else p.shadedBlob(bx, by, r, r, dark, bark, light);
                }
        // Roots spreading over the roof.
        int[][] roots = {{-1, 46}, {-1, 24}, {1, 30}, {1, 52}, {-1, 66}, {1, 70}};
        for (int pass = 0; pass < 2; pass++)
            for (int[] rt : roots)
                for (double k = 0; k <= 1; k += 0.03) {
                    double rx = TRUNK_X + rt[0] * (18 + k * rt[1]), ry = 178 + k * 20 - Math.sin(k * Math.PI) * 4;
                    double r = 7 * (1 - k) + 2;
                    if (pass == 0) p.blob(rx, ry, r + 1.5, r + 1.5, OUT);
                    else p.shadedBlob(rx, ry, r, r, dark, bark, light);
                }
        // The trunk: a slightly twisting column, lit from the left, with grooves and knots.
        for (int y = 70; y < ART_H; y++) {
            double half = 25 + (y > 150 ? (y - 150) * 0.55 : 0) + (y < 96 ? (96 - y) * 0.5 : 0) + Math.sin(y * 0.15) * 1.5;
            double c = TRUNK_X + Math.sin(y * 0.05) * 3;
            int l = (int) Math.round(c - half), r = (int) Math.round(c + half);
            p.hline(l - 2, y, r - l + 5, OUT);
            for (int x = l; x <= r; x++) {
                double k = (x - l) / (double) Math.max(1, r - l);
                int col = k < 0.22 ? light : k < 0.68 ? bark : dark;
                int wave = (int) Math.round(Math.sin(y * 0.18 + x * 0.7) * 2);
                if ((x + wave) % 8 == 0 && k > 0.08 && k < 0.95) col = groove;
                if (k > 0.85 && (y + x) % 5 == 0) col = groove;
                p.dot(x, y, col);
            }
        }
        // Knots and a patch of moss on the shady side.
        for (int[] kn : new int[][]{{TRUNK_X - 14, 100}, {TRUNK_X + 12, 168}}) {
            p.blob(kn[0], kn[1], 5, 4, OUT);
            p.blob(kn[0], kn[1], 4, 3, dark);
            p.blob(kn[0] - 1, kn[1] - 1, 2, 1.5, groove);
        }
        java.util.Random r = new java.util.Random(5);
        for (int i = 0; i < 60; i++) {
            int mx = TRUNK_X + 14 + r.nextInt(14), my = 150 + r.nextInt(46);
            p.dot(mx, my, i % 3 == 0 ? CampusArt.LEAF_LIGHT : CampusArt.LEAF);
        }
        // Cracks in the roof around the roots.
        for (int i = -1; i <= 1; i += 2)
            for (int k = 0; k < 18; k++) p.dot(TRUNK_X + i * (64 + k * 2), ART_H - 2 - (k % 3 == 0 ? 1 : 0), OUT);
        p.done();
        return img;
    }

    private static java.awt.image.BufferedImage canopy(int outline, int dark, int mid, int light, int hi) {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(ART_W, 140, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        double[][] blobs = {{70, 72, 44, 32}, {122, 46, 52, 38}, {180, 54, 48, 34}, {228, 82, 30, 26}, {38, 102, 32, 22},
            {100, 98, 48, 28}, {168, 100, 50, 28}, {140, 72, 58, 38}, {214, 112, 26, 16}};
        java.util.List<double[]> bumps = new java.util.ArrayList<>();
        for (double[] b : blobs)
            for (double a = 0; a < Math.PI * 2; a += 0.45) bumps.add(new double[]{b[0] + Math.cos(a) * b[2] * 0.92, b[1] + Math.sin(a) * b[3] * 0.92, 6});
        for (double[] b : blobs) p.blob(b[0], b[1], b[2] + 2, b[3] + 2, outline);
        for (double[] m : bumps) p.blob(m[0], m[1], m[2] + 2, m[2] + 2, outline);
        for (double[] m : bumps) p.shadedBlob(m[0], m[1], m[2], m[2], dark, mid, light);
        for (double[] b : blobs) p.shadedBlob(b[0], b[1], b[2], b[3], dark, mid, light);
        // Leaf clusters: lighter tufts on the upper left of each mass, darker ones underneath.
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < 520; i++) {
            int lx = 4 + r.nextInt(ART_W - 8), ly = 4 + r.nextInt(132);
            int under = img.getRGB(lx, ly);
            if ((under >>> 24) == 0 || (under & 0xFFFFFF) == outline) continue;
            boolean top = (img.getRGB(lx, Math.max(0, ly - 6)) >>> 24) == 0 || ly < 50;
            int col = top ? (r.nextInt(3) == 0 ? hi : light) : (r.nextBoolean() ? dark : mid);
            p.rect(lx, ly, 3, 2, col);
            p.dot(lx + 1, ly - 1, col);
        }
        // A darker rim along the underside where the leaves shade themselves.
        for (int x = 0; x < ART_W; x++)
            for (int y = 139; y > 0; y--) {
                int c = img.getRGB(x, y);
                if ((c >>> 24) == 0) continue;
                if ((c & 0xFFFFFF) == outline) continue;
                for (int k = 0; k < 3 && y - k > 0; k++) if ((img.getRGB(x, y - k) & 0xFFFFFF) != outline) img.setRGB(x, y - k, 0xFF000000 | dark);
                break;
            }
        p.done();
        return img;
    }

    private static java.awt.image.BufferedImage brighten(java.awt.image.BufferedImage src) {
        java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(src.getWidth(), src.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++) {
                int c = src.getRGB(x, y);
                if ((c >>> 24) == 0) continue;
                out.setRGB(x, y, 0xFF000000 | CampusArt.lerp(c & 0xFFFFFF, 0xFFF0D0, 0.3));
            }
        return out;
    }

    // One art pixel block on screen.
    private static void px(Graphics2D g, int left, int top, double ax, double ay, int w, int h, int rgb) {
        g.setColor(new Color(rgb));
        g.fillRect(left + (int) Math.round(ax * 2), top + (int) Math.round(ay * 2), w * 2, h * 2);
    }

    private void drawTree(Graphics2D g, double cameraX, double clock) {
        buildArt();
        double shake = phaseShift > 0 || dying >= 0 ? Math.sin(clock * 60) * 3 : 0;
        int left = (int) Math.round(x - TRUNK_X * 2 - cameraX + shake), top = (int) Level.GROUND_Y - ART_H * 2;
        g.drawImage(flashing() ? trunkFlash : trunkArt, left, top, ART_W * 2, ART_H * 2, null);
        drawFace(g, left, top, clock);
        // The canopy sways (more in the autumn wind), apples bob with it.
        double sway = Math.sin(clock * 1.3) * 1.5 + (phase == 3 ? Math.sin(clock * 6) * 1.5 : 0);
        int cl = left + (int) Math.round(sway * 2);
        g.drawImage(phase == 3 ? canopyAutumn : canopyGreen, cl, top, ART_W * 2, 280, null);
        for (int i = 0; i < APPLES.length; i++) {
            double ay = APPLES[i][1] + Math.sin(clock * 2 + i) * 0.8;
            drawPixelApple(g, cl, top, APPLES[i][0], ay);
        }
        // A wooden plaque hanging under the canopy.
        int sx = left + 196 * 2, sy = top + 126 * 2;
        g.setColor(new Color(0x5C636C));
        g.drawLine(sx + 8, sy - 20, sx + 8, sy);
        g.drawLine(sx + 72, sy - 20, sx + 72, sy);
        g.setColor(new Color(OUT));
        g.fillRect(sx - 2, sy - 2, 84, 26);
        g.setColor(new Color(0xB98352));
        g.fillRect(sx, sy, 80, 22);
        g.setColor(new Color(0x8A5A34));
        g.fillRect(sx, sy + 18, 80, 4);
        Fonts.outlined(g, "F = G·mM/r²", Fonts.f12, sx + 40, sy + 10, 0xFFF2D0, 0x5A3A24);
        // Autumn: leaves blowing off the tree.
        if (phase == 3) {
            for (int i = 0; i < 14; i++) {
                double k = (clock * 0.35 + i * 0.27) % 1;
                double lx = left + (30 + (i * 37) % 220) * 2 - k * 260 + Math.sin(clock * 3 + i) * 10, ly = top + 120 + k * 280;
                px(g, (int) lx, (int) ly, 0, 0, 3, 2, i % 2 == 0 ? 0xE89A32 : 0xC9701E);
                px(g, (int) lx, (int) ly, 1, -1, 1, 1, 0x8A3E12);
            }
        }
    }

    private static void drawPixelApple(Graphics2D g, int left, int top, double ax, double ay) {
        String[] rows = {"...sl..", "..sll..", ".rrrrr.", "rhhrrrd", "rhrrrrd", "rrrrrdd", ".rrrdd.", "..rdd.."};
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < rows[r].length(); c++) {
                char ch = rows[r].charAt(c);
                if (ch == '.') continue;
                int col = switch (ch) {
                    case 's' -> 0x4A3424;
                    case 'l' -> CampusArt.LEAF_LIGHT;
                    case 'h' -> 0xFF9A8A;
                    case 'd' -> 0x9E1520;
                    default -> 0xD8262E;
                };
                px(g, left, top, ax - 3 + c, ay - 4 + r, 1, 1, col);
            }
    }

    // The face carved in the bark: heavy brows, eyes that glow angrier phase by phase, splintered teeth.
    private void drawFace(Graphics2D g, int left, int top, double clock) {
        int cx = TRUNK_X, ey = 152;
        boolean hurt = flashing();
        // Brows: ridges of bark slanting down to the middle.
        for (int i = 0; i < 12; i++) {
            px(g, left, top, cx - 22 + i, ey - 9 + i / 3, 1, 3, OUT);
            px(g, left, top, cx + 10 + i, ey - 6 - i / 3, 1, 3, OUT);
            px(g, left, top, cx - 22 + i, ey - 10 + i / 3, 1, 1, 0x8C6A4C);
            px(g, left, top, cx + 10 + i, ey - 7 - i / 3, 1, 1, 0x8C6A4C);
        }
        for (int s = -1; s <= 1; s += 2) {
            int ex = cx + s * 12;
            if (dying >= 0) {
                for (int i = -3; i <= 3; i++) {
                    px(g, left, top, ex + i, ey + i, 1, 1, OUT);
                    px(g, left, top, ex + i, ey - i, 1, 1, OUT);
                }
                continue;
            }
            // Hollow socket.
            for (int dy = -3; dy <= 3; dy++) {
                int w = (int) Math.round(5.5 * Math.sqrt(1 - dy * dy / 12.0));
                px(g, left, top, ex - w, ey + dy, w * 2 + 1, 1, OUT);
            }
            if (hurt) {
                px(g, left, top, ex - 4, ey, 9, 1, 0xE8C9A0);
                continue;
            }
            int glow = phase == 1 ? 0xFFF2C8 : phase == 2 ? 0xFFD84A : 0xFF5A3A;
            int look = (int) Math.signum(Math.sin(clock * 0.7)) ;
            px(g, left, top, ex - 2 + look, ey - 1, 4, 3, glow);
            px(g, left, top, ex - 1 + look, ey - 1, 1, 1, 0xFFFFFF);
            if (phase == 1) px(g, left, top, ex + look, ey, 2, 2, OUT);
        }
        // Mouth: a crack with splinter teeth, gaping when hurt.
        int mh = hurt || dying >= 0 ? 7 : 4;
        for (int dy = 0; dy < mh; dy++) {
            int w = 11 - Math.abs(dy - mh / 2) * 2;
            px(g, left, top, cx - w, ey + 16 + dy, w * 2 + 1, 1, OUT);
        }
        for (int i = -8; i <= 8; i += 4) {
            px(g, left, top, cx + i, ey + 16, 2, 2, 0xD8B48A);
            px(g, left, top, cx + i + 1, ey + 15 + mh, 1, 1, 0xD8B48A);
        }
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
