import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Thầy GOAT, behind his desk: a curly-haired doctor with swirly round glasses
final class GoatBoss extends Entity {
    static final double MAX_HEALTH = 3600;
    static final double CX = 480;
    private static final int ORIGIN_X = 300, ORIGIN_Y = 50;       // canvas top-left, logical
    private static final int ART_W = 180, ART_H = 160;            // canvas, art pixels
    private static final double HEAD_X = 90, HEAD_Y = 57, HEAD_R = 30;

    private final Random random = new Random(11);
    private final List<Entity> owned = new ArrayList<>();
    private final List<double[]> timerAt = new ArrayList<>();
    private final List<Runnable> timerRun = new ArrayList<>();

    private double maxHealth = MAX_HEALTH;
    private boolean started;
    private double time;
    private int phase = 1;
    private double shift = -1;          // phase change: red face, rip the suit
    private boolean ripped;
    private double attackTimer;
    private int step;
    private double dying = -1;
    private String speech;
    private double speechTime;
    private double throwTime;           // a hand raised with a paper stack
    private int throwSide = 1;
    private double talkTime;
    private final GoatHand[] slamHand = new GoatHand[2];

    GoatBoss() {
        super(CX, 230, 120, 140);
        boss = true; bossPart = true;
        health = MAX_HEALTH;
        shootable = false;
    }

    @Override
    void update(double dt, World world) {
        super.update(dt, world);
        time += dt;
        speechTime = Math.max(0, speechTime - dt);
        throwTime = Math.max(0, throwTime - dt);
        talkTime = Math.max(0, talkTime - dt);
        for (int i = 0; i < 2; i++) if (slamHand[i] != null && slamHand[i].dead) slamHand[i] = null;
        runTimers(dt);
        if (!started) {
            started = true;
            world.lockCamera(0);
            world.playMusic(Audio.Song.BOSS);
            say("Ta nói chuyện 1 chút về tương lai của em nhé.", 2.6);
            after(2.7, () -> world.banner("Sẵn sàng? VÀO THI!", 1.6));
            attackTimer = 4.0;
        }
        if (dying >= 0) {
            dying += dt;
            if (dying > 4.2 && !dead) {
                dead = true;
                world.finishLevel();
            }
            return;
        }
        shootable = shift < 0 && time > 3.0;
        if (phase == 1 && shift < 0 && health <= maxHealth * 0.5) {
            // He loses his temper: red face, shaking, then the suit is ripped off.
            shift = 0;
            clearAttacks();
            world.banner("THẦY NỔI GIẬN!", 1.6);
        }
        if (shift >= 0) {
            shift += dt;
            if (shift > 1.0 && !ripped) {
                ripped = true;
                for (int i = 0; i < 5; i++) world.effect(Effect.Kind.SHATTER, CX - 110 + i * 55, 250 + (i % 2) * 40);
            }
            if (shift > 1.9) {
                shift = -1;
                phase = 2;
                step = 0;
                attackTimer = 1.0;
            }
            return;
        }
        owned.removeIf(e -> e.dead);
        attackTimer -= dt;
        if (attackTimer <= 0) attack(world);
    }

    @Override
    void damage(double amount, World world) {
        if (!shootable || dying >= 0) return;
        super.damage(amount, world);
        if (health <= 0) {
            dead = false;
            health = 0;
            dying = 0;
            clearAttacks();
            timerAt.clear();
            timerRun.clear();
            for (Entity e : world.entities()) if (e.harmful && e != this) e.dead = true;
            world.effect(Effect.Kind.BIG_BOOM, CX, 200);
            after(0.9, () -> say("Thầy đã đánh giá sai em.", 3.3));
        }
    }

    @Override
    void destroyed(World world) {}

    private void say(String text, double seconds) {
        speech = text;
        speechTime = seconds;
        talkTime = Math.min(seconds, 1.4);
    }

    private void after(double seconds, Runnable action) {
        timerAt.add(new double[]{seconds});
        timerRun.add(action);
    }

