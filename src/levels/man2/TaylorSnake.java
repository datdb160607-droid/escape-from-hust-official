import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;

// Mini-boss "Chuỗi Taylor"
final class TaylorSnake extends Entity {
    private static final String[] TERMS = {"1", "+x", "+x²/2", "+x³/6", "+…"};
    private static final double TERM_HEALTH = 45, SPACING = 58, HEAD_HEALTH = 90, STOMP = 40;
    private static final double AIM = 0.85, DASH_SPEED = 640, BACK_SPEED = 420;

    private enum Lunge { NONE, AIM, DASH, BACK }

    private final double arenaLeft;
    private final List<Segment> segments = new ArrayList<>();
    private final List<double[]> trail = new ArrayList<>();     // head positions, newest last
    private Segment head;
    private boolean started, finished, bare;
    private double s;                 // distance travelled along the loop
    private double fireTimer = 2.7, lungeTimer = 5.0, stompGrace;
    private int shots;
    private double grace;             // a moment to see it before it can hurt
    private Lunge lunge = Lunge.NONE;
    private double lungeT, targetX, targetY, headX, headY;

    TaylorSnake(double arenaLeft) {
        super(arenaLeft + Screen.WIDTH / 2.0, -500, 0, 0);
        boss = true;
        this.arenaLeft = arenaLeft;
    }

    // The loop: bottom run along the track, a half circle up the right, top run, half circle down the left.
    private double loopLength() {
        double run = Screen.WIDTH - 260, r = (Level.GROUND_Y - 40 - 228) / 2.0;
        return 2 * run + 2 * Math.PI * r;
    }

    private double[] pointAt(double d) {
        double run = Screen.WIDTH - 260, r = (Level.GROUND_Y - 40 - 228) / 2.0;
        double left = arenaLeft + 130, right = left + run, bottom = Level.GROUND_Y - 40, top = 228, mid = (bottom + top) / 2;
        double total = loopLength();
        d = ((d % total) + total) % total;
        if (d < run) return new double[]{left + d, bottom};
        d -= run;
        if (d < Math.PI * r) {
            double a = Math.PI / 2 - d / r;
            return new double[]{right + Math.cos(a) * r, mid + Math.sin(a) * r};
        }
        d -= Math.PI * r;
        if (d < run) return new double[]{right - d, top};
        d -= run;
        double a = -Math.PI / 2 - d / r;
        return new double[]{left + Math.cos(a) * r, mid + Math.sin(a) * r};
    }

