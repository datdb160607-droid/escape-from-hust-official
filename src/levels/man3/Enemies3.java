import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;

// Màn 3's physics monsters
final class Enemies3 {
    private Enemies3() {}

    private static final int OUTLINE = Enemies.OUTLINE;

    static double roofAt(double x) {
        return x >= 2000 && x < 10200 ? Level3Art.CEILING_Y : 30;
    }

    // "v⃗": flies in a straight line
    static final class VectorArrow extends Enemies.Enemy {
        private double dx, dy;
        private int bounces;

        VectorArrow(double x, double y, double angle) {
            super(x, y + 16, 22, 16, 5);
            dx = Math.cos(angle) * 260;
            dy = Math.sin(angle) * 260;
            awake = true;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            age += dt;
            x += dx * dt;
            y += dy * dt;
            double top = roofAt(x) + halfHeight, bottom = Level.GROUND_Y - halfHeight;
            double left = world.cameraX() + halfWidth, right = world.cameraX() + Screen.WIDTH - halfWidth;
            boolean bounced = false;
            if (y < top) { y = top; dy = Math.abs(dy); bounced = true; }
            if (y > bottom) { y = bottom; dy = -Math.abs(dy); bounced = true; }
            if (bounces < 4 && age > 1.2) {
                if (x < left) { x = left; dx = Math.abs(dx); bounced = true; }
                if (x > right) { x = right; dx = -Math.abs(dx); bounced = true; }
            }
            if (bounced) {
                bounces++;
                world.effect(Effect.Kind.SPARK_OFF, x, y);
            }
            if (x < world.cameraX() - 120 || x > world.cameraX() + Screen.WIDTH + 400 || age > 14) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            Graphics2D r = (Graphics2D) g.create();
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            r.rotate(Math.atan2(dy, dx), cx, cy);
            r.setColor(new Color(OUTLINE));
            r.fillRect(cx - 26, cy - 7, 36, 14);
            r.fillPolygon(new int[]{cx + 6, cx + 30, cx + 6}, new int[]{cy - 17, cy, cy + 17}, 3);
            r.setColor(new Color(flashing() ? 0xFFFFFF : 0x3FB8E8));
            r.fillRect(cx - 24, cy - 4, 32, 8);
            r.fillPolygon(new int[]{cx + 9, cx + 25, cx + 9}, new int[]{cy - 12, cy, cy + 12}, 3);
            r.dispose();
            Fonts.outlined(g, "v", Fonts.f24, cx, cy - 22, 0xFFFFFF, OUTLINE);
            g.setColor(Color.WHITE);
            g.fillRect(cx - 7, cy - 40, 14, 2);
            g.fillPolygon(new int[]{cx + 5, cx + 10, cx + 5}, new int[]{cy - 43, cy - 39, cy - 35}, 3);
        }
    }

    // An atom drifting towards the hero: electrons orbit a nucleus
    static final class Atom extends Enemies.Enemy {
        private final double baseY;
        private final List<Electron> electrons = new ArrayList<>();
        private final boolean pink;

        Atom(double x, double y, boolean pink) {
            super(x, y + 22, 22, 22, 14);
            this.baseY = y;
            this.pink = pink;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            if (electrons.isEmpty() && age == 0) {
                for (int i = 0; i < 3; i++) {
                    Electron e = new Electron(this, i * Math.PI * 2 / 3, pink && i == 0);
                    electrons.add(e);
                    world.addEntity(e);
                }
            }
            age += dt;
            double dx = world.hero().x - x;
            if (Math.abs(dx) > 140) x += Math.signum(dx) * 55 * dt;
            y = baseY + Math.sin(age * 1.6) * 30;
            for (Electron e : electrons) {
                double a = e.phase + age * 2.6;
                e.x = x + Math.cos(a) * 62;
                e.y = y + Math.sin(a) * 30;
            }
            if (x < world.cameraX() - 300) {
                dead = true;
                for (Electron e : electrons) e.dead = true;
            }
        }

