import java.awt.event.KeyEvent;

// Màn 2 movement checks
public class L2Physics {
    public static void main(String[] a) {
        // 1. Graph platform: drop onto the first ledge of "y = sin x" and ride it for 3 s.
        LevelScreen s = fresh();
        Controls c = new Controls();
        s.teleport(2700);
        tick(s, c, 2);
        s.hero().y = Level.LOW_Y - 120;
        setGrounded(s, false);
        int onFor = 0;
        double minY = 1e9, maxY = -1e9;
        for (int i = 0; i < 240; i++) {
            tick(s, c, 1);
            Level.Platform on = s.hero().standingOn();
            if (on != null && on.kind() == Level.PlatformKind.TEMPORARY) {
                onFor++;
                minY = Math.min(minY, s.hero().y);
                maxY = Math.max(maxY, s.hero().y);
            }
        }
        System.out.printf("graph: rode %d/240 ticks, feet between %.0f and %.0f%n", onFor, minY, maxY);

        // 2. Limit platform: stand on it, it shrinks and drops you into the lake.
        s = fresh();
        s.teleport(2140);
        tick(s, c, 2);
        s.hero().y = Level.GROUND_Y - 140;
        setGrounded(s, false);
        int firstOn = -1, lostAt = -1;
        for (int i = 0; i < 200; i++) {
            tick(s, c, 1);
            boolean on = s.hero().standingOn() != null;
            if (on && firstOn < 0) firstOn = i;
            if (firstOn >= 0 && !on && lostAt < 0) lostAt = i;
        }
        System.out.printf("limit: landed at tick %d, platform gave way after %.2f s, fell into water: %s%n",
            firstOn, (lostAt - firstOn) / 60.0, s.hero().health() < s.hero().maxHealth() ? "yes (-1 heart)" : "no");

        // 3. Clothesline: land on the lower line and stay.
        s = fresh();
        s.teleport(8950);
        tick(s, c, 2);
        s.hero().y = Level.LOW_Y - 120;
        setGrounded(s, false);
        tick(s, c, 90);
        Level.Platform on = s.hero().standingOn();
        System.out.println("clothesline: standing on " + (on == null ? "nothing" : on.kind()) + " at feet " + (int) s.hero().y);

        // 4. Puddle: run right through 620-900, let go at 700, see how far she slides.
        s = fresh();
        s.teleport(560);
        tick(s, c, 2);
        c.keyPressed(KeyEvent.VK_RIGHT);
        while (s.hero().x < 700) tick(s, c, 1);
        c.keyReleased(KeyEvent.VK_RIGHT);
        double at = s.hero().x;
        tick(s, c, 30);
        System.out.printf("puddle: let go at %.0f, stopped at %.0f (slid %.0f)%n", at, s.hero().x, s.hero().x - at);
        s.teleport(1500);
        tick(s, c, 2);
        c.keyPressed(KeyEvent.VK_RIGHT);
        tick(s, c, 20);
        c.keyReleased(KeyEvent.VK_RIGHT);
        at = s.hero().x;
        tick(s, c, 30);
        System.out.printf("dry ground: slid %.0f%n", s.hero().x - at);
    }

    static LevelScreen fresh() {
        return new LevelScreen(new GameAssets(), Level2.build(), () -> 60.0);
    }

    static void setGrounded(LevelScreen s, boolean g) {
        try {
            java.lang.reflect.Field f = Hero.class.getDeclaredField("grounded");
            f.setAccessible(true);
            f.setBoolean(s.hero(), g);
            java.lang.reflect.Field st = Hero.class.getDeclaredField("standingOn");
            st.setAccessible(true);
            st.set(s.hero(), null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static void tick(LevelScreen s, Controls c, int n) {
        for (int i = 0; i < n; i++) { s.update(1 / 60.0, c); c.endTick(); }
    }
}
