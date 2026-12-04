import java.util.List;

// Enemy placement for Màn 2
final class Level2Enemies {
    private Level2Enemies() {}

    static void add(List<Entity> list, double start) {
        double g = Level.GROUND_Y, t2 = Level.LOW_Y, t3 = Level.HIGH_Y;
        put(list, start, new Enemies2.LimRunner(1180, g));
        put(list, start, new Enemies2.ParabolaHopper(1760, g));

        flock(list, start, 1950, 3, 0.9, 300);                                   // over the limit platforms
        put(list, start, new Enemies2.DerivativeDrone(3000, 190));               // above the sine wave
        put(list, start, new Enemies2.ParabolaHopper(3960, g));

        // The stadium: the Taylor snake, then a guard by the floodlight point.
        put(list, start, new TaylorSnake(Level2.MINI_LEFT));
        put(list, start, new Enemies2.Indeterminate(5920, t3, false));
        flock(list, start, 6300, 3, 0.9, 260);
        put(list, start, new Enemies2.LimRunner(6980, t2));
        put(list, start, new Enemies2.ParabolaHopper(7220, g));

        // The dorms.
        put(list, start, new Enemies2.Indeterminate(7900, t2, false));           // on the first-floor balcony
        put(list, start, new Enemies2.DerivativeDrone(8580, 120));               // beside the point on the top balcony
        put(list, start, new Enemies2.Indeterminate(8350, g, true));             // pink: parry it
        flock(list, start, 8850, 3, 0.8, 280);                                   // between the blocks
        put(list, start, new Enemies2.LimRunner(9700, t2));                      // along the second balcony
        put(list, start, new Enemies2.ParabolaHopper(10100, t3));
        put(list, start, new Enemies2.Indeterminate(11050, g, false));

        if (start < Level2.ARENA_RIGHT - 200) list.add(new CasioBoss(Level2.ARENA_LEFT, Level2.ARENA_RIGHT));
    }

    private static void put(List<Entity> list, double start, Entity e) {
        if (e.x > start + 200) list.add(e);
    }

    private static void flock(List<Entity> list, double start, double trigger, int count, double interval, double y) {
        if (trigger < start + 100) return;
        int[] n = {0};
        list.add(new Enemies.Wave(trigger, count, interval,
            w -> new Enemies2.Epsilon(w.cameraX() + Screen.WIDTH + 30, y, n[0]++ * 1.7)));
    }
}