    private void runTimers(double dt) {
        for (int i = 0; i < timerAt.size(); i++) {
            timerAt.get(i)[0] -= dt;
            if (timerAt.get(i)[0] <= 0) {
                Runnable r = timerRun.remove(i);
                timerAt.remove(i);
                i--;
                r.run();
            }
        }
    }

    private void clearAttacks() {
        for (Entity e : owned) e.dead = true;
        owned.clear();
        timerAt.clear();
        timerRun.clear();
    }

    private void spawn(World world, Entity e) {
        owned.add(e);
        world.addEntity(e);
    }

    private void attack(World world) {
        int s = step++;
        if (phase == 1) {
            switch (s % 4) {
                case 0 -> { paperVolley(world); attackTimer = 2.2; }
                case 1 -> { handSlam(world); attackTimer = 2.3; }
                case 2 -> { laptops(world); attackTimer = 1.0 + 15 * Laptop.GAP + 1.2; }
                default -> { elevator(world); attackTimer = Elevator.TOTAL + 0.6; }
            }
        } else {
            switch (s % 4) {
                case 0 -> { comments(world); attackTimer = 3.6; }
                case 1 -> { likeRain(world); attackTimer = 3.4; }
                case 2 -> { hearts(world); attackTimer = 3.0; }
                default -> { elevator(world); attackTimer = Elevator.TOTAL + 0.5; }
            }
        }
    }

    private void paperVolley(World world) {
        for (int i = 0; i < 2; i++) {
            boolean pink = i == 1 && random.nextBoolean();
            after(i * 0.6, () -> {
                throwSide = world.hero().x < CX ? -1 : 1;
                throwTime = 0.32;
            });
            after(i * 0.6 + 0.3, () -> {
                double sx = CX + throwSide * 130, sy = 250;
                double dx = world.hero().x - sx, dy = world.hero().bodyCenterY() - sy;
                double len = Math.max(1, Math.hypot(dx, dy)), speed = 340;
                spawn(world, new PaperStack(sx, sy, dx / len * speed, dy / len * speed, pink));
            });
        }
    }

    private void handSlam(World world) {
        int side = world.hero().x < CX ? 0 : 1;
        double tx = Math.max(60, Math.min(900, world.hero().x));
        GoatHand hand = new GoatHand(tx, side == 0 ? -1 : 1);
        slamHand[side] = hand;
        spawn(world, hand);
    }

    private void laptops(World world) {
        boolean leftToRight = random.nextBoolean();
        for (int i = 0; i < 15; i++) {
            int slot = leftToRight ? i : 14 - i;
            double x = 32 + slot * (Screen.WIDTH - 64) / 14.0;
            spawn(world, new Laptop(x, 0.9 + i * Laptop.GAP));
        }
    }

    private void elevator(World world) {
        Elevator e = new Elevator(world.hero(), world.level());
        spawn(world, e);
        for (Entity wall : e.walls()) spawn(world, wall);
    }

    private void comments(World world) {
        double at = 0;
        for (int i = 0; i < 4; i++) {
            after(at, () -> {
                talkTime = 0.4;
                double sx = CX, sy = 205;
                double dx = world.hero().x - sx, dy = world.hero().bodyCenterY() - sy;
                double len = Math.max(1, Math.hypot(dx, dy)), speed = 300;
                spawn(world, new CommentIcon(sx, sy, dx / len * speed, dy / len * speed));
            });
            at += 0.5 + random.nextDouble() * 0.25;
        }
    }

    private void likeRain(World world) {
        int n = 18, pinkLen = n / 4 + 1;
        int pinkStart = random.nextInt(n - pinkLen + 1);
        for (int i = 0; i < n; i++) {
            double x = 26 + i * (Screen.WIDTH - 52) / (double) (n - 1);
            spawn(world, new LikeIcon(x, i >= pinkStart && i < pinkStart + pinkLen, 320));
        }
        talkTime = 0.8;
    }

