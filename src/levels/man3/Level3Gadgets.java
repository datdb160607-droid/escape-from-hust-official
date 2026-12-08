import java.awt.Graphics2D;

// Màn 3's physics-lab gadgets
final class Level3Gadgets {
    private Level3Gadgets() {}

    private static final int INK = 0x14161C;

    // A coil spring with a pad: touch it from above and you are flung up high
    static final class Spring extends Entity {
        private static final double POWER = 1350;
        private double squash;
        private final double surface;

        Spring(double x, double surface) {
            super(x, surface - 14, 26, 14);
            this.surface = surface;
        }

        @Override
        void update(double dt, World world) {
            squash = Math.max(0, squash - dt * 4);
            Hero h = world.hero();
            boolean onTop = Math.abs(h.x - x) < halfWidth + 8 && h.gravity() > 0
                && h.y >= surface - 30 && h.y <= surface + 2 && h.verticalSpeed() >= 0;
            if (onTop) {
                h.launch(POWER);
                squash = 1;
                world.effect(Effect.Kind.SPARK_OFF, x, surface - 26);
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) (x - cameraX), base = (int) surface;
            int h = (int) (26 - squash * 14);
            Art.draw(g, "gadget/spring-" + h, cx, base);
        }
    }

    // A ledge hanging from a pendulum: it swings, and carries whoever stands on it
    static final class Pendulum extends Entity {
        private final double pivotX, pivotY, length, amplitude, speed, phase;
        private Level.Platform record;
        private double t;

        Pendulum(double pivotX, double pivotY, double length, double amplitude, double speed, double phase) {
            super(pivotX, pivotY + length / 2, length * Math.sin(amplitude) + 60, length / 2 + 20);
            this.pivotX = pivotX;
            this.pivotY = pivotY;
            this.length = length;
            this.amplitude = amplitude;
            this.speed = speed;
            this.phase = phase;
        }

        private double[] bob() {
            double a = amplitude * Math.sin(t * speed + phase);
            return new double[]{pivotX + Math.sin(a) * length, pivotY + Math.cos(a) * length};
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            double[] b = bob();
            record = Level2Platforms.swap(world, record, new Level.Platform(b[0] - 46, b[0] + 46, b[1], Level.PlatformKind.TEMPORARY));
        }

        @Override
        void removed(World world) {
            if (record != null) world.level().platforms.remove(record);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            double[] b = bob();
            int px = (int) (pivotX - cameraX), py = (int) pivotY, bx = (int) (b[0] - cameraX), by = (int) b[1];
            Art.line(g, 0xFF5C636C, px, py, bx, by, 3);
            Art.draw(g, "gadget/pendulum-pivot", px - 6, py - 6);
            Art.draw(g, "gadget/pendulum-ledge", bx, by);
        }
    }

    // A magnet: pulls (or, red side out, pushes) the hero sideways while she is near
    static final class Magnet extends Entity {
        private static final double RANGE = 280, STRENGTH = 150;
        private final boolean pull;

        Magnet(double x, double y, boolean pull) {
            super(x, y, 22, 26);
            this.pull = pull;
            solid = false;
        }

        @Override
        void update(double dt, World world) {
            Hero h = world.hero();
            double dx = h.x - x, dy = h.bodyCenterY() - y;
            double d = Math.hypot(dx, dy);
            if (d < RANGE && d > 30) {
                double k = (1 - d / RANGE) * STRENGTH * dt;
                h.nudge((pull ? -1 : 1) * Math.signum(dx) * k);
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) (x - cameraX), cy = (int) y;
            // Field lines pulsing in or out: an animation on the clock.
            Art.draw(g, Art.loop("gadget/magnet-field-" + (pull ? "pull" : "push"), clock), cx, cy);
            Art.draw(g, "gadget/magnet-" + (pull ? "pull" : "push"), cx, cy);
        }
    }

    // Arrows sliding along a conveyor belt (the belt itself is in the level art)
    static final class ConveyorArrows extends Entity {
        private final double left, right, speed;

        ConveyorArrows(Level.Conveyor c) {
            super((c.left() + c.right()) / 2, Level.GROUND_Y + 8, (c.right() - c.left()) / 2, 8);
            this.left = c.left();
            this.right = c.right();
            this.speed = c.speed();
        }

        @Override
        void update(double dt, World world) {}

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int y = (int) Level.GROUND_Y + 6, dir = (int) Math.signum(speed);
            double shift = (clock * speed) % 60;
            for (double x = left + 20; x < right - 20; x += 60) {
                int ax = (int) (x + (shift < 0 ? shift + 60 : shift) - cameraX);
                if (ax + cameraX > right - 10) continue;
                Art.draw(g, "gadget/conveyor-arrow" + (dir < 0 ? "-left" : ""), ax, y);
            }
        }
    }

    // The purple field where gravity points up, with arrows drifting towards the ceiling
    static final class FlipField extends Entity {
        private final double left, right, ceiling;

        FlipField(double left, double right, double ceiling) {
            super((left + right) / 2, (ceiling + Level.GROUND_Y) / 2, (right - left) / 2, (Level.GROUND_Y - ceiling) / 2);
            this.left = left;
            this.right = right;
            this.ceiling = ceiling;
        }

        @Override
        void update(double dt, World world) {}

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int l = (int) (left - cameraX), r = (int) (right - cameraX), top = (int) ceiling, bottom = (int) Level.GROUND_Y;
            Art.fill(g, 0x289A5AE6, l, top, r - l, bottom - top);
            Art.fill(g, 0xA0BE82FF, l, top, 3, bottom - top);
            Art.fill(g, 0xA0BE82FF, r - 3, top, 3, bottom - top);
            for (int i = 0; i < 18; i++) {
                double k = ((clock * 0.5 + i * 0.37) % 1);
                int ax = l + 20 + (i * 97) % Math.max(1, r - l - 40);
                int ay = (int) (bottom - 10 - k * (bottom - top - 20));
                Art.draw(g, "gadget/flip-arrow", ax, ay);
            }
            Fonts.outlined(g, "g ↑", Fonts.f24, l + 40, bottom - 30, 0xD8B8FF, INK);
        }
    }
}
