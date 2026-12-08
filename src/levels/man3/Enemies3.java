import java.awt.Graphics2D;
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
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            // Pointing along its flight, in steps small enough that its tip moves at most a unit.
            int steps = Art.turnSteps(30), frame = Art.turnStep(Math.atan2(dy, dx), steps);
            boolean flash = flashing();
            Art.drawTurned(g, "enemy/vector" + (flash ? "-flash" : ""), steps, frame, cx, cy);
            Art.draw(g, "enemy/vector-label", cx, cy);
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
            boolean flash = flashing();
            Art.draw(g, "enemy/atom" + (flash ? "-flash" : ""), cx, cy);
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
            Art.draw(g, "enemy/electron" + (parryable ? "-pink" : ""), cx, cy);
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
                int c = (int) (phase * 20) % 2 == 0 ? 0xFFFFE066 : 0xFFF08A24;
                for (int d = 40; d < REACH + 40; d += 20) Art.fill(g, c, cx + dir * d - 3, cy - 9, 6, 6);
            }
            // Stand and body.
            boolean flash = flashing();
            Art.draw(g, "enemy/spring" + (flash ? "-flash" : ""), cx, cy);
            eyes(g, cx, cy - 10, dir);
            // The coil out to the pad: one picture per length.
            int from = cx + dir * 20, to = (int) Math.round(pad == null ? from : pad.x - cameraX - dir * 12);
            int len = Math.abs(to - from);
            if (len > 2) {
                int w = len + 8;
                Art.draw(g, "enemy/spring-coil-" + len + (dir < 0 ? "-left" : ""), from, cy);
            }
            if (ext < -2) Art.draw(g, "enemy/spring-warning", cx, cy - 46);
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
            Art.draw(g, "enemy/spring-pad" + (parryable ? "-pink" : ""), cx, cy);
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
                for (int r = 0; r < rays.size(); r++) {
                    double[] ray = rays.get(r);
                    int c = COLORS[r % COLORS.length];
                    for (int pass = 0; pass < (burn ? 2 : 1); pass++) {
                        int thick = burn ? (pass == 0 ? 14 : 5) : 2;
                        int argb = burn ? (pass == 0 ? 0x78000000 | c : 0xFFFFFFFF)
                            : ((int) (phase * 10) % 2 == 0 ? 0xC8000000 : 0x5A000000) | c;
                        for (int i = 0; i + 3 < ray.length; i += 2) {
                            Art.line(g, argb, (int) (ray[i] - cameraX), (int) ray[i + 1], (int) (ray[i + 2] - cameraX), (int) ray[i + 3], thick);
                        }
                    }
                }
            }
            int fy = (int) Math.round(feet());
            boolean flash = flashing();
            Art.draw(g, "enemy/prism" + (flash ? "-flash" : ""), cx, fy);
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
            // The needle in steps small enough that its tip moves at most a unit.
            int steps = Art.turnSteps(20) / 2;
            int step = (int) Math.min(steps, charge / CHARGE * steps);
            double k = step / (double) steps, a = Math.PI * (1 - k);
            boolean flash = flashing();
            Art.drawTurned(g, "enemy/ammeter" + (flash ? "-flash" : ""), steps + 1, step, cx, cy);
            if (k > 0.8 && (int) (clock * 16) % 2 == 0) {
                Art.draw(g, "enemy/ammeter-sparks", cx, cy);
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
            int beat = (int) (clock * 20) % 2;
            Art.draw(g, "enemy/pulse-" + beat + (parryable ? "-pink" : ""), cx, base);
        }
    }
}
