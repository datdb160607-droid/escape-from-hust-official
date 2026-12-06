import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// Newton's cradle: practice (hits cost nothing) or "real"; screenshots every few seconds, times the fight.
public class CradleTest {
    public static void main(String[] a) throws Exception {
        boolean real = a.length > 1 && a[1].equals("real");
        Level level = Level3.build();
        level.practice = !real;
        LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
        s.teleport(Level3.MINI_LEFT + 120);
        Controls c = new Controls();
        Hero h = s.hero();
        int ticks = 0, hits = 0, hp = h.health(), shots = 0;
        boolean started = false;
        double startT = 0;
        while (ticks < 60 * 240) {
            boolean alive = false;
            for (Entity e : s.entities()) if (e instanceof NewtonCradle) alive = true;
            if (!started && s.cameraLocked()) { started = true; startT = ticks / 60.0; }
            if (started && !alive) break;
            for (int k : new int[]{KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_C, KeyEvent.VK_X}) c.keyReleased(k);
            if (h.grounded()) c.keyReleased(KeyEvent.VK_SPACE);
            c.keyPressed(KeyEvent.VK_Z);
            // Keep away from loose balls and shadows, otherwise stand under the row and shoot up at it.
            Entity danger = null;
            for (Entity e : s.entities()) {
                if (e instanceof NewtonCradle.Ball b && b.free && b.harmful && (danger == null || Math.abs(e.x - h.x) < Math.abs(danger.x - h.x))) danger = e;
            }
            boolean jump = false;
            if (danger != null && Math.abs(danger.x - h.x) < 150) {
                c.keyPressed(danger.x < h.x ? KeyEvent.VK_RIGHT : KeyEvent.VK_LEFT);
                if (danger.y > Level.GROUND_Y - 90 && Math.abs(danger.x - h.x) < 110) jump = true;
            } else {
                c.keyPressed(KeyEvent.VK_C);
                c.keyPressed(KeyEvent.VK_UP);
                Entity t = null;
                for (Entity e : s.entities()) if (e instanceof NewtonCradle.Ball && (t == null || Math.abs(e.x - h.x) < Math.abs(t.x - h.x))) t = e;
                if (t != null && Math.abs(t.x - h.x) > 60) c.keyPressed(t.x < h.x ? KeyEvent.VK_LEFT : KeyEvent.VK_RIGHT);
            }
            for (Entity e : s.entities()) if (e.parryable && !e.dead && Math.abs(e.x - h.x) < 90 && Math.abs(e.y - h.bodyCenterY()) < 140) jump = true;
            if (jump && h.grounded()) c.keyPressed(KeyEvent.VK_SPACE);
            else if (jump && !h.grounded() && ticks % 6 == 0) { c.keyReleased(KeyEvent.VK_SPACE); c.keyPressed(KeyEvent.VK_SPACE); }
            if (h.cards() >= 1 && h.grounded()) c.keyPressed(KeyEvent.VK_X);
            s.update(1 / 60.0, c);
            c.endTick();
            ticks++;
            if (h.health() < hp) hits++;
            hp = h.health();
            if (started && shots < 10 && ticks % 150 == 0) snap(s, a[0] + "/cradle-" + shots++ + ".png");
            if (s.expelledNow()) break;
        }
        boolean beaten = true;
        for (Entity e : s.entities()) if (e instanceof NewtonCradle) beaten = false;
        System.out.printf("%s: %s in %.1f s, hits %d, deaths %d%n", real ? "real" : "practice",
            beaten ? "BEAT THE CRADLE" : s.expelledNow() ? "EXPELLED" : "not beaten", ticks / 60.0 - startT, hits, s.deaths());
    }

    static void snap(LevelScreen s, String path) throws Exception {
        BufferedImage img = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(2, 2);
        s.render(g);
        g.dispose();
        ImageIO.write(img, "png", new File(path));
    }
}