    private void hearts(World world) {
        List<Level.Platform> surfaces = new ArrayList<>(world.level().platforms);
        int pick = random.nextInt(surfaces.size() + 2);       // the floor is twice as likely
        double speed = 260;
        if (pick >= surfaces.size()) {
            boolean both = random.nextInt(3) == 0;
            int dir = random.nextBoolean() ? 1 : -1;
            spawn(world, new RollingHeart(Level.GROUND_Y, -40, Screen.WIDTH + 40, dir, speed));
            if (both) spawn(world, new RollingHeart(Level.GROUND_Y, -40, Screen.WIDTH + 40, -dir, speed));
        } else {
            Level.Platform s = surfaces.get(pick);
            spawn(world, new RollingHeart(s.y(), s.left(), s.right(), random.nextBoolean() ? 1 : -1, speed));
        }
    }

    // A layer of him that moves on the clock (clothes swaying, face talking and blinking): an animation.
    private static Art.Sprite moving(String name, double time) {
        return Art.loop("boss/goat/" + name, time);
    }

    // Thầy GOAT's face as three animations: the face itself (blinking, talking), the swirling glasses
    // (round every 126 ticks) and any sweat or steam.
    static Art.Sprite[] face(String name, double time) {
        return new Art.Sprite[]{
            Art.loop(name, time),
            Art.loop(name + "-glasses", time),
            Art.loop(name + "-extras", time)};
    }

