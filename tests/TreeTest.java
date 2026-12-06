import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// Newton's apple tree: practice
public class TreeTest {
    public static void main(String[] a) throws Exception {
        String weapon = a.length > 1 ? a[1] : "PLUS";
        boolean real = a.length > 2 && a[2].equals("real");
        Level level = Level3.build();
        level.practice = !real;
        LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
        s.hero().setLoadout(new Loadout(Weapon.valueOf(weapon), Weapon.TIMES, Passive.NONE));
        s.teleport(Level3.ARENA_LEFT - 60);
        Controls c = new Controls();
        NewtonTree boss = null;
        int lastPhase = 0, ticks = 0, hits = 0, hp = s.hero().health();
        double[] phaseAt = new double[6];
        boolean[] shot = new boolean[6];
        while (ticks < 60 * 300 && !s.walkingOut()) {
            for (Entity e : s.entities()) if (e instanceof NewtonTree b) boss = b;
            for (int k : new int[]{KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_X, KeyEvent.VK_UP, KeyEvent.VK_DOWN}) c.keyReleased(k); if (s.hero().grounded()) c.keyReleased(KeyEvent.VK_SPACE);
            c.keyPressed(KeyEvent.VK_Z);
            double home = Level3.ARENA_LEFT + ((ticks / 80) % 2 == 0 ? 180 : 440);
            Hero h = s.hero();
            if (Math.abs(h.x - home) > 30) c.keyPressed(h.x < home ? KeyEvent.VK_RIGHT : KeyEvent.VK_LEFT);
            else if (h.facing() < 0) c.keyPressed(KeyEvent.VK_RIGHT);
            boolean jump = false;
            for (Entity e : s.entities()) {
                if (e instanceof NewtonTree.RollingApple w && w.harmful && w.x - h.x > 0 && w.x - h.x < 120 && Math.abs(w.y - h.bodyCenterY()) < 80) jump = true;
                if (e instanceof NewtonTree.Branch br && br.y > 400 && br.harmful == false && br.x - h.x < 60) {} if (e instanceof NewtonTree.Branch br2 && br2.y > 400 && br2.halfWidth > 0 && br2.x - br2.halfWidth - h.x < 120) jump = true;
            }
            boolean duck = false; for (Entity e : s.entities()) { if (e instanceof NewtonTree.Branch br3 && br3.y < 400 && br3.halfWidth > 0) jump = false; if (e instanceof BossTV.ScanBeam sb && sb.y < 400 && Math.abs(sb.y-h.bodyCenterY())<120) duck = true; if (e instanceof BossTV.ScanBeam sb2 && sb2.y > 400 && sb2.harmful) jump = true; } if (duck && h.grounded()) { c.keyReleased(KeyEvent.VK_LEFT); c.keyReleased(KeyEvent.VK_RIGHT); c.keyPressed(KeyEvent.VK_DOWN); }
            if (jump && h.grounded()) c.keyPressed(KeyEvent.VK_SPACE);
            if (h.cards() >= 1 && h.grounded()) c.keyPressed(KeyEvent.VK_X);
            if (boss != null && boss.phase() == 2 && !shot[5] && h.gravity() < 0 && h.grounded()) { shot[5] = true; snap(s, a[0] + "/tree-flip.png"); }
            s.update(1 / 60.0, c);
            c.endTick();
            ticks++;
            if (h.health() < hp) { hits++; String near=""; for (Entity e : s.entities()) if (e.harmful && !e.dead && Math.hypot(e.x-h.x, e.y-h.bodyCenterY()) < 120) near += e.getClass().getSimpleName()+" "; System.out.printf("  hit t=%.1f x=%.0f y=%.0f g=%d boss=%s by %s%n", ticks/60.0, h.x, h.y, h.gravity(), boss==null?"-":""+boss.phase(), near); }
            hp = h.health();
            if (boss != null && boss.phase() != lastPhase) { lastPhase = boss.phase(); phaseAt[lastPhase] = ticks / 60.0; }
            if (boss != null && !shot[lastPhase] && ticks / 60.0 > phaseAt[lastPhase] + 3.2) {
                shot[lastPhase] = true;
                snap(s, a[0] + "/tree-p" + lastPhase + ".png");
            }
            if (s.expelledNow()) break;
        }
        System.out.printf("%s %s: %s in %.1f s, hits %d, phases at %.0f/%.0f/%.0f/%.0f s%n", weapon, real ? "real" : "practice",
            s.walkingOut() ? "BEAT THE TREE" : s.expelledNow() ? "EXPELLED" : "not beaten", ticks / 60.0, hits,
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
