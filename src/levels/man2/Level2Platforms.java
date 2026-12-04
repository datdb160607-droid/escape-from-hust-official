import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.List;

// Màn 2's special platforms
final class Level2Platforms {
    private Level2Platforms() {}

    static Level.Platform swap(World world, Level.Platform old, Level.Platform next) {
        List<Level.Platform> list = world.level().platforms;
        if (old != null) list.remove(old);
        if (next != null) list.add(next);
        if (old != null && next != null) world.hero().platformMoved(old, next);
        return next;
    }

    // "Bục đồ thị": a row of ledges riding the curve y = A sin(ωt + kx)
    static final class GraphPlatforms extends Entity {
        private final double left, spacing, baseY, amplitude, speed, width;
        private final int count;
        private final String label;
        private final Level.Platform[] records;
        private double t;

        GraphPlatforms(double left, int count, double spacing, double baseY, double amplitude, double speed, String label) {
            super(left + (count - 1) * spacing / 2, baseY, (count - 1) * spacing / 2 + 60, amplitude + 20);
            this.left = left;
            this.count = count;
            this.spacing = spacing;
            this.baseY = baseY;
            this.amplitude = amplitude;
            this.speed = speed;
            this.label = label;
            this.width = 84;
            this.records = new Level.Platform[count];
        }

        private double yAt(int i, double time) {
            return baseY + amplitude * Math.sin(time * speed + i * 1.1);
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            for (int i = 0; i < count; i++) {
                double cx = left + i * spacing;
                Level.Platform next = new Level.Platform(cx - width / 2, cx + width / 2, yAt(i, t), Level.PlatformKind.TEMPORARY);
                records[i] = swap(world, records[i], next);
            }
        }

        @Override
        void removed(World world) {
            for (Level.Platform p : records) if (p != null) world.level().platforms.remove(p);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            // Faint axis and the curve itself.
            int x0 = (int) (left - 70 - cameraX), x1 = (int) (left + (count - 1) * spacing + 70 - cameraX);
            g.setColor(new Color(120, 220, 160, 60));
            g.drawLine(x0, (int) baseY, x1, (int) baseY);
            for (int x = x0; x < x1; x += 4) {
                double i = (x + cameraX - left) / spacing;
                int y = (int) (baseY + amplitude * Math.sin(t * speed + i * 1.1));
                g.fillRect(x, y, 2, 2);
            }
            Fonts.outlined(g, label, Fonts.f12, x0 + 30, baseY - amplitude - 26, 0x8CFFB4, 0x14161C);
            for (int i = 0; i < count; i++) {
                double cx = left + i * spacing - cameraX, y = yAt(i, t);
                int l = (int) (cx - width / 2), w = (int) width;
                g.setColor(new Color(0x14161C));
                g.fillRect(l - 2, (int) y - 2, w + 4, 12);
                g.setColor(new Color(0x2E7A54));
                g.fillRect(l, (int) y, w, 8);
                g.setColor(new Color(0x7CF2A8));
                g.fillRect(l, (int) y, w, 2);
                // The point it marks on the curve.
                g.fillOval((int) cx - 3, (int) y + 1, 6, 6);
            }
        }
    }

    // "Bục giới hạn": stand on it
    static final class LimitPlatform extends Entity {
        private static final double SHRINK = 1.2, GONE = 3.0, GROW = 0.35, FULL = 110;
        private Level.Platform record;
        private double size = 1;
        private double gone = -1;
        private boolean shrinking;
        private final double y0;

        LimitPlatform(double x, double y) {
            super(x, y, FULL / 2, 10);
            this.y0 = y;
        }

        @Override
        void update(double dt, World world) {
            if (gone >= 0) {
                gone += dt;
                if (gone >= GONE) {
                    size = Math.min(1, (gone - GONE) / GROW);
                    if (size >= 1) { gone = -1; shrinking = false; }
                } else {
                    size = 0;
                }
            } else {
                if (record != null && world.hero().standingOn() == record) shrinking = true;
                if (shrinking) {
                    size -= dt / SHRINK;
                    if (size <= 0.05) {
                        size = 0;
                        gone = 0;
                    }
                }
            }
            double half = FULL / 2 * size;
            Level.Platform next = size > 0.05 && (gone < 0 || gone >= GONE)
                ? new Level.Platform(x - half, x + half, y0, Level.PlatformKind.TEMPORARY) : null;
            record = swap(world, record, next);
        }