    @Override
    void update(double dt, World world) {
        if (finished) return;
        if (!started) {
            double hx = world.hero().x;
            if (hx < arenaLeft + 40 || hx > arenaLeft + Screen.WIDTH) return;
            started = true;
            world.lockCamera(arenaLeft);
            world.announce("Chuỗi Taylor! Chỉ bắn được đốt cuối (màu vàng)");
            world.playMusic(Audio.Song.BOSS);
            head = new Segment(this, "e^x", true);
            segments.add(head);
            world.addEntity(head);
            for (String term : TERMS) {
                Segment seg = new Segment(this, term, false);
                segments.add(seg);
                world.addEntity(seg);
            }
            // Start on the far side, heading away from where the hero walks in.
            double run = Screen.WIDTH - 260;
            s = run + Math.PI * (Level.GROUND_Y - 40 - 228) / 2.0 + run * 0.25;
            for (double d = (TERMS.length + 2) * SPACING; d >= 0; d -= 4) trail.add(pointAt(s - d));
            double[] p = pointAt(s);
            headX = p[0];
            headY = p[1];
            grace = 1.2;
        }
        // Terms that break off fly at the hero.
        for (Segment seg : segments) {
            if (seg.dead && seg != head && !seg.thrown) {
                seg.thrown = true;
                world.addEntity(new TermShard(seg.x, seg.y, seg.label, world.hero()));
            }
        }
        segments.removeIf(seg -> seg.dead && seg != head);
        int lost = TERMS.length - (segments.size() - 1);
        if (head.dead) {
            finished = true;
            dead = true;
            for (Segment seg : segments) seg.dead = true;
            world.unlockCamera();
            world.gainCards(2);
            world.playMusic(world.level().music);
            world.positivePoint(Math.max(arenaLeft + 80, Math.min(arenaLeft + Screen.WIDTH - 80, head.x)));
            world.effect(Effect.Kind.BIG_BOOM, head.x, head.y);
            return;
        }
        if (grace > 0) {
            grace -= dt;
            for (Segment seg : segments) seg.harmful = grace <= 0;
        }
        if (segments.size() == 1 && !bare) {
            bare = true;
            head.label = "O(x^n)";
            head.health = HEAD_HEALTH;
            world.announce("Bắn nốt hoặc giẫm lên đầu O(x^n)!");
        }
        // Only the last term (or the bare head) can be hurt; shots spark off the rest.
        Segment tail = target();
        for (Segment seg : segments) seg.specialOnly = seg != (tail != null ? tail : head);
        stomp(dt, world);

        double speed = bare ? 190 : 150 + lost * 38;
        moveHead(dt, speed, lost, world);
        trail.add(new double[]{headX, headY});
        if (trail.size() > 600) trail.remove(0);
        // Each part sits a fixed distance behind the head along the path it took.
        for (int i = 0; i < segments.size(); i++) {
            double[] p = behind(i * SPACING);
            segments.get(i).x = p[0];
            segments.get(i).y = p[1];
        }
        shoot(dt, lost, world);
    }

    private void stomp(double dt, World world) {
        stompGrace = Math.max(0, stompGrace - dt);
        if (grace <= 0 && stompGrace == 0) head.harmful = true;
        Hero h = world.hero();
        boolean above = Math.abs(h.x - head.x) < head.halfWidth + Hero.HALF_WIDTH
            && h.y >= head.y - head.halfHeight - 22 && h.y <= head.y - 4;
        if (bare && above && h.gravity() > 0 && h.verticalSpeed() > 0 && stompGrace == 0 && grace <= 0) {
            head.damage(STOMP, world);
            h.launch(760);
            head.harmful = false;
            stompGrace = 0.35;
            world.effect(Effect.Kind.PARRY, head.x, head.y - head.halfHeight);
        }
    }

    private void moveHead(double dt, double speed, int lost, World world) {
        Hero h = world.hero();
        switch (lunge) {
            case NONE -> {
                s += speed * dt;
                double[] p = pointAt(s);
                headX = p[0];
                headY = p[1];
                lungeTimer -= dt;
                if (lungeTimer <= 0 && grace <= 0) {
                    lunge = Lunge.AIM;
                    lungeT = 0;
                }
            }
            case AIM -> {
                // "Hội tụ": coils, marks a straight line to the hero, then strikes along it.
                lungeT += dt;
                s += speed * 0.25 * dt;
                double[] p = pointAt(s);
                headX = p[0];
                headY = p[1];
                if (lungeT < AIM * 0.6) {
                    targetX = Math.max(arenaLeft + 40, Math.min(arenaLeft + Screen.WIDTH - 40, h.x));
                    targetY = Math.max(228, Math.min(Level.GROUND_Y - 40, h.bodyCenterY()));
                }
                if (lungeT >= AIM) {
                    lunge = Lunge.DASH;
                    world.effect(Effect.Kind.SPARK_OFF, headX, headY);
                }
            }
            case DASH -> {
                if (stepTowards(targetX, targetY, DASH_SPEED * dt)) lunge = Lunge.BACK;
            }
            default -> {
                double[] p = pointAt(s);
                if (stepTowards(p[0], p[1], BACK_SPEED * dt)) {
                    lunge = Lunge.NONE;
                    lungeTimer = bare ? 3.2 : Math.max(3.0, 6.0 - lost * 0.6);
                }
            }
        }
    }

