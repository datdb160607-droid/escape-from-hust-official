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
            boolean flash = flashing();
            Art.draw(g, "tutorial/target" + (flash ? "-flash" : ""), cx, cy);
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
            boolean flash = flashing();
            Art.draw(g, "tutorial/clock" + (flash ? "-flash" : ""), cx, cy);
            double m = clock * 0.8, h = clock * 0.07;
            line(g, cx, cy, cx + Math.cos(m) * 16, cy + Math.sin(m) * 16);
            line(g, cx, cy, cx + Math.cos(h) * 10, cy + Math.sin(h) * 10);
        }

        // A clock hand: eleven dots from the centre out.
        private void line(Graphics2D g, double x0, double y0, double x1, double y1) {
            for (int i = 0; i <= 10; i++) {
                double t = i / 10.0;
                Art.fill(g, 0xFF2A2D33, (int) (x0 + (x1 - x0) * t) - 1, (int) (y0 + (y1 - y0) * t) - 1, 3, 3);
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
            int mid = (int) (x - cameraX) - l;
            boolean flash = flashing();
            Art.draw(g, "tutorial/hard-exam" + (flash ? "-flash" : ""), l, t);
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
            Art.draw(g, "tutorial/plane-launcher", l, t);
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
            Art.draw(g, "tutorial/paper-plane", cx, cy);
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
            Art.draw(g, "tutorial/barrier-post", cx, (int) Level.GROUND_Y);
            Art.draw(g, "tutorial/barrier-rope", cx, top);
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
            int mid = (int) (x - cameraX) - l;
            Art.draw(g, "tutorial/exit-door", l, t);
        }
    }
}
