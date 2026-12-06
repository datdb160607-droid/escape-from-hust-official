import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// Casio boss in practice
public class CasioTest {
    public static void main(String[] a) throws Exception {
        String weapon = a.length > 1 ? a[1] : "PLUS";
        boolean real = a.length > 2 && a[2].equals("real");
        Level level = Level2.build();
        level.practice = !real;
        LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
        s.hero().setLoadout(new Loadout(Weapon.valueOf(weapon), Weapon.TIMES, Passive.NONE));
        if (a.length > 3 && a[3].equals("talent")) s.setTalent(true);
        if (a.length > 3 && a[3].equals("easy")) s.setEasy(true);
        s.teleport(Level2.ARENA_LEFT - 60);
        Controls c = new Controls();
        CasioBoss boss = null;
        int lastPhase = 0, ticks = 0, hits = 0, hp = s.hero().health();
        double[] phaseAt = new double[6];
        boolean[] shot = new boolean[6];
        while (ticks < 60 * 300 && !s.walkingOut()) {
            for (Entity e : s.entities()) if (e instanceof CasioBoss b) boss = b;
            for (int k : new int[]{KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_SPACE, KeyEvent.VK_X, KeyEvent.VK_UP}) c.keyReleased(k);
            c.keyPressed(KeyEvent.VK_Z);
            double home = Level2.ARENA_LEFT + 260;
            Hero h = s.hero();
            if (Math.abs(h.x - home) > 30) c.keyPressed(h.x < home ? KeyEvent.VK_RIGHT : KeyEvent.VK_LEFT);
            else if (h.facing() < 0) c.keyPressed(KeyEvent.VK_RIGHT);
            boolean jump = false;
            for (Entity e : s.entities()) {
                if (e instanceof CasioBoss.ShockWave w && w.harmful && w.x - h.x > 0 && w.x - h.x < 110) jump = true;
                if (e instanceof CasioBoss.KeyBug && Math.abs(e.x - h.x) < 90) jump = true;
            }
            if (jump && h.grounded()) c.keyPressed(KeyEvent.VK_SPACE);
            if (h.cards() >= 1 && h.grounded()) c.keyPressed(KeyEvent.VK_X);
            s.update(1 / 60.0, c);
            c.endTick();
            ticks++;
            if (h.health() < hp) hits++;
            hp = h.health();
            if (boss != null && boss.phase() != lastPhase) { lastPhase = boss.phase(); phaseAt[lastPhase] = ticks / 60.0; }
            if (boss != null && !shot[lastPhase] && ticks / 60.0 > phaseAt[lastPhase] + 3.2) {
                shot[lastPhase] = true;
                snap(s, a[0] + "/casio-p" + lastPhase + ".png");
            }
            if (s.expelledNow()) break;
        }
        System.out.printf("%s %s: %s in %.1f s, hits %d, phases at %.0f/%.0f/%.0f/%.0f s%n", weapon, real ? "real" : "practice",
            s.walkingOut() ? "BEAT THE CASIO" : s.expelledNow() ? "EXPELLED" : "not beaten", ticks / 60.0, hits,
            phaseAt[1], phaseAt[2], phaseAt[3], phaseAt[4]);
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