    // One layer of him (clothes, face or hands) as a canvas-sized picture.
    private static BufferedImage layer(String name) {
        return Art.get("boss/goat/" + name);
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        double shake = shift >= 0 && shift < 1.0 ? Math.sin(time * 70) * 2 : 0;
        ComicArt.GoatOutfit outfit = phase == 2 || ripped ? ComicArt.GoatOutfit.TORN : ComicArt.GoatOutfit.RED_SUIT;
        ComicArt.Face face;
        if (dying >= 0) face = dying > 0.9 ? ComicArt.Face.CALM : ComicArt.Face.SHOCK;
        else if (shift >= 0 || phase == 2) face = ComicArt.Face.ANGRY;
        else face = talkTime > 0 ? ComicArt.Face.TALK : ComicArt.Face.SMUG;
        Art.Sprite clothes = moving("clothes-" + outfit.name().toLowerCase(), time);
        Art.Sprite[] faceLayers = face("boss/goat/face-" + face.name().toLowerCase(), time);
        Art.Sprite head = faceLayers[0], glasses = faceLayers[1], extras = faceLayers[2];
        // Hands: resting on the desk, raised to throw, or away slamming.
        String[] state = new String[2];
        for (int side = -1; side <= 1; side += 2) {
            int i = side < 0 ? 0 : 1;
            state[i] = slamHand[i] != null ? "away" : throwTime > 0 && side == throwSide ? "raised" : "rest";
        }
        BufferedImage hands = layer("hands-" + state[0] + "-" + state[1]);
        AffineTransform t = new AffineTransform();
        t.translate(ORIGIN_X - cameraX, ORIGIN_Y);
        t.scale(CampusArt.PX, CampusArt.PX);
        AffineTransform shaken = new AffineTransform(t);
        shaken.translate(shake, 0);
        for (int pass = 0; pass < (flashing() ? 2 : 1); pass++) {
            java.awt.Composite old = g.getComposite();
            if (pass == 1) g.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.25f));
            for (Art.Sprite s : new Art.Sprite[]{clothes, head, glasses, extras}) {
                AffineTransform at = new AffineTransform(shaken);
                at.translate(-s.ox(), -s.oy());
                g.drawImage(s.image(), at, null);
            }
            g.drawImage(hands, t, null);
            g.setComposite(old);
        }
        if (speechTime > 0 && speech != null) speechBubble(g, speech, 720 - cameraX, 92, CX + 60 - cameraX, 150);
        if (dying < 0) healthTick(g, cameraX);
    }

    // Share of his health taken off so far, 0 to 1.
    double damageDone() {
        return Math.max(0, Math.min(1, 1 - health / maxHealth));
    }

    private void healthTick(Graphics2D g, double cameraX) {
        int w = 200, x = (int) (CX - cameraX) - w / 2, y = 18;
        Art.fill(g, 0xFF14161C, x - 2, y - 2, w + 4, 10);
        Art.fill(g, 0xFF3A3F45, x, y, w, 6);
        Art.fill(g, 0xFF000000 | (phase == 1 ? CampusArt.HUST_RED : 0x2F64C8), x, y, (int) (w * health / maxHealth), 6);
    }

    // A speech bubble with its tail: one picture per line and tail position.
    static void speechBubble(Graphics2D g, String text, double cx, double cy, double tailX, double tailY) {
        int tw = g.getFontMetrics(Fonts.f24).stringWidth(text), bw = tw + 28, bh = 40;
        cx = Math.max(bw / 2.0 + 8, Math.min(Screen.WIDTH - bw / 2.0 - 8, cx));      // keep it on screen
        int x = (int) cx - bw / 2, y = (int) cy - bh / 2;
        int tx = (int) tailX - x, ty = (int) tailY - y, mid = (int) cx - x, c = (int) cy - y;
        int left = Math.min(-3, tx - 2), top = Math.min(-3, ty - 2);
        int right = Math.max(bw + 3, tx + 2), bottom = Math.max(bh + 3, ty + 2);
        Art.draw(g, "speech/" + Art.slug(text) + "-" + tx + "-" + ty, x, y);
    }

    int phase() { return phase; }

    // A thrown stack of papers, spinning
    static final class PaperStack extends Entity {
        private final double vx, vy;
        private double age;

        PaperStack(double x, double y, double vx, double vy, boolean pink) {
            super(x, y, 15, 11);
            this.vx = vx;
            this.vy = vy;
            harmful = true;
            erasable = !pink;
            parryable = pink;
        }

        @Override
        void update(double dt, World world) {
            age += dt;
            x += vx * dt;
            y += vy * dt;
            if (x < -60 || x > Screen.WIDTH + 60 || y > Screen.HEIGHT + 60 || y < -80) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            // Spinning, in steps small enough that its corners move at most a unit.
            int steps = Art.turnSteps(20), frame = Art.turnStep(age * 6, steps);
            int paper = parryable ? 0xFF8EC4 : 0xFBF8EE, edge = parryable ? 0xC2457E : 0xA8A08C;
            Art.drawTurned(g, "boss/goat-papers" + (parryable ? "-pink" : ""), steps, frame, x - cameraX, y);
        }
    }

    // A giant hand: hovers over you with a growing red ring on the floor, then slams down
    static final class GoatHand extends Entity {
        static final double WARN = 0.85, FALL = 0.16, STAY = 0.45, RISE = 0.4;
        private final int side;
        private double t;
        private BufferedImage image;

        GoatHand(double x, int side) {
            super(x, 40, 44, 38);
            this.side = side;
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            double ground = Level.GROUND_Y - halfHeight;
            if (t < WARN) {
                y = 40 + Math.sin(t * 9) * 3;
                harmful = false;
            } else if (t < WARN + FALL) {
                double k = (t - WARN) / FALL;
                y = 40 + (ground - 40) * k * k;
                harmful = true;
                if (t + dt >= WARN + FALL) world.effect(Effect.Kind.BOOM, x, Level.GROUND_Y - 10);
            } else if (t < WARN + FALL + STAY) {
                y = ground;
                harmful = true;
            } else if (t < WARN + FALL + STAY + RISE) {
                y = ground - (ground + 100) * (t - WARN - FALL - STAY) / RISE;
                harmful = false;
            } else {
                dead = true;
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX);
            if (t < WARN + FALL) {
                double k = Math.min(1, t / (WARN + FALL));
                int fullW = (int) halfWidth + 14, fullH = 16, gy = (int) Level.GROUND_Y - 2;
                Art.draw(g, "boss/goat-slam-zone", cx, gy);
                boolean blink = t > WARN * 0.6 && (int) (t * 14) % 2 == 0;
                int w = (int) (6 + (fullW - 6) * k), h = (int) (3 + (fullH - 3) * k);
                Art.draw(g, "boss/goat-slam-ring-" + w + "x" + h + (blink ? "-blink" : ""), cx, gy);
            }
            if (image == null) {
                image = Art.get("boss/goat-hand-" + (side < 0 ? "left" : "right"));
            }
            AffineTransform tr = new AffineTransform();
            tr.translate(cx, y + halfHeight + 4);
            tr.scale(CampusArt.PX * side, -CampusArt.PX);        // fingers point down
            tr.translate(-25, 0);
            g.drawImage(image, tr, null);
        }
    }

    // A little laptop hanging from the ceiling like an icicle; shakes, then drops
    static final class Laptop extends Entity {
        static final double GAP = 0.36;
        private double delay;
        private double vy;

        Laptop(double x, double delay) {
            super(x, 30, 13, 9);
            this.delay = delay;
            erasable = true;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) {
                delay -= dt;
                return;
            }
            harmful = true;
            vy = Math.min(700, vy + 1500 * dt);
            y += vy * dt;
            if (y >= Level.GROUND_Y - halfHeight) {
                dead = true;
                world.effect(Effect.Kind.HIT, x, Level.GROUND_Y - 8);
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            double shake = delay > 0 && delay < 0.5 ? Math.sin(clock * 60) * 2 : 0;
            int cx = (int) Math.round(x - cameraX + shake), cy = (int) Math.round(y);
            if (delay > 0) {
                // The cable it hangs from.
                Art.fill(g, 0xFF3C4148, cx - 1, 0, 2, cy - 9);
            }
            boolean alarm = delay > 0 && delay < 0.5 && (int) (clock * 10) % 2 == 0;
            Art.draw(g, "boss/goat-laptop" + (alarm ? "-alarm" : ""), cx, cy);
        }
    }

    // "Thang máy": a lift appears where you stand, doors close; be on another level by then
    static final class Elevator extends Entity {
        static final double WARN = 0.9, CLOSE = 1.1, SHUT = 0.35, OPEN = 0.3;
        static final double TOTAL = WARN + CLOSE + SHUT + OPEN;
        private static final double HALF_W = 56, BAND = 96;
        private double t;
        private final List<Entity> walls = new ArrayList<>();

        Elevator(Hero hero, Level level) {
            super(Math.max(70, Math.min(Screen.WIDTH - 70, hero.x)), 0, HALF_W, BAND / 2);
            // The floor under the hero: the ground or the highest ledge at or below her feet.
            double floor = Level.GROUND_Y;
            for (Level.Platform p : level.platforms) {
                if (p.under(hero.x, Hero.HALF_WIDTH) && p.y() >= hero.y - 2 && p.y() < floor) floor = p.y();
            }
            y = floor - BAND / 2;
            for (int side = -1; side <= 1; side += 2) {
                Entity wall = new Entity(x + side * (HALF_W + 5), y, 5, BAND / 2) {
                    @Override void render(Graphics2D g, double cameraX, double clock) {}
                };
                wall.solid = true;
                walls.add(wall);
            }
        }

        List<Entity> walls() {
            return walls;
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            harmful = t >= WARN + CLOSE && t < WARN + CLOSE + SHUT;
            if (t >= TOTAL) dead = true;
            if (dead) for (Entity w : walls) w.dead = true;
        }

        @Override
        void removed(World world) {
            for (Entity w : walls) w.dead = true;
        }

        private double closed() {
            if (t < WARN) return 0;
            if (t < WARN + CLOSE) return (t - WARN) / CLOSE;
            if (t < WARN + CLOSE + SHUT) return 1;
            return Math.max(0, 1 - (t - WARN - CLOSE - SHUT) / OPEN);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), top = (int) (y - halfHeight), bottom = (int) (y + halfHeight);
            int w = (int) HALF_W;
            float fade = (float) Math.min(1, t / 0.25);
            java.awt.Composite old = g.getComposite();
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive(fade));
            // Frame and the floor-indicator header.
            boolean blink = (int) (clock * 6) % 2 == 0;
            boolean red = blink && t < WARN + CLOSE;
            int h = bottom - top;
            Art.draw(g, "boss/goat-elevator-" + h + (red ? "-alarm" : ""), cx, top);
            // Doors sliding in from both sides.
            int door = (int) (w * closed());
            Art.fill(g, 0xFF6E7680, cx - w, top, door, h);
            Art.fill(g, 0xFF6E7680, cx + w - door, top, door, h);
            if (door > 3) {
                Art.fill(g, 0xFFB4BCC4, cx - w + door - 3, top, 2, h);
                Art.fill(g, 0xFFB4BCC4, cx + w - door + 1, top, 2, h);
            }
            if (t < WARN + CLOSE) {
                // Hint: get off this level (up or down).
                int ay = top + 10 + (int) (Math.sin(clock * 8) * 4);
                Art.draw(g, "boss/goat-elevator-arrow", cx, ay);
            }
            g.setComposite(old);
        }
    }

    // A Facebook-style comment bubble icon flying at you
    static final class CommentIcon extends Entity {
        private final double vx, vy;

        CommentIcon(double x, double y, double vx, double vy) {
            super(x, y, 16, 13);
            this.vx = vx;
            this.vy = vy;
            harmful = true;
            erasable = true;
        }

        @Override
        void update(double dt, World world) {
            x += vx * dt;
            y += vy * dt;
            if (x < -60 || x > Screen.WIDTH + 60 || y > Screen.HEIGHT + 60 || y < -80) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            Art.draw(g, "boss/goat-comment", cx, cy);
        }
    }

    // A thumbs-up "like"; a row of them falls straight down
    static final class LikeIcon extends Entity {
        private double hold = 0.8;
        private final double speed;

        LikeIcon(double x, boolean pink, double speed) {
            super(x, 24, 14, 14);
            this.speed = speed;
            parryable = pink;
            erasable = !pink;
        }

        @Override
        void update(double dt, World world) {
            if (hold > 0) {
                hold -= dt;
                return;
            }
            harmful = true;
            y += speed * dt;
            if (y > Screen.HEIGHT + 40) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            double jiggle = hold > 0 ? Math.sin(clock * 40 + x) * 2 : 0;
            int cx = (int) Math.round(x - cameraX + jiggle), cy = (int) Math.round(y);
            Art.draw(g, "boss/goat-like" + (parryable ? "-pink" : ""), cx, cy);
        }
    }

    // A heart rolling along a floor or shelf, then off its end
    static final class RollingHeart extends Entity {
        private final double surface, left, right;
        private final int dir;
        private final double speed;
        private double hold = 0.55;
        private double vy;
        private double spin;

        RollingHeart(double surface, double left, double right, int dir, double speed) {
            super(dir > 0 ? left + 18 : right - 18, surface - 17, 16, 16);
            this.surface = surface;
            this.left = left;
            this.right = right;
            this.dir = dir;
            this.speed = speed;
            if (surface >= Level.GROUND_Y) x = dir > 0 ? -20 : Screen.WIDTH + 20;
        }

        @Override
        void update(double dt, World world) {
            if (hold > 0) {
                hold -= dt;
                return;
            }
            harmful = true;
            x += dir * speed * dt;
            spin += dir * speed * dt / 16;
            if (x < left - 4 || x > right + 4) {
                vy += 1800 * dt;           // rolled off the end
                y += vy * dt;
            }
            if (x < -60 || x > Screen.WIDTH + 60 || y > Screen.HEIGHT + 40) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            if (hold > 0) {
                // A blinking arrow where it will come from.
                if ((int) (clock * 8) % 2 == 0) {
                    int ax = Math.max(16, Math.min(Screen.WIDTH - 16, cx));
                    Art.draw(g, "boss/goat-heart-arrow" + (dir < 0 ? "-left" : ""), ax, cy);
                }
                return;
            }
            // Rolling, in steps small enough that its edge moves at most a unit.
            int steps = Art.turnSteps(17), frame = Art.turnStep(spin, steps);
            Art.drawTurned(g, "boss/goat-heart", steps, frame, cx, cy);
        }
    }
}
