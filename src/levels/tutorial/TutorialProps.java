import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

// The gadgets of the lecture-hall tutorial
final class TutorialProps {
    private TutorialProps() {}

    static Font font;

    private static void text(Graphics2D g, String s, int cx, int baseline, int rgb) {
        g.setFont(font);
        g.setColor(new Color(rgb));
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, baseline);
    }

    // A paper bullseye on an easel
    static final class TargetBoard extends Entity {
        TargetBoard(double x, double feetY) {
            super(x, feetY - 62, 26, 26);
            shootable = true;
            health = 24;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(0x7A512F));
            g.fillRect(cx - 22, cy + 18, 4, 44);
            g.fillRect(cx + 18, cy + 18, 4, 44);
            g.fillRect(cx - 2, cy + 22, 4, 40);
            int[] rings = {0xF4F1E6, 0xCD1628, 0xF4F1E6, 0xCD1628};
            for (int i = 0; i < rings.length; i++) {
                int r = 28 - i * 7;
                g.setColor(new Color(flashing() ? 0xFFFFFF : rings[i]));
                g.fillOval(cx - r, cy - r, r * 2, r * 2);
            }
            g.setColor(new Color(0x2A2D33));
            g.drawOval(cx - 28, cy - 28, 56, 56);
        }
    }

    // The lecture-hall clock high on the wall: hit it by aiming diagonally
    static final class WallClock extends Entity {
        WallClock(double x, double y) {
            super(x, y, 26, 26);
            shootable = true;
            health = 18;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(0x3A2C22));
            g.fillOval(cx - 30, cy - 30, 60, 60);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0xF6F2E4));
            g.fillOval(cx - 25, cy - 25, 50, 50);
            g.setColor(new Color(0x2A2D33));
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                g.fillRect(cx + (int) (Math.cos(a) * 19) - 1, cy + (int) (Math.sin(a) * 19) - 1, 3, 3);
            }
            double m = clock * 0.8, h = clock * 0.07;
            g.fillRect(cx - 1, cy - 1, 3, 3);
            line(g, cx, cy, cx + Math.cos(m) * 16, cy + Math.sin(m) * 16);
            line(g, cx, cy, cx + Math.cos(h) * 10, cy + Math.sin(h) * 10);
        }

        private void line(Graphics2D g, double x0, double y0, double x1, double y1) {
            for (int i = 0; i <= 10; i++) {
                double t = i / 10.0;
                g.fillRect((int) (x0 + (x1 - x0) * t) - 1, (int) (y0 + (y1 - y0) * t) - 1, 3, 3);
            }
        }
    }

    // "Đề thi khó": a heavy block only a special move can break
    static final class HardExam extends Entity {
        HardExam(double x, double feetY) {
            super(x, feetY - 70, 46, 70);
            shootable = true;
            specialOnly = true;
            solid = true;
            health = 5;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int l = (int) Math.round(x - cameraX - halfWidth), t = (int) Math.round(y - halfHeight);
            int w = (int) (halfWidth * 2), h = (int) (halfHeight * 2);
            g.setColor(new Color(0x4C5058));
            g.fillRect(l, t, w, h);
            g.setColor(new Color(flashing() ? 0xFFFFFF : 0x6C717B));
            g.fillRect(l + 4, t + 4, w - 8, h - 8);
            g.setColor(new Color(0xF4F1E6));
            g.fillRect(l + 12, t + 18, w - 24, 52);
            g.setColor(new Color(0x2A2D33));
            for (int ly = t + 44; ly < t + 66; ly += 6) g.fillRect(l + 18, ly, w - 36, 2);
            text(g, "ĐỀ THI", (int) (x - cameraX), t + 36, 0xCD1628);
            g.setColor(new Color(0xF3C309));
            g.fillRect(l + w / 2 - 10, t + 92, 20, 16);
            g.drawRect(l + w / 2 - 7, t + 82, 13, 12);
            text(g, "KHÓ", (int) (x - cameraX), t + h - 10, 0xF4F1E6);
        }
    }

    // Throws paper planes at head height: duck under them
    static final class PlaneLauncher extends Entity {
        private double timer = 0.6;

        PlaneLauncher(double x, double feetY) {
            super(x, feetY - 40, 30, 40);
        }

        @Override
        void update(double dt, World world) {
            Hero h = world.hero();
            if (h.x < x - 40 && h.x > x - 900) {
                timer -= dt;
                if (timer <= 0) {
                    world.addEntity(new PaperPlane(x - 36, Level.GROUND_Y - 66));
                    timer = 1.25;
                }
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int l = (int) Math.round(x - cameraX - halfWidth), t = (int) Math.round(y - halfHeight);
            g.setColor(new Color(0x7A512F));
            g.fillRect(l, t + 34, 60, 46);                   // desk
            g.setColor(new Color(0x9B6A3F));
            g.fillRect(l - 4, t + 30, 68, 6);
            g.setColor(new Color(0xF4F1E6));                 // paper stack
            g.fillRect(l + 10, t + 16, 40, 14);
            g.setColor(new Color(0xD9D5CB));
            for (int i = 0; i < 4; i++) g.fillRect(l + 10, t + 18 + i * 3, 40, 1);
            g.setColor(new Color(0x2A2D33));
            g.fillRect(l - 6, t + 18, 14, 8);                // launcher mouth
        }
    }

    static final class PaperPlane extends Entity {
        PaperPlane(double x, double y) {
            super(x, y, 18, 7);
            harmful = true;
            erasable = true;
        }

        @Override
        void update(double dt, World world) {
            x -= 300 * dt;
            if (x < world.hero().x - 1200) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(0xF4F1E6));
            g.fillPolygon(new int[]{cx - 20, cx + 18, cx + 18}, new int[]{cy, cy - 9, cy + 3}, 3);
            g.setColor(new Color(0xC9C4B6));
            g.fillPolygon(new int[]{cx - 20, cx + 18, cx + 10}, new int[]{cy, cy + 3, cy + 8}, 3);
            g.setColor(new Color(0x8C8778));
            g.drawLine(cx - 20, cy, cx + 18, cy);
        }
    }

    // A rope barrier that lifts once the lesson in front of it is done
    static final class Barrier extends Entity {
        private final Entity gate;
        private double lift;

        Barrier(double x, Entity gate) {
            super(x, Level.GROUND_Y - 60, 10, 60);
            this.gate = gate;
            solid = true;
        }

        @Override
        void update(double dt, World world) {
            if (gate.dead) {
                solid = false;
                lift = Math.min(1, lift + dt * 2);
                if (lift >= 1) dead = true;
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX);
            int top = (int) (Level.GROUND_Y - 120 - lift * 160);
            g.setColor(new Color(0xB8962E));
            g.fillRect(cx - 4, (int) Level.GROUND_Y - 120, 8, 120);
            g.setColor(new Color(0xF3C309));
            g.fillRect(cx - 6, (int) Level.GROUND_Y - 126, 12, 8);
            for (int i = 0; i < 6; i++) {
                g.setColor(new Color(i % 2 == 0 ? 0xCD1628 : 0xF4F1E6));
                g.fillRect(cx - 3, top + i * 18 + 10, 6, 18);
            }
        }
    }

    // The way out of the tutorial
    static final class ExitDoor extends Entity {
        ExitDoor(double x) {
            super(x, Level.GROUND_Y - 70, 40, 70);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int l = (int) Math.round(x - cameraX - halfWidth), t = (int) Math.round(y - halfHeight);
            g.setColor(new Color(0x4F392A));
            g.fillRect(l - 8, t - 8, 96, 148);
            g.setColor(new Color(0x9B6A3F));
            g.fillRect(l, t, 80, 140);
            g.setColor(new Color(0x7A512F));
            g.fillRect(l + 8, t + 10, 28, 56);
            g.fillRect(l + 44, t + 10, 28, 56);
            g.fillRect(l + 8, t + 76, 28, 56);
            g.fillRect(l + 44, t + 76, 28, 56);
            g.setColor(new Color(0xF3C309));
            g.fillRect(l + 64, t + 70, 6, 6);
            g.setColor(new Color(0x2E6B3C));
            g.fillRect(l + 6, t - 40, 68, 24);
            text(g, "LỐI RA", (int) (x - cameraX), t - 22, 0xF4F1E6);
        }
    }
}
