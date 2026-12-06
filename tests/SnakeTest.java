import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// The Taylor snake: practice (hits cost nothing) or "real"; screenshots every few seconds, times the fight.
public class SnakeTest {
    public static void main(String[] a) throws Exception {
        boolean real = a.length > 1 && a[1].equals("real");
        Level level = Level2.build();
        level.practice = !real;
        LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
        s.teleport(Level2.MINI_LEFT + 120);
        Controls c = new Controls();
        Hero h = s.hero();
        int ticks = 0, hits = 0, hp = h.health(), shots = 0;
        boolean started = false;
        double startT = 0;
        while (ticks < 60 * 240) {
            boolean alive = false;
            for (Entity e : s.entities()) if (e instanceof TaylorSnake) alive = true;
            if (!started && s.cameraLocked()) { started = true; startT = ticks / 60.0; }
            if (started && !alive) break;
            for (int k : new int[]{KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_C, KeyEvent.VK_X}) c.keyReleased(k);
            if (h.grounded()) c.keyReleased(KeyEvent.VK_SPACE);
            c.keyPressed(KeyEvent.VK_Z);
            // Keep away from loose balls and shadows, otherwise stand under the row and shoot up at it.
            Entity danger = null;
            for (Entity e : s.entities()) {
                if ((e instanceof TaylorSnake.Segment || e instanceof TaylorSnake.TermShard || e instanceof Enemies.EnemyShot) && e.harmful && Math.abs(e.y - h.bodyCenterY()) < 120 && (danger == null || Math.abs(e.x - h.x) < Math.abs(danger.x - h.x))) danger = e;
            }
            boolean jump = false;
            if (danger != null && Math.abs(danger.x - h.x) < 150) {
                c.keyPressed(danger.x < h.x ? KeyEvent.VK_RIGHT : KeyEvent.VK_LEFT);
                if (danger.y > Level.GROUND_Y - 90 && Math.abs(danger.x - h.x) < 110) jump = true;
            } else {
                // Stand still with the aim locked and point at the tail in one of the 8 directions.
                c.keyPressed(KeyEvent.VK_C);
                Entity t = null;
                for (Entity e : s.entities()) if (e instanceof TaylorSnake.Segment && !e.specialOnly) t = e;
                if (t != null) {
                    double ang = Math.atan2(t.y - h.muzzleY(), t.x - h.x);
                    int oct = (int) Math.round(ang / (Math.PI / 4));
                    int ax = (int) Math.round(Math.cos(oct * Math.PI / 4)), ay = (int) Math.round(Math.sin(oct * Math.PI / 4));
                    if (ax > 0) c.keyPressed(KeyEvent.VK_RIGHT);
                    if (ax < 0) c.keyPressed(KeyEvent.VK_LEFT);
                    if (ay < 0) c.keyPressed(KeyEvent.VK_UP);
                }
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
            if (started && shots < 10 && ticks % 150 == 0) snap(s, a[0] + "/snake-" + shots++ + ".png");
            if (s.expelledNow()) break;
        }
        boolean beaten = true;
        for (Entity e : s.entities()) if (e instanceof TaylorSnake) beaten = false;
        System.out.printf("%s: %s in %.1f s, hits %d, deaths %d%n", real ? "real" : "practice",
            beaten ? "BEAT THE SNAKE" : s.expelledNow() ? "EXPELLED" : "not beaten", ticks / 60.0 - startT, hits, s.deaths());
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
