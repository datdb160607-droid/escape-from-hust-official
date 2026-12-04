import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;

// Màn 2's calculus monsters: lim →, ε swarms, parabola hoppers, dy/dx drones and 0/0
final class Enemies2 {
    private Enemies2() {}

    private static final int OUTLINE = Enemies.OUTLINE;

    // "lim →": spots you, shakes for a moment, then charges at where you stood
    static final class LimRunner extends Enemies.Enemy {
        private static final double SIGHT = 430, WARN = 0.45, SPEED = 620, REST = 1.3;
        private double state = -1;           // <0 idle, [0, WARN) winding up, then charging
        private double targetX;
        private int dir = -1;
        private double rest;

        LimRunner(double x, double feetY) {
            super(x, feetY, 26, 24, 9);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            rest = Math.max(0, rest - dt);
            Hero h = world.hero();
            if (state < 0) {
                dir = toward(world);
                boolean sameLevel = Math.abs(h.y - feet()) < 60;
                if (rest == 0 && sameLevel && Math.abs(h.x - x) < SIGHT) {
                    state = 0;
                    targetX = h.x - dir * 46;          // brakes just short of the hero
                }
            } else if (state < WARN) {
                state += dt;
            } else {
                double left = targetX - x;
                double step = Math.min(Math.abs(left), SPEED * dt * Math.min(1, Math.abs(left) / 60 + 0.25));
                if (blocked(world, dir) || atLedge(dir)) step = 0;
                x += Math.signum(left) * step;
                if (Math.abs(left) < 2 || step == 0) {
                    state = -1;
                    rest = REST;
                }
            }
            applyGravity(dt, world);
            if (x < world.cameraX() - 300) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            double shake = state >= 0 && state < WARN ? Math.sin(clock * 70) * 2 : 0;
            int cx = (int) Math.round(x - cameraX + shake), cy = (int) Math.round(y);
            g.setColor(new Color(OUTLINE));
            g.fillRoundRect(cx - 28, cy - 24, 56, 48, 10, 10);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0xE07A3A));
            g.fillRoundRect(cx - 26, cy - 22, 52, 44, 8, 8);
            Fonts.outlined(g, "lim", Fonts.f24, cx, cy - 6, 0xFFFFFF, OUTLINE);
            // The arrow it is named after, pointing where it will go.
            g.setColor(new Color(0xFFF2C8));
            int ay = cy + 12;
            g.fillRect(cx - 14, ay - 2, 28, 4);
            g.fillPolygon(new int[]{cx + dir * 20, cx + dir * 10, cx + dir * 10}, new int[]{ay, ay - 7, ay + 7}, 3);
            eyes(g, cx, cy - 32, dir);
            if (state >= 0 && state < WARN && (int) (clock * 12) % 2 == 0) {
                g.setColor(new Color(255, 80, 60, 150));
                g.fillRect((int) Math.min(x, targetX) - (int) cameraX, (int) feet() - 3,
                    (int) Math.abs(targetX - x), 3);
            }
            drawFlash(g, cameraX);
        }
    }

    // A tiny ε: one hit kills it, but they come in a weaving flock that homes in slowly
    static final class Epsilon extends Enemies.Enemy {
        private final double baseY, phase;

        Epsilon(double x, double y, double phase) {
            super(x, y + 12, 12, 12, 1);
            this.baseY = y;
            this.phase = phase;
            awake = true;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            age += dt;
            double dx = world.hero().x - x;
            x += Math.max(-230, Math.min(-120, dx * 0.4)) * dt;
            double targetY = baseY + (world.hero().bodyCenterY() - baseY) * Math.min(1, age * 0.25);
            y = targetY + Math.sin(age * 5 + phase) * 26;
            if (x < world.cameraX() - 80) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            Fonts.outlined(g, "ε", Fonts.f36, cx, cy, flashing() ? 0xFFFFFF : 0x7CE8FF, OUTLINE);
            g.setColor(Color.WHITE);
            g.fillRect(cx - 2, cy - 4, 3, 3);
        }
    }

    // A "∪" that leaps along a parabola towards you
    static final class ParabolaHopper extends Enemies.Enemy {
        private static final double GRAVITY = 2400, AIR = 0.9, AIM = 0.65;
        private double aim = -1;
        private double landX;

        ParabolaHopper(double x, double feetY) {
            super(x, feetY, 24, 22, 8);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            if (grounded) {
                if (aim < 0) {
                    aim = 0;
                    landX = x + Math.max(-280, Math.min(280, world.hero().x - x));
                } else {
                    aim += dt;
                    if (aim >= AIM) {
                        vx = (landX - x) / AIR;
                        vy = -GRAVITY * AIR / 2;
                        grounded = false;
                        standingOn = null;
                        aim = -1;
                    }
                }
            } else {
                x += vx * dt;
            }
            applyGravity(dt, world);
            if (x < world.cameraX() - 300) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            if (grounded && aim >= 0) {
                // The arc it is about to follow, and where it lands.
                g.setColor(new Color(150, 255, 170, 160));
                double vx0 = (landX - x) / AIR, vy0 = -GRAVITY * AIR / 2;
                for (int i = 1; i < 18; i++) {
                    double t = AIR * i / 18;
                    int px = (int) (x + vx0 * t - cameraX), py = (int) (feet() - 14 + vy0 * t + GRAVITY * t * t / 2);
                    g.fillRect(px - 2, py - 2, 4, 4);
                }
                g.setColor(new Color(255, 80, 60, 180));
                g.drawOval((int) (landX - cameraX) - 22, (int) feet() - 5, 44, 10);
            }
            int squash = grounded && aim > AIM * 0.6 ? 4 : 0;
            Stroke old = g.getStroke();
            for (int pass = 0; pass < 2; pass++) {
                g.setStroke(new BasicStroke(pass == 0 ? 15 : 9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(pass == 0 ? OUTLINE : flashing() ? 0xFFFFFF : 0x5CCB7A));
                g.drawArc(cx - 20, cy - 34 + squash, 40, 44 - squash, 180, 180);
            }
            g.setStroke(old);
            eyes(g, cx, cy - 2 + squash, (int) Math.signum(vx));
        }
    }

    // "dy/dx": glides along a sine path; every couple of seconds it shows the tangent to its path at that point as a dotted line, then fires a burst along it
    static final class DerivativeDrone extends Enemies.Enemy {
        private final double anchorX, anchorY;
        private double cycle = 1.2;
        private double aimDx, aimDy;
        private boolean aiming;

        DerivativeDrone(double x, double y) {
            super(x, y + 20, 26, 20, 10);
            anchorX = x;
            anchorY = y;
        }

        private double slope(double t) {
            // Path: x = anchor + 120 sin(0.6t), y = anchor + 40 sin(1.2t). Tangent from the derivatives.
            double dx = 120 * 0.6 * Math.cos(0.6 * t), dy = 40 * 1.2 * Math.cos(1.2 * t);
            return Math.atan2(dy, dx);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            x = anchorX + 120 * Math.sin(0.6 * age);
            y = anchorY + 40 * Math.sin(1.2 * age);
            cycle -= dt;
            if (!aiming && cycle <= 0.6) {
                aiming = true;
                double a = slope(age);
                int side = world.hero().x < x ? -1 : 1;
                // Along the tangent, pointing to the hero's side.
                double tx = Math.cos(a), ty = Math.sin(a);
                if (tx * side < 0) { tx = -tx; ty = -ty; }
                if (Math.abs(tx) < 0.3) { tx = 0.3 * side; double len = Math.hypot(tx, ty); tx /= len; ty /= len; }
                aimDx = tx;
                aimDy = ty;
            }
            if (cycle <= 0) {
                for (int i = 0; i < 3; i++) {
                    double d = 30 + i * 26;
                    world.addEntity(new Enemies.EnemyShot(x + aimDx * d, y + aimDy * d, aimDx * 420, aimDy * 420, i == 2 && age % 2 < 1));
                }
                aiming = false;
                cycle = 2.4;
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            if (aiming) {
                g.setColor(new Color(255, 230, 120, 170));
                for (int i = 2; i < 30; i++) {
                    if (i % 2 == 0) g.fillRect((int) (cx + aimDx * i * 14) - 2, (int) (cy + aimDy * i * 14) - 2, 4, 4);
                }
            }
            g.setColor(new Color(OUTLINE));
            g.fillRoundRect(cx - 28, cy - 20, 56, 40, 12, 12);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0x6F5BD6));
            g.fillRoundRect(cx - 26, cy - 18, 52, 36, 10, 10);
            Fonts.outlined(g, "dy", Fonts.f12, cx, cy - 8, 0xFFFFFF, OUTLINE);
            g.setColor(Color.WHITE);
            g.fillRect(cx - 10, cy - 1, 20, 2);
            Fonts.outlined(g, "dx", Fonts.f12, cx, cy + 9, 0xFFFFFF, OUTLINE);
            // Little propeller.
            int spin = (int) (clock * 20) % 2;
            g.setColor(new Color(0xB5A8F2));
            g.fillRect(cx - (spin == 0 ? 18 : 6), cy - 26, spin == 0 ? 36 : 12, 3);
            g.fillRect(cx - 1, cy - 24, 2, 5);
        }
    }

    // "0/0", the indeterminate form
    static final class Indeterminate extends Enemies.Enemy {
        private int dir = -1;

        Indeterminate(double x, double feetY, boolean pink) {
            super(x, feetY, 20, 36, 10);
            parryable = pink;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            if (grounded && (blocked(world, dir) || atLedge(dir))) dir = -dir;
            if (grounded && Math.abs(world.hero().x - x) < 260 && Math.abs(world.hero().y - feet()) < 50) dir = toward(world);
            x += dir * 85 * dt;
            applyGravity(dt, world);
            if (x < world.cameraX() - 300) dead = true;
        }

        @Override
        void destroyed(World world) {
            world.effect(Effect.Kind.SHATTER, x, y);
            world.addEntity(new Enemies.Half(x - 14, feet(), "0", -1));
            world.addEntity(new Enemies.Half(x + 14, feet(), "0", 1));
        }

        @Override
        void parried(World world) {
            dead = true;
            world.effect(Effect.Kind.BOOM, x, y);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), top = (int) Math.round(y - halfHeight);
            int step = (int) (age * 8) % 2;
            int body = parryable ? 0xFF5FA8 : 0xC9A0F0;
            g.setColor(new Color(OUTLINE));
            g.fillRect(cx - 12, top + 66, 6, 10 - step * 4);
            g.fillRect(cx + 6, top + 66, 6, 6 + step * 4);
            g.fillRect(cx - 22, top - 2, 44, 70);
            g.setColor(new Color(flashing() ? 0xFFFFFF : body));
            g.fillRect(cx - 20, top, 40, 66);
            Fonts.outlined(g, "0", Fonts.f24, cx, top + 14, 0xFFFFFF, OUTLINE);
            g.setColor(new Color(OUTLINE));
            g.fillRect(cx - 14, top + 30, 28, 4);
            Fonts.outlined(g, "0", Fonts.f24, cx, top + 50, 0xFFFFFF, OUTLINE);
            Fonts.outlined(g, "?", Fonts.f12, cx + 14, top - 8, 0xFFFFFF, OUTLINE);
        }
    }
}