    private boolean stepTowards(double tx, double ty, double step) {
        double dx = tx - headX, dy = ty - headY, d = Math.hypot(dx, dy);
        if (d <= step) {
            headX = tx;
            headY = ty;
            return true;
        }
        headX += dx / d * step;
        headY += dy / d * step;
        return false;
    }

    private double[] behind(double distance) {
        double left = distance;
        for (int i = trail.size() - 1; i > 0; i--) {
            double[] a = trail.get(i), b = trail.get(i - 1);
            double d = Math.hypot(a[0] - b[0], a[1] - b[1]);
            if (d >= left && d > 0) return new double[]{a[0] + (b[0] - a[0]) * left / d, a[1] + (b[1] - a[1]) * left / d};
            left -= d;
        }
        return trail.get(0);
    }

    private void shoot(double dt, int lost, World world) {
        if (lunge != Lunge.NONE) return;
        fireTimer -= dt;
        if (fireTimer > 0) return;
        double dx = world.hero().x - head.x, dy = world.hero().bodyCenterY() - head.y;
        double base = Math.atan2(dy, dx);
        int count = lost >= 3 ? 3 : 1;
        for (int i = 0; i < count; i++) {
            double a = base + (i - (count - 1) / 2.0) * 0.28;
            world.addEntity(new Enemies.EnemyShot(head.x, head.y, Math.cos(a) * 260, Math.sin(a) * 260, ++shots % 3 == 0));
        }
        fireTimer = bare ? 1.6 : 2.7 - lost * 0.25;
    }