        @Override
        void removed(World world) {
            if (record != null) world.level().platforms.remove(record);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) (x - cameraX), y = (int) y0;
            if (size <= 0.05) {
                // Where it will come back: a dashed outline.
                g.setColor(new Color(140, 200, 255, 90));
                for (int i = -55; i < 55; i += 10) g.fillRect(cx + i, y, 5, 2);
                return;
            }
            int half = (int) (FULL / 2 * size);
            boolean blink = shrinking && (int) (clock * 10) % 2 == 0;
            g.setColor(new Color(0x14161C));
            g.fillRect(cx - half - 2, y - 2, half * 2 + 4, 12);
            g.setColor(new Color(blink ? 0x6A8CC8 : 0x3B5FA8));
            g.fillRect(cx - half, y, half * 2, 8);
            g.setColor(new Color(0xA8C8FF));
            g.fillRect(cx - half, y, half * 2, 2);
            if (half > 22) Fonts.outlined(g, shrinking ? "lim→0" : "lim", Fonts.f12, cx, y + 22, 0xA8C8FF, 0x14161C);
        }
    }

    // A dorm clothesline: a one-way ledge
    static final class ClothesLine extends Entity {
        private final double left, right, lineY;
        private final int seed;

        ClothesLine(double left, double right, double y) {
            super((left + right) / 2, y + 20, (right - left) / 2, 30);
            this.left = left;
            this.right = right;
            this.lineY = y;
            this.seed = (int) left;
        }

        private double sag(double hx, boolean standing, double at) {
            double base = 4 * Math.sin(Math.PI * (at - left) / (right - left));
            if (!standing) return base;
            double d = Math.abs(at - hx) / ((right - left) / 2);
            return base + Math.max(0, 9 * (1 - d));
        }

        private boolean standing;
        private double heroX;

        @Override
        void update(double dt, World world) {
            Level.Platform on = world.hero().standingOn();
            standing = on != null && on.kind() == Level.PlatformKind.CLOTHESLINE && on.left() == left;
            heroX = world.hero().x;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(0xD8D2C4));
            int px = (int) (left - cameraX), py = (int) lineY;
            for (double xx = left + 6; xx <= right; xx += 6) {
                int nx = (int) (xx - cameraX), ny = (int) (lineY + sag(heroX, standing, xx));
                g.drawLine(px, py, nx, ny);
                px = nx;
                py = ny;
            }
            g.setStroke(old);
            int[] colours = {0xD95C5C, 0x6C9BD2, 0xF2C230, 0xF4F1E6, 0x6CBF7A, 0xC27BD8};
            java.util.Random r = new java.util.Random(seed);
            for (double xx = left + 18; xx < right - 14; xx += 26 + r.nextInt(14)) {
                double y = lineY + sag(heroX, standing, xx) + 1;
                int sx = (int) (xx - cameraX + Math.sin(clock * 2 + xx) * 1.5);
                int c = colours[r.nextInt(colours.length)];
                boolean shirt = r.nextBoolean();
                g.setColor(new Color(0x14161C));
                g.fillRect(sx - 9, (int) y - 1, 18, shirt ? 18 : 22);
                g.setColor(new Color(c));
                if (shirt) {
                    g.fillRect(sx - 8, (int) y, 16, 16);
                    g.setColor(new Color(CampusArt.darken(c, 0.8)));
                    g.fillRect(sx - 8, (int) y, 4, 6);
                    g.fillRect(sx + 4, (int) y, 4, 6);
                } else {
                    g.fillRect(sx - 7, (int) y, 6, 20);
                    g.fillRect(sx + 1, (int) y, 6, 20);
                    g.fillRect(sx - 7, (int) y, 14, 5);
                }
                g.setColor(new Color(0xF2C230));
                g.fillRect(sx - 1, (int) y - 3, 2, 4);      // peg
            }
        }
    }
}
