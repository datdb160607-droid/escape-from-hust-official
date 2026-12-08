import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Màn 2's boss: a giant scientific calculator in front of the sports hall
final class CasioBoss extends Entity {
    static final double MAX_HEALTH = 2200;
    private static final double[] PHASE_FLOOR = {MAX_HEALTH * 0.72, MAX_HEALTH * 0.45, MAX_HEALTH * 0.2};
    private static final int BODY = 0x2E3138, BODY_LIGHT = 0x454A54, LCD = 0x9FB58A, LCD_DARK = 0x56664A, INK = 0x14161C;

    private final double arenaLeft, arenaRight;
    private final Random random = new Random(23);
    private final List<Entity> owned = new ArrayList<>();
    private boolean started;
    private int phase = 1;
    private double time, attackTimer, phaseShift;
    private int step;
    private double dying = -1;
    private String screen = "0.";
    private double pressed;               // a key just pressed (for the LCD flicker)
    private final double left, right, top, bottom;

    CasioBoss(double arenaLeft, double arenaRight) {
        super(arenaRight - 170, (110 + Level.GROUND_Y) / 2.0, 130, (Level.GROUND_Y - 110) / 2.0);
        boss = true; bossPart = true;
        this.arenaLeft = arenaLeft;
        this.arenaRight = arenaRight;
        health = MAX_HEALTH;
        left = x - 130;
        right = x + 130;
        top = 110;
        bottom = Level.GROUND_Y;
        solid = true;
    }

