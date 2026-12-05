import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

// Lớp tài năng special moves: push each boss into its last phase, wait for the move, screenshot it.
// Also checks the moves never show up on Khó.
public class SpecialMovesTest {
    public static void main(String[] a) throws Exception {
        run(a[0], "tv", Level1::build, Level1.ARENA_LEFT + 200, e -> e instanceof BossTV, BossTV.MAX_HEALTH * 0.88, e -> e instanceof BossTV.KeySlam);
        run(a[0], "casio", Level2::build, Level2.ARENA_LEFT + 200, e -> e instanceof CasioBoss, CasioBoss.MAX_HEALTH * 0.83, e -> e instanceof CasioBoss.InfinityLaser);
        run(a[0], "tree", Level3::build, Level3.ARENA_LEFT + 200, e -> e instanceof NewtonTree, NewtonTree.MAX_HEALTH * 0.8, e -> e instanceof NewtonTree.GravityWell);
        run(a[0], "goat", GoatRoom::build, 300, e -> e instanceof GoatBoss, GoatBoss.MAX_HEALTH * 0.55, e -> e instanceof GoatBoss.Decree);
    }

    static void run(String out, String name, Supplier<Level> build, double startX, Predicate<Entity> isBoss,
                    double knock, Predicate<Entity> isSpecial) throws Exception {
        for (boolean talent : new boolean[]{true, false}) {
            Level level = build.get();
            level.practice = true;
            LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
            s.setTalent(talent);
            s.teleport(startX);
            Controls c = new Controls();
            int seen = -1, shots = 0;
            boolean knocked = false;
            for (int i = 0; i < 60 * 70 && shots < 2; i++) {
                s.update(1 / 60.0, c);
                c.endTick();
                if (!knocked && i == 60 * 5) {
                    for (Entity e : s.entities()) if (isBoss.test(e)) e.damage(knock, s);
                    knocked = true;
                }
                boolean special = false;
                for (Entity e : s.entities()) if (isSpecial.test(e) && !e.dead) special = true;
                if (special && seen < 0) seen = i;
                if (talent && seen >= 0 && (i == seen + 70 || i == seen + 150)) {
                    BufferedImage img = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = img.createGraphics();
                    g.scale(2, 2);
                    s.render(g);
                    g.dispose();
                    ImageIO.write(img, "png", new File(out, "special-" + name + "-" + shots++ + ".png"));
                }
            }
            System.out.printf("%-6s %-12s special move %s%n", name, talent ? "Lớp tài năng" : "Khó",
                seen >= 0 ? "seen after " + String.format("%.1f s", seen / 60.0) : "never seen");
        }
    }
}