        @Override
        void destroyed(World world) {
            world.effect(Effect.Kind.BOOM, x, y);
            for (Electron e : electrons) {
                if (e.dead) continue;
                e.dead = true;
                double ox = e.x - x, oy = e.y - y, len = Math.max(1, Math.hypot(ox, oy));
                world.addEntity(new Enemies.EnemyShot(e.x, e.y, ox / len * 300, oy / len * 300, e.parryable));
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(120, 200, 255, 110));
            g.drawOval(cx - 62, cy - 30, 124, 60);
            g.setColor(new Color(OUTLINE));
            g.fillOval(cx - 24, cy - 24, 48, 48);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0xE0533A));
            g.fillOval(cx - 21, cy - 21, 42, 42);
            g.setColor(new Color(0x3A7BE0));
            g.fillOval(cx - 2, cy - 16, 16, 16);
            g.fillOval(cx - 16, cy + 1, 16, 16);
            g.setColor(new Color(0xFFB0A0));
            g.fillRect(cx - 12, cy - 14, 5, 5);
            eyes(g, cx, cy, (int) Math.signum(Math.cos(age)));
        }
    }

    // One electron of an atom: hurts on touch, moved by its atom
    static final class Electron extends Entity {
        private final Atom atom;
        final double phase;

        Electron(Atom atom, double phase, boolean pink) {
            super(atom.x, atom.y, 10, 10);
            this.atom = atom;
            this.phase = phase;
            harmful = true;
            parryable = pink;
        }

        @Override
        void update(double dt, World world) {
            if (atom.dead && !dead) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(OUTLINE));
            g.fillOval(cx - 11, cy - 11, 22, 22);
            g.setColor(new Color(parryable ? 0xFF5FA8 : 0x7CE8FF));
            g.fillOval(cx - 9, cy - 9, 18, 18);
            Fonts.outlined(g, "e-", Fonts.f12, cx, cy + 1, 0xFFFFFF, OUTLINE);
        }
    }

    // A spring on a stand, "F = -kx"
    static final class SpringPuncher extends Enemies.Enemy {
        private static final double REACH = 230, WIND = 0.7, OUT = 0.12, HOLD = 0.25, BACK = 0.4, REST = 1.1;
        private double timer = 0.6, phase = -1;      // -1 idle, else seconds into the punch
        private int dir = -1, punches;
        private Pad pad;

        SpringPuncher(double x, double feetY) {
            super(x, feetY, 22, 30, 14);
        }

        double extension() {
            if (phase < WIND) return -Math.min(1, phase / WIND) * 18;         // squeezed
            double t = phase - WIND;
            if (t < OUT) return REACH * t / OUT;
            t -= OUT;
            if (t < HOLD) return REACH;
            t -= HOLD;
            return REACH * Math.max(0, 1 - t / BACK);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            applyGravity(dt, world);
            Hero h = world.hero();
            if (pad == null) {
                pad = new Pad(this);
                world.addEntity(pad);
            }
            if (phase < 0) {
                dir = toward(world);
                timer -= dt;
                if (timer <= 0 && Math.abs(h.x - x) < REACH + 140 && Math.abs(h.y - feet()) < 120) {
                    phase = 0;
                    punches++;
                    pad.parryable = punches % 3 == 0;
                    pad.spent = false;
                }
            } else {
                phase += dt;
                if (phase > WIND + OUT + HOLD + BACK) {
                    phase = -1;
                    timer = REST;
                }
            }
            double ext = phase < 0 ? 0 : extension();
            pad.x = x + dir * (34 + Math.max(0, ext));
            pad.y = y - 6;
            pad.harmful = ext > 20 && !pad.spent;
            if (x < world.cameraX() - 300) dead = true;
        }

        @Override
        void destroyed(World world) {
            super.destroyed(world);
            if (pad != null) pad.dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y), fy = (int) Math.round(feet());
            double ext = phase < 0 ? 0 : extension();
            if (phase >= 0 && phase < WIND) {
                g.setColor(new Color((int) (phase * 20) % 2 == 0 ? 0xFFE066 : 0xF08A24));
                for (int d = 40; d < REACH + 40; d += 20) g.fillRect(cx + dir * d - 3, cy - 9, 6, 6);
            }
            // Stand and body.
            g.setColor(new Color(OUTLINE));
            g.fillRect(cx - 24, fy - 8, 48, 8);
            g.fillRoundRect(cx - 22, cy - 26, 44, 52, 10, 10);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0x8A6BD6));
            g.fillRoundRect(cx - 20, cy - 24, 40, 48, 8, 8);
            Fonts.outlined(g, "k", Fonts.f24, cx, cy + 10, 0xFFFFFF, OUTLINE);
            eyes(g, cx, cy - 10, dir);
            // The coil out to the pad.
            int from = cx + dir * 20, to = (int) Math.round(pad == null ? from : pad.x - cameraX - dir * 12);
            int len = Math.abs(to - from), coils = 6;
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(4));
            g.setColor(new Color(0x9AA2AA));
            for (int i = 0; i < coils && len > 2; i++) {
                int x0 = from + dir * len * i / coils, x1 = from + dir * len * (i + 1) / coils;
                g.drawLine(x0, cy - 12, (x0 + x1) / 2, cy);
                g.drawLine((x0 + x1) / 2, cy, x1, cy - 12);
            }
            g.setStroke(old);
            if (ext < -2) Fonts.outlined(g, "!", Fonts.f24, cx, cy - 46, 0xFFE066, OUTLINE);
        }
    }

    // The spring's boxing pad
    static final class Pad extends Entity {
        private final SpringPuncher owner;
        boolean spent;

        Pad(SpringPuncher owner) {
            super(owner.x, owner.y, 16, 18);
            this.owner = owner;
        }

        @Override
        void update(double dt, World world) {
            if (owner.dead) dead = true;
        }

        @Override
        void parried(World world) {
            parryable = false;            // the pad stays on its spring, harmless till the next punch
            spent = true;
            harmful = false;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(OUTLINE));
            g.fillRoundRect(cx - 18, cy - 20, 36, 40, 12, 12);
            g.setColor(new Color(parryable ? 0xFF5FA8 : 0xE2402F));
            g.fillRoundRect(cx - 15, cy - 17, 30, 34, 10, 10);
            g.setColor(new Color(255, 255, 255, 120));
            g.fillRect(cx - 9, cy - 12, 6, 10);
        }
    }

    // A prism: aims a beam of light at the hero's side and splits it in three
    static final class Prism extends Enemies.Enemy {
        private static final double AIM = 1.0, BURN = 0.35, REST = 2.2;
        private static final int[] COLORS = {0xFF4A5A, 0x5CFF7A, 0x9A6BFF};
        private double timer = 1.0, phase = -1;
        private final List<double[]> rays = new ArrayList<>();      // polyline points per ray
        private final List<Entity> burning = new ArrayList<>();

        Prism(double x, double feetY) {
            super(x, feetY, 26, 28, 16);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            applyGravity(dt, world);
            if (phase < 0) {
                timer -= dt;
                double cam = world.cameraX();
                boolean onScreen = x > cam + 20 && x < cam + Screen.WIDTH - 20;
                if (timer <= 0 && onScreen && Math.abs(world.hero().x - x) < 620) {
                    phase = 0;
                    aim(world);
                }
                return;
            }
            double before = phase;
            phase += dt;
            if (before < AIM && phase >= AIM) {
                // Light the rays: a chain of small burning boxes along each.
                for (double[] ray : rays) {
                    for (int i = 0; i + 3 < ray.length; i += 2) {
                        double x0 = ray[i], y0 = ray[i + 1], x1 = ray[i + 2], y1 = ray[i + 3];
                        double len = Math.hypot(x1 - x0, y1 - y0);
                        for (double d = 0; d < len; d += 16) {
                            Entity bit = new LightBit(x0 + (x1 - x0) * d / len, y0 + (y1 - y0) * d / len);
                            burning.add(bit);
                            world.addEntity(bit);
                        }
                    }
                }
            }
            if (phase >= AIM + BURN) {
                for (Entity b : burning) b.dead = true;
                burning.clear();
                rays.clear();
                phase = -1;
                timer = REST;
            }
        }

        private void aim(World world) {
            rays.clear();
            Hero h = world.hero();
            double ox = x, oy = y - 6;
            double base = Math.atan2(h.bodyCenterY() - oy, h.x - ox);
            for (int i = -1; i <= 1; i++) {
                double a = base + i * 0.17;
                rays.add(trace(ox, oy, Math.cos(a), Math.sin(a), world));
            }
        }

        private static double[] trace(double x, double y, double dx, double dy, World world) {
            List<Double> pts = new ArrayList<>();
            pts.add(x);
            pts.add(y);
            double left = 820;
            for (int bounce = 0; bounce < 4 && left > 0; bounce++) {
                double top = roofAt(x), bottom = Level.GROUND_Y;
                double t = left;
                if (dy > 1e-6) t = Math.min(t, (bottom - y) / dy);
                if (dy < -1e-6) t = Math.min(t, (top - y) / dy);
                t = Math.max(0, t);
                x += dx * t;
                y += dy * t;
                left -= t;
                pts.add(x);
                pts.add(y);
                dy = -dy;
            }
            double[] out = new double[pts.size()];
            for (int i = 0; i < out.length; i++) out[i] = pts.get(i);
            return out;
        }

        @Override
        void destroyed(World world) {
            super.destroyed(world);
            for (Entity b : burning) b.dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            if (phase >= 0) {
                boolean burn = phase >= AIM;
                Stroke old = g.getStroke();
                for (int r = 0; r < rays.size(); r++) {
                    double[] ray = rays.get(r);
                    int c = COLORS[r % COLORS.length];
                    for (int pass = 0; pass < (burn ? 2 : 1); pass++) {
                        g.setStroke(new BasicStroke(burn ? (pass == 0 ? 14 : 5) : 2));
                        g.setColor(burn ? (pass == 0 ? new Color((c >> 16) & 255, (c >> 8) & 255, c & 255, 120) : Color.WHITE)
                            : new Color((c >> 16) & 255, (c >> 8) & 255, c & 255, (int) (phase * 10) % 2 == 0 ? 200 : 90));
                        for (int i = 0; i + 3 < ray.length; i += 2) {
                            g.drawLine((int) (ray[i] - cameraX), (int) ray[i + 1], (int) (ray[i + 2] - cameraX), (int) ray[i + 3]);
                        }
                    }
                }
                g.setStroke(old);
            }
            int fy = (int) Math.round(feet());
            g.setColor(new Color(OUTLINE));
            g.fillPolygon(new int[]{cx - 30, cx + 30, cx}, new int[]{fy, fy, fy - 60}, 3);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0xBFE8F6));
            g.fillPolygon(new int[]{cx - 24, cx + 24, cx}, new int[]{fy - 3, fy - 3, fy - 52}, 3);
            g.setColor(new Color(0x8FC8E0));
            g.fillPolygon(new int[]{cx, cx + 24, cx}, new int[]{fy - 52, fy - 3, fy - 3}, 3);
            // A little rainbow out of its side.
            for (int i = 0; i < 3; i++) {
                g.setColor(new Color(COLORS[i]));
                g.fillRect(cx + 8 + i * 2, fy - 30 + i * 6, 14, 3);
            }
            eyes(g, cx - 2, fy - 22, 0);
        }
    }

    // One burning piece of a prism's ray (drawn by the prism)
    static final class LightBit extends Entity {
        LightBit(double x, double y) {
            super(x, y, 5, 5);
            harmful = true;
        }

        @Override
        void update(double dt, World world) {}

        @Override
        void render(Graphics2D g, double cameraX, double clock) {}
    }

    // An ammeter: the needle climbs as the current builds
    static final class Ammeter extends Enemies.Enemy {
        private static final double CHARGE = 2.0;
        private double charge;
        private int pulses;

        Ammeter(double x, double feetY) {
            super(x, feetY, 30, 30, 14);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            applyGravity(dt, world);
            charge += dt;
            if (charge >= CHARGE) {
                charge = 0;
                pulses++;
                boolean pink = pulses % 3 == 0;
                world.addEntity(new Pulse(x - 30, feet(), -1, pink));
                world.addEntity(new Pulse(x + 30, feet(), 1, false));
                world.effect(Effect.Kind.SPARK_OFF, x, feet() - 10);
            }
            if (x < world.cameraX() - 300) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(OUTLINE));
            g.fillRoundRect(cx - 32, cy - 32, 64, 64, 10, 10);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0xF3C309));
            g.fillRoundRect(cx - 29, cy - 29, 58, 58, 8, 8);
            g.setColor(new Color(0xFFF6D8));
            g.fillArc(cx - 24, cy - 22, 48, 44, 0, 180);
            g.setColor(new Color(OUTLINE));
            for (int i = 0; i <= 4; i++) {
                double a = Math.PI - i * Math.PI / 4;
                g.drawLine(cx + (int) (Math.cos(a) * 18), cy - (int) (Math.sin(a) * 18), cx + (int) (Math.cos(a) * 22), cy - (int) (Math.sin(a) * 22));
            }
            double k = charge / CHARGE, a = Math.PI * (1 - k);
            g.setColor(new Color(k > 0.8 ? 0xE2402F : OUTLINE));
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(3));
            g.drawLine(cx, cy, cx + (int) (Math.cos(a) * 20), cy - (int) (Math.sin(a) * 20));
            g.setStroke(old);
            Fonts.outlined(g, "A", Fonts.f24, cx, cy + 16, 0xFFFFFF, OUTLINE);
            if (k > 0.8 && (int) (clock * 16) % 2 == 0) {
                g.setColor(new Color(0xFFF27A));
                g.drawLine(cx - 34, cy - 34, cx - 44, cy - 46);
                g.drawLine(cx + 34, cy - 34, cx + 44, cy - 46);
            }
        }
    }

    // A pulse of current running along the floor
    static final class Pulse extends Entity {
        private final int dir;
        private double travelled;

        Pulse(double x, double feetY, int dir, boolean pink) {
            super(x, feetY - 14, 14, 14);
            this.dir = dir;
            harmful = true;
            erasable = true;
            parryable = pink;
        }

        @Override
        void update(double dt, World world) {
            double step = 330 * dt;
            x += dir * step;
            travelled += step;
            if (travelled > 700 || !world.level().groundUnder(x) && y > Level.GROUND_Y - 40) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), base = (int) Math.round(y + halfHeight);
            int c = parryable ? 0xFF5FA8 : 0xFFF27A;
            g.setColor(new Color(c));
            int[] xs = new int[7], ys = new int[7];
            for (int i = 0; i < 7; i++) {
                xs[i] = cx - 18 + i * 6;
                ys[i] = base - 4 - ((i + (int) (clock * 20)) % 2 == 0 ? 22 : 6);
            }
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(4));
            g.drawPolyline(xs, ys, 7);
            g.setStroke(old);
            g.setColor(new Color(c & 0xFFFFFF | 0x40000000, true));
            g.fillOval(cx - 22, base - 30, 44, 30);
        }
    }
}
