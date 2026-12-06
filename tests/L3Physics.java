import java.awt.event.KeyEvent;

// Màn 3 movement checks through the real controls.
public class L3Physics {
    public static void main(String[] a) {
        Controls c = new Controls();
        // 1. Walk into the upside-down room, cross the ceiling gap with a jump, walk out.
        LevelScreen s = fresh();
        s.teleport(Level3.FLIP_LEFT - 150);
        tick(s, c, 2);
        c.keyPressed(KeyEvent.VK_RIGHT);
        double minY = 1e9;
        boolean onCeiling = false, jumped = false;
        int hp = s.hero().health();
        for (int i = 0; i < 60 * 6 && s.hero().x < Level3.FLIP_RIGHT + 200; i++) {
            Hero h = s.hero();
            if (h.gravity() < 0 && h.grounded()) onCeiling = true;
            if (!jumped && h.gravity() < 0 && h.grounded() && h.x > Level3.FLIP_LEFT + 400) {
                c.keyPressed(KeyEvent.VK_SPACE);
                jumped = true;
            }
            if (jumped && h.x > Level3.FLIP_LEFT + 600) c.keyReleased(KeyEvent.VK_SPACE);
            tick(s, c, 1);
            minY = Math.min(minY, h.y);
        }
        c.keyReleased(KeyEvent.VK_RIGHT);
        tick(s, c, 60);
        System.out.printf("flip room: walked on ceiling=%s, highest feet=%.0f, end x=%.0f gravity=%d, hearts %d->%d%n",
            onCeiling, minY, s.hero().x, s.hero().gravity(), hp, s.hero().health());

        // 2. Spring at 3500: how high does it throw?
        s = fresh();
        s.teleport(3420);
        tick(s, c, 2);
        c.keyPressed(KeyEvent.VK_RIGHT);
        double top = 1e9;
        for (int i = 0; i < 90; i++) { tick(s, c, 1); top = Math.min(top, s.hero().y); if (s.hero().x > 3520) c.keyReleased(KeyEvent.VK_RIGHT); }
        System.out.printf("spring: highest feet %.0f (shelf at 200, coin at 160)%n", top);

        // 3. Conveyor against you: time to cross 2300-2800 running.
        s = fresh();
        s.teleport(2250);
        tick(s, c, 2);
        c.keyPressed(KeyEvent.VK_RIGHT);
        int t = 0;
        while (s.hero().x < 2800 && t < 600) { tick(s, c, 1); t++; }
        c.keyReleased(KeyEvent.VK_RIGHT);
        System.out.printf("conveyor against: 500 units in %.2f s (no belt: %.2f s)%n", t / 60.0, 500 / 330.0);

        // 4. Pendulum: drop onto the first one and ride it.
        s = fresh();
        s.teleport(4040);
        tick(s, c, 2);
        Level.Platform bob = null;
        for (Level.Platform p : s.level().platforms) if (p.kind() == Level.PlatformKind.TEMPORARY && p.left() < 4400) bob = p;
        s.hero().x = (bob.left() + bob.right()) / 2;
        s.hero().y = bob.y() - 40;
        try {
            java.lang.reflect.Field gr = Hero.class.getDeclaredField("grounded"); gr.setAccessible(true); gr.setBoolean(s.hero(), false);
        } catch (Exception e) { throw new RuntimeException(e); }
        int rode = 0;
        for (int i = 0; i < 240; i++) {
            Level.Platform on = s.hero().standingOn();
            if (on != null && on.kind() == Level.PlatformKind.TEMPORARY) rode++;
            tick(s, c, 1);
        }
        System.out.printf("pendulum: rode %d/240 ticks%n", rode);

        // 5. Wind on the roof: stand still for 2 s.
        s = fresh();
        s.teleport(10500);
        tick(s, c, 2);
        double x0 = s.hero().x;
        System.out.println("  wind test grounded=" + s.hero().grounded() + " y=" + (int) s.hero().y);
        tick(s, c, 120);
        System.out.printf("wind: pushed %.0f units in 2 s standing%n", s.hero().x - x0);
    }

    static LevelScreen fresh() {
        LevelScreen s = new LevelScreen(new GameAssets(), Level3.build(), () -> 60.0);
        return s;
    }

    static void tick(LevelScreen s, Controls c, int n) {
        for (int i = 0; i < n; i++) { s.update(1 / 60.0, c); c.endTick(); }
    }
}