    private Segment target() {
        return segments.size() > 1 ? segments.get(segments.size() - 1) : null;
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        if (lunge == Lunge.AIM) {
            // The line it is about to strike along.
            boolean blink = (int) (lungeT * 12) % 2 == 0;
            g.setColor(new Color(blink ? 0xFFE066 : 0xF08A24));
            double dx = targetX - headX, dy = targetY - headY, d = Math.max(1, Math.hypot(dx, dy));
            for (double k = 40; k < d; k += 24) g.fillRect((int) (headX + dx / d * k - cameraX) - 3, (int) (headY + dy / d * k) - 3, 6, 6);
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(3));
            g.drawOval((int) (targetX - cameraX) - 26, (int) targetY - 26, 52, 52);
            g.setStroke(old);
            Fonts.outlined(g, "lim → x", Fonts.f12, headX - cameraX, headY - 50, 0xFFE066, Enemies.OUTLINE);
        }
        if (bare && head != null) {
            int w = 120, x0 = (int) (head.x - cameraX) - w / 2, y0 = (int) head.y - 62;
            g.setColor(new Color(Enemies.OUTLINE));
            g.fillRect(x0 - 2, y0 - 2, w + 4, 9);
            g.setColor(new Color(0xE2402F));
            g.fillRect(x0, y0, (int) (w * Math.max(0, head.health) / HEAD_HEALTH), 5);
            if ((int) (clock * 3) % 2 == 0) Fonts.outlined(g, "↓ giẫm!", Fonts.f12, head.x - cameraX, y0 - 14, 0xFFE066, Enemies.OUTLINE);
        }
    }

    // One term of the series (or the head)
    static final class Segment extends Entity {
        private final TaylorSnake snake;
        private final boolean isHead;
        String label;
        boolean thrown;

        Segment(TaylorSnake snake, String label, boolean isHead) {
            super(snake.x, -200, isHead ? 34 : 28, isHead ? 30 : 26);
            bossPart = true;
            this.snake = snake;
            this.label = label;
            this.isHead = isHead;
            harmful = true;
            shootable = true;
            health = isHead ? 1e9 : TERM_HEALTH;
        }

        @Override
        void damage(double amount, World world) {
            Segment last = snake.target();
            boolean hittable = last == null ? isHead : last == this;
            if (hittable) super.damage(amount, world);
            else world.effect(Effect.Kind.SPARK_OFF, x, y);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            boolean target = snake.target() == this || isHead && snake.bare;
            int r = isHead ? 32 : 27;
            int body = isHead ? (snake.bare ? 0xE0533A : 0x2F9E6A) : target ? 0xF2C230 : 0x4CB884;
            g.setColor(new Color(Enemies.OUTLINE));
            g.fillOval(cx - r - 2, cy - r - 2, 2 * r + 4, 2 * r + 4);
            g.setColor(new Color(flashing() ? 0xFFFFFF : body));
            g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            g.setColor(new Color(0xFFFFFF & CampusArt.lerp(body, 0xFFFFFF, 0.35)));
            g.fillOval(cx - r / 2, cy - r + 4, r / 2, r / 3);
            Fonts.outlined(g, label, label.length() <= 3 ? Fonts.f24 : Fonts.f12,
                cx, cy + (isHead ? 8 : 0), 0xFFFFFF, Enemies.OUTLINE);
            if (isHead) {
                g.setColor(Color.WHITE);
                g.fillRect(cx - 14, cy - 18, 9, 9);
                g.fillRect(cx + 5, cy - 18, 9, 9);
                g.setColor(new Color(Enemies.OUTLINE));
                g.fillRect(cx - 11, cy - 15, 4, 4);
                g.fillRect(cx + 8, cy - 15, 4, 4);
                if ((int) (clock * 3) % 2 == 0) {
                    g.setColor(new Color(0xE03A4A));
                    g.fillRect(cx - 2, cy + r - 2, 4, 10);
                    g.fillRect(cx - 6, cy + r + 6, 4, 4);
                    g.fillRect(cx + 2, cy + r + 6, 4, 4);
                }
            }
            if (target && (int) (clock * 6) % 2 == 0) {
                g.setColor(new Color(255, 255, 255, 120));
                g.drawOval(cx - r - 6, cy - r - 6, 2 * r + 12, 2 * r + 12);
            }
        }
    }

    // A term knocked off the series: flies at the hero, then hops after her until shot
    static final class TermShard extends Entity {
        private final String label;
        private double vx, vy, life = 7, spin;
        private int hops;

        TermShard(double x, double y, String label, Hero hero) {
            super(x, y, 16, 14);
            this.label = label;
            double flight = 0.8;
            vx = Math.max(-420, Math.min(420, (hero.x - x) / flight));
            vy = (hero.bodyCenterY() - y) / flight - 1500 * flight / 2;
            harmful = true;
            shootable = true;
            health = 6;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            life -= dt;
            vy += 1500 * dt;
            x += vx * dt;
            y += vy * dt;
            spin += vx * dt / 30;
            double floor = Level.GROUND_Y - halfHeight;
            if (y >= floor && vy > 0) {
                y = floor;
                if (hops++ < 3) {
                    vy = -560;
                    vx = (world.hero().x < x ? -1 : 1) * 170;
                } else {
                    vy = 0;
                    vx = 0;
                }
            }
            double l = world.cameraX() + 20, r = world.cameraX() + Screen.WIDTH - 20;
            if (x < l || x > r) { x = Math.max(l, Math.min(r, x)); vx = -vx; }
            if (life <= 0) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            if (life < 1 && (int) (clock * 12) % 2 == 0) return;
            Graphics2D r = (Graphics2D) g.create();
            r.rotate(Math.sin(spin) * 0.4, cx, cy);
            r.setColor(new Color(Enemies.OUTLINE));
            r.fillRoundRect(cx - 22, cy - 16, 44, 32, 10, 10);
            r.setColor(new Color(flashing() ? 0xFFFFFF : 0x4CB884));
            r.fillRoundRect(cx - 20, cy - 14, 40, 28, 8, 8);
            Fonts.outlined(r, label, label.length() <= 2 ? Fonts.f24 : Fonts.f12, cx, cy, 0xFFFFFF, Enemies.OUTLINE);
            r.dispose();
        }
    }
}
