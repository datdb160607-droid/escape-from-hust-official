import java.util.List;

// Enemy placement for Màn 3
final class Level3Enemies {
    private Level3Enemies() {}

    static void add(List<Entity> list, double start) {
        double g = Level.GROUND_Y, t2 = Level.LOW_Y;
        vectors(list, start, 800, 2, 1.4, 260);
        put(list, start, new Enemies3.SpringPuncher(1580, g));

        put(list, start, new Enemies3.Ammeter(2600, g));                 // at the top of the belt
        put(list, start, new Enemies3.Atom(3200, 230, false));            // over the benches
        put(list, start, new Enemies3.SpringPuncher(3900, g));            // before the well
        put(list, start, new Enemies3.Prism(5100, t2));                   // on the bench over the fast belt
        put(list, start, new Enemies3.Atom(5450, 260, true));             // pink electron

        put(list, start, new NewtonCradle(Level3.MINI_LEFT));
        vectors(list, start, 7450, 3, 1.1, 300);                          // through the upside-down room
        put(list, start, new Enemies3.Ammeter(8800, g));

        put(list, start, new Enemies3.Prism(9380, t2));
        put(list, start, new Enemies3.Atom(9900, 250, false));
        put(list, start, new Enemies3.SpringPuncher(10080, g));

        vectors(list, start, 10400, 2, 1.3, 200);
        put(list, start, new Enemies3.Ammeter(10700, g));
        put(list, start, new Enemies3.Atom(11250, 240, true));

        if (start < Level3.ARENA_RIGHT - 200) list.add(new NewtonTree(Level3.ARENA_LEFT, Level3.ARENA_RIGHT));
    }

    private static void put(List<Entity> list, double start, Entity e) {
        if (e.x > start + 200) list.add(e);
    }

    private static void vectors(List<Entity> list, double start, double trigger, int count, double interval, double y) {
        if (trigger < start + 100) return;
        int[] n = {0};
        list.add(new Enemies.Wave(trigger, count, interval,
            w -> new Enemies3.VectorArrow(w.cameraX() + Screen.WIDTH + 20, y, Math.PI + (n[0]++ % 2 == 0 ? -0.45 : 0.45))));
    }
}