    private double screenX() { return x; }
    private double screenY() { return top + 70; }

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
            world.banner("Sẵn sàng? VÀO THI!", 2.0);
            world.playMusic(Audio.Song.BOSS);
            attackTimer = 2.4;
        }
        time += dt;
        pressed = Math.max(0, pressed - dt);
        shootable = dying < 0 && phaseShift <= 0;
        if (dying >= 0) {
            dying += dt;
            world.setDarkness(0, 0, 0);
            if (random.nextInt(4) == 0) world.effect(Effect.Kind.BOOM, left + random.nextDouble() * 260, top + random.nextDouble() * 340);
            if (dying > 2.6 && !dead) {
                dead = true;
                for (Entity e : owned) e.dead = true;
                world.bossDefeated();
                world.positivePoint(x - 160);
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
            switch (phase) {
                case 2 -> { screen = "SHIFT SOLVE"; world.banner("SHIFT → SOLVE", 1.4); }
                case 3 -> { screen = "Math ERROR"; world.banner("Math ERROR", 1.4); }
                default -> { screen = "LOW BATT"; world.banner("HẾT PIN!", 1.4); }
            }
        }
        if (phase == 4) {
            // The battery flickers: mostly dark, a brief flash now and then.
            // (Only full dark or none: a half-dark veil over the whole screen is slow to draw.)
            double flicker = (time % 1.7) < 0.12 ? 0 : 0.9;
            world.setDarkness(flicker, screenX(), screenY());
        }
        if (phaseShift > 0) {
            phaseShift -= dt;
            return;
        }
        owned.removeIf(e -> e.dead);
        attackTimer -= dt;
        if (attackTimer <= 0) attack(world);
    }

    @Override
    void damage(double amount, World world) {
        if (!shootable) return;
        super.damage(amount, world);
        if (health <= 0) {
            dead = false;
            health = Math.max(0, health);
            dying = 0;
            screen = "QUA MÔN! 10";
            clearAttacks(world);
            world.banner("QUA MÔN!", 2.6);
        }
    }

    @Override
    void destroyed(World world) {}

    @Override
    void removed(World world) {
        world.setDarkness(0, 0, 0);
    }

    private void clearAttacks(World world) {
        for (Entity e : owned) e.dead = true;
        owned.clear();
        world.level().platforms.removeIf(p -> p.kind() == Level.PlatformKind.TEMPORARY && p.left() >= arenaLeft - 10);
    }

    private void spawn(World world, Entity e) {
        owned.add(e);
        world.addEntity(e);
    }

    private void attack(World world) {
        int s = step++;
        switch (phase) {
            case 1 -> {
                if (s % 2 == 0) { keyVolley(world, 3); attackTimer = 2.6; }
                else { acSweep(world, s % 4 == 3 ? 2 : 1); attackTimer = 2.4; }
            }
            case 2 -> {
                switch (s % 3) {
                    case 0 -> { graph(world, GraphLaser.Kind.SIN); attackTimer = 2.9; }
                    case 1 -> { keyVolley(world, 3); attackTimer = 2.2; }
                    default -> { graph(world, random.nextBoolean() ? GraphLaser.Kind.SQUARE : GraphLaser.Kind.INVERSE); attackTimer = 2.9; }
                }
            }
            case 3 -> {
                switch (s % 3) {
                    case 0 -> { errorLetters(world); attackTimer = 3.0; }
                    case 1 -> { keyBugs(world); attackTimer = 2.8; }
                    default -> { keyVolley(world, 4); attackTimer = 2.4; }
                }
            }
            default -> {
                if (s % 2 == 0) { keyVolley(world, 3); attackTimer = 2.3; }
                else { acSweep(world, 1); attackTimer = 2.2; }
            }
        }
    }

    private void keyVolley(World world, int count) {
        pressed = 0.4;
        String[] digits = {"7", "8", "9", "4", "5", "6", "1", "2", "3", "0"};
        int pink = random.nextInt(count);
        for (int i = 0; i < count; i++) {
            double sx = left + 40 + random.nextDouble() * 180, sy = top + 200 + random.nextDouble() * 120;
            double tx = world.hero().x + (i - (count - 1) / 2.0) * 95, ty = world.hero().bodyCenterY();
            double flight = 0.9 + i * 0.12;
            double vx = (tx - sx) / flight, vy = (ty - sy) / flight - 900 * flight / 2;
            spawn(world, new FlyingKey(sx, sy, vx, vy, i == pink ? "=" : digits[random.nextInt(digits.length)], i == pink, i * 0.15));
        }
        screen = (random.nextInt(9) + 1) + "+" + (random.nextInt(9) + 1);
    }

    private void acSweep(World world, int waves) {
        pressed = 0.4;
        screen = "AC";
        for (int i = 0; i < waves; i++) spawn(world, new ShockWave(left - 10, i * 0.9));
    }

    private void graph(World world, GraphLaser.Kind kind) {
        screen = kind.label;
        spawn(world, new GraphLaser(arenaLeft, kind, world.hero().x));
    }

    // Low and high letters alternate, and each drop swaps which letters are high.
    private int errorDrops;

    private void errorLetters(World world) {
        String word = "ERROR";
        int flip = errorDrops++ % 2;
        for (int i = 0; i < word.length(); i++) {
            double lx = arenaLeft + 90 + i * 140 + random.nextInt(30);
            spawn(world, new ErrorLetter(lx, String.valueOf(word.charAt(i)), i * 0.25, Level.LOW_Y - 40 * ((i + flip) % 2)));
        }
    }

    private void keyBugs(World world) {
        for (int i = 0; i < 2; i++) spawn(world, new KeyBug(left - 20 - i * 50, i == 0 ? "+" : "−"));
    }

    int phase() { return phase; }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        int l = (int) (left - cameraX), r = (int) (right - cameraX), t = (int) top, b = (int) bottom;
        int shake = phaseShift > 0 || dying >= 0 ? (int) (Math.sin(clock * 60) * 3) : 0;
        l += shake;
        r += shake;
        int w = r - l, h = b - t;
        int sx = l + 22, sy = t + 36, sw = r - l - 44, sh = 84;
        // The case, its brand, the solar strip and the frame round the LCD.
        boolean flash = flashing();
        Art.draw(g, "boss/casio-body" + (flash ? "-flash" : ""), l, t);
        // LCD: its face.
        boolean dead = dying > 0.3;
        Art.fill(g, 0xFF000000 | (phase == 4 && !dead && (int) (clock * 6) % 5 == 0 ? LCD_DARK : LCD), sx, sy, sw, sh);
        String text = phaseShift > 0 && (int) (clock * 8) % 2 == 0 ? "" : screen;
        Fonts.outlined(g, text, Fonts.f24, sx + sw / 2.0, sy + 22, 0x1E2A18, LCD);
        // Eyes on the LCD.
        int ey = sy + 54;
        if (dying >= 0) {
            Fonts.outlined(g, "^ ^", Fonts.f24, sx + sw / 2.0, ey, 0x1E2A18, LCD);
        } else if (phase >= 3) {
            Fonts.outlined(g, "x _ x", Fonts.f24, sx + sw / 2.0, ey, 0x1E2A18, LCD);
        } else {
            int look = (int) Math.signum(Math.sin(clock));
            Art.draw(g, "boss/casio-eyes-" + look, sx + sw / 2, ey);
        }
        // Keypad.
        String[] keys = {"SHIFT", "ALPHA", "MODE", "ON", "7", "8", "9", "DEL", "4", "5", "6", "×", "1", "2", "3", "+", "0", ".", "AC", "="};
        int kx0 = l + 22, ky0 = t + 140, kw = (r - l - 44 - 3 * 8) / 4, kh = 30;
        for (int i = 0; i < keys.length; i++) {
            int kx = kx0 + (i % 4) * (kw + 8), ky = ky0 + (i / 4) * (kh + 10);
            boolean down = pressed > 0 && (keys[i].equals("AC") ? screen.equals("AC") : i % 7 == (int) (clock * 10) % 7);
            int face = keys[i].equals("AC") ? 0xC94A3A : keys[i].equals("=") ? 0xFF5FA8 : i < 4 ? 0x5A6070 : 0x8A909C;
            String key = keys[i];
            int dy = down ? 3 : 0;
            Art.draw(g, "boss/casio-key-" + Art.slug(key) + (down ? "-down" : ""), kx, ky);
        }
    }

    // A key flying in an arc
    static final class FlyingKey extends Entity {
        private double vx, vy, delay, spin;
        private final String label;

        FlyingKey(double x, double y, double vx, double vy, String label, boolean pink, double delay) {
            super(x, y, 16, 14);
            this.vx = vx;
            this.vy = vy;
            this.label = label;
            this.delay = delay;
            parryable = pink;
            erasable = !pink;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            harmful = true;
            vy += 900 * dt;
            x += vx * dt;
            y += vy * dt;
            spin += dt * 8;
            if (y > Screen.HEIGHT + 60 || x < world.cameraX() - 80) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            // Wobbling, in tilt steps small enough that its corners move at most a unit.
            int steps = Art.turnSteps(24), tilt = (int) Math.round(Math.sin(spin) * 0.4 / (2 * Math.PI) * steps);
            boolean pink = parryable;
            int most = (int) Math.ceil(0.4 / (2 * Math.PI) * steps) + 1;
            Art.drawTurned(g, "boss/casio-flying-key-" + Art.slug(label) + (pink ? "-pink" : ""), 2 * most + 1, tilt + most, x - cameraX, y);
        }
    }

    // "AC": a low wave of static rolling along the floor
    static final class ShockWave extends Entity {
        private double delay;

        ShockWave(double x, double delay) {
            super(x, Level.GROUND_Y - 18, 26, 18);
            this.delay = delay;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            harmful = true;
            x -= 430 * dt;
            if (x < world.cameraX() - 60) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cx = (int) (x - cameraX), gy = (int) Level.GROUND_Y;
            for (int i = -26; i < 26; i += 4) {
                int h = (int) (10 + 24 * Math.abs(Math.sin(clock * 30 + i)));
                Art.fill(g, 0xC8FF785A, cx + i, gy - h, 3, h);
            }
            Fonts.outlined(g, "AC", Fonts.f12, cx, gy - 44, 0xFFE0D0, INK);
        }
    }

    // A graph laser across the arena
    static final class GraphLaser extends Entity {
        enum Kind {
            SIN("y = sin x"), SQUARE("y = x²"), INVERSE("y = 1/x");
            final String label;
            Kind(String label) { this.label = label; }
        }

        private static final double WARN = 1.1, BURN = 0.7, THICK = 12;
        private final double arenaLeft;
        private final Kind kind;
        private final double pivot;          // the asymptote / vertex x, near where you were
        private double t;

        GraphLaser(double arenaLeft, Kind kind, double heroX) {
            super(arenaLeft + Screen.WIDTH / 2.0, 300, Screen.WIDTH / 2.0, 260);
            this.arenaLeft = arenaLeft;
            this.kind = kind;
            this.pivot = Math.max(arenaLeft + 200, Math.min(arenaLeft + 620, heroX));
        }

        double curve(double wx) {
            double u = (wx - arenaLeft) / Screen.WIDTH;      // 0..1 across the arena
            return switch (kind) {
                case SIN -> 340 + 110 * Math.sin(u * Math.PI * 4 + 0.5);
                case SQUARE -> {
                    double d = (wx - pivot) / 260;
                    double y = Level.GROUND_Y - 6 - 300 * d * d;
                    yield y < 60 ? Double.NaN : y;
                }
                case INVERSE -> {
                    double d = wx - pivot;
                    if (Math.abs(d) < 40) yield Double.NaN;          // the asymptote: a safe gap
                    double y = 300 - 9000 / d;
                    yield y < 40 || y > Level.GROUND_Y ? Double.NaN : y;
                }
            };
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            harmful = t >= WARN && t < WARN + BURN;
            if (t >= WARN + BURN) dead = true;
        }

        @Override
        boolean overlaps(double cx, double cy, double hw, double hh) {
            if (!harmful) return false;
            for (double wx = cx - hw; wx <= cx + hw; wx += 4) {
                double y = curve(wx);
                if (!Double.isNaN(y) && y + THICK / 2 > cy - hh && y - THICK / 2 < cy + hh) return true;
            }
            return false;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            boolean burning = t >= WARN;
            if (burning) {
                polyline(g, cameraX, 0x78FF503C, THICK + 6);
                polyline(g, cameraX, 0xFFFFE6D2, THICK - 4);
            } else {
                int alpha = (int) (110 + 100 * Math.abs(Math.sin(clock * 10))) / 10 * 10;
                for (double wx = arenaLeft; wx < arenaLeft + Screen.WIDTH; wx += 10) {
                    double y = curve(wx);
                    if (!Double.isNaN(y)) Art.fill(g, alpha << 24 | 0xFF785A, (int) (wx - cameraX) - 2, (int) y - 2, 4, 4);
                }
                Fonts.outlined(g, kind.label, Fonts.f24, arenaLeft - cameraX + 110, 120, 0xFFB09A, INK);
            }
        }

        private void polyline(Graphics2D g, double cameraX, int argb, double thick) {
            double px = Double.NaN, py = Double.NaN;
            for (double wx = arenaLeft; wx < arenaLeft + Screen.WIDTH; wx += 6) {
                double y = curve(wx);
                if (!Double.isNaN(y) && !Double.isNaN(py)) Art.line(g, argb, (int) (px - cameraX), (int) py, (int) (wx - cameraX), (int) y, thick);
                px = wx;
                py = y;
            }
        }
    }

    // A letter of "ERROR" that falls, lands as a ledge, and fades away after a while
    static final class ErrorLetter extends Entity {
        private final String letter;
        private final double restY;
        private double delay, t;
        private Level.Platform record;

        ErrorLetter(double x, String letter, double delay, double restY) {
            super(x, -60, 50, 22);
            this.letter = letter;
            this.delay = delay;
            this.restY = restY;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            if (y < restY) {
                y = Math.min(restY, y + 600 * dt);
                harmful = true;
                if (y >= restY) world.effect(Effect.Kind.HIT, x, y);
            } else {
                harmful = false;
                if (record == null && t < 4) record = Level2Platforms.swap(world, null,
                    new Level.Platform(x - 50, x + 50, restY - 20, Level.PlatformKind.TEMPORARY));
            }
            if (t > 4.6) {
                Level2Platforms.swap(world, record, null);
                record = null;
                dead = true;
            }
        }

        @Override
        void removed(World world) {
            if (record != null) world.level().platforms.remove(record);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            if (t > 4 && (int) (clock * 12) % 2 == 0) return;          // blinking out
            int cx = (int) (x - cameraX), top = (int) (y - 20);
            Art.draw(g, "boss/casio-error-" + Art.slug(letter), cx, top);
        }
    }

    // A key that grew legs and runs at you
    static final class KeyBug extends Enemies.Enemy {
        private final String label;

        KeyBug(double x, String label) {
            super(x, Level.GROUND_Y, 16, 16, 6);
            this.label = label;
            awake = true;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            age += dt;
            x += toward(world) * 102 * dt;
            applyGravity(dt, world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) (x - cameraX), cy = (int) y;
            int step = (int) (age * 12) % 2;
            boolean flash = flashing();
            Art.draw(g, "boss/casio-key-bug-" + Art.slug(label) + "-" + step + (flash ? "-flash" : ""), cx, cy);
        }
    }
}
