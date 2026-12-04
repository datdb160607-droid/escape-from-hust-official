import java.util.ArrayList;
import java.util.List;

// Màn 2 "Giải tích 1": the night before the exam, in the rain
final class Level2 {
    static final double WIDTH = 13400;
    static final double MINI_LEFT = 4800, MINI_RIGHT = 5760;
    static final double ARENA_LEFT = 11500, ARENA_RIGHT = 12460;

    private Level2() {}

    static Level build() {
        Level level = new Level("Giải tích 1", WIDTH, 150);
        double g = Level.GROUND_Y, t2 = Level.LOW_Y, t3 = Level.HIGH_Y;
        level.night = true;
        level.rain = true;
        level.music = Audio.Song.RAIN;

        zone(level, "Cổng Parabol", 0, 1500);
        zone(level, "Hồ Tiền", 1500, 4200);
        zone(level, "Sân vận động Bách Khoa", 4200, 7400);
        zone(level, "Khu ký túc xá", 7400, 10600);
        zone(level, "Nhà thi đấu", 10600, WIDTH);
        level.arenaLeft = ARENA_LEFT;
        level.arenaRight = ARENA_RIGHT;
        level.exitX = 12860;

        // Ground, with the lake in two places.
        level.ground.add(new Level.Span(-200, 1900));
        level.ground.add(new Level.Span(2500, 3300));
        level.ground.add(new Level.Span(3800, WIDTH + 200));
        level.water.add(new Level.Span(1900, 2500));
        level.water.add(new Level.Span(3300, 3800));
        paint(level, -200, 520, Level.GroundKind.STREET);
        paint(level, 520, 1900, Level.GroundKind.BRICK);
        paint(level, 1900, 4200, Level.GroundKind.LAKESIDE);
        paint(level, 4200, 7400, Level.GroundKind.TRACK);
        paint(level, 7400, 10600, Level.GroundKind.BRICK);
        paint(level, 10600, WIDTH + 200, Level.GroundKind.COURT);
        for (double[] p : new double[][]{{620, 900}, {2620, 2900}, {5840, 6120}, {7720, 8020}, {8820, 9080}, {10980, 11280}}) {
            level.puddles.add(new Level.Span(p[0], p[1]));
        }

        prop(level, Level.PropKind.PARABOL_GATE, 300, 0);
        prop(level, Level.PropKind.LAMP, 720, 0);
        prop(level, Level.PropKind.BENCH, 880, 0);
        platform(level, 980, 1380, t2, Level.PlatformKind.SHED_ROOF);
        prop(level, Level.PropKind.BIKES, 1100, 0);
        prop(level, Level.PropKind.LAMP, 1440, 0);
        prop(level, Level.PropKind.WILLOW, 1600, 0);
        platform(level, 1500, 1700, t3, Level.PlatformKind.BRANCH);

        // shore, a second wave across the second stretch.
        coin(level, 2215, 352);                                    // in the middle of the limit chain
        prop(level, Level.PropKind.BENCH, 2700, 1);
        prop(level, Level.PropKind.WILLOW, 3200, 1);
        coin(level, 3540, 292);                                    // at the crest of the second wave
        prop(level, Level.PropKind.LAMP, 3900, 0);
        checkpoint(level, 4020, "Điểm danh 1");                    // before the stadium mini-boss

        // The stadium, straight after the lake: the Taylor snake holds the track.
        facade(level, Level.FacadeKind.STANDS, 4420, 7220);
        platform(level, 4500, 4740, t2, Level.PlatformKind.BLEACHER);
        prop(level, Level.PropKind.FLOODLIGHT, 4660, 0);
        platform(level, 4636, 4684, Level.HIGH_Y - 60, Level.PlatformKind.FLOODLIGHT_TOP);
        // Mini-boss ground (4800-5760): two low steps and a high one.
        platform(level, 4860, 5180, t2, Level.PlatformKind.BLEACHER);
        platform(level, 5380, 5700, t2, Level.PlatformKind.BLEACHER);
        platform(level, 5100, 5460, t3, Level.PlatformKind.BLEACHER);
        // After the arena: steps up to a floodlight with a point on top.
        platform(level, 5820, 6040, t2, Level.PlatformKind.BLEACHER);
        platform(level, 5860, 5980, t3, Level.PlatformKind.BLEACHER);
        prop(level, Level.PropKind.FLOODLIGHT, 6100, 0);
        platform(level, 6076, 6124, Level.HIGH_Y - 60, Level.PlatformKind.FLOODLIGHT_TOP);
        coin(level, 6100, Level.HIGH_Y - 96);                       // on top of the floodlight
        platform(level, 6800, 7160, t2, Level.PlatformKind.BLEACHER);
        prop(level, Level.PropKind.LAMP, 7300, 0);
        checkpoint(level, 7480, "Điểm danh 2");

        // The dorms.
        facade(level, Level.FacadeKind.DORM, 7600, 8800);
        platform(level, 7600, 8800, t2, Level.PlatformKind.BALCONY);
        platform(level, 7700, 8100, t3, Level.PlatformKind.BALCONY);
        platform(level, 8300, 8740, t3, Level.PlatformKind.BALCONY);
        coin(level, 8670, t3 - 30);                                // in a flower pot on the top balcony
        platform(level, 8800, 9100, t2 - 14, Level.PlatformKind.CLOTHESLINE);
        platform(level, 8810, 9090, t3 - 18, Level.PlatformKind.CLOTHESLINE);
        coin(level, 8950, t3 - 92);                                // above the upper clothesline
        facade(level, Level.FacadeKind.DORM, 9100, 10300);
        platform(level, 9100, 10300, t2, Level.PlatformKind.BALCONY);
        platform(level, 9250, 9650, t3, Level.PlatformKind.BALCONY);
        platform(level, 9850, 10250, t3, Level.PlatformKind.BALCONY);
        prop(level, Level.PropKind.BIKES, 8400, 1);
        prop(level, Level.PropKind.LAMP, 10440, 0);
        prop(level, Level.PropKind.HALL_SIGN, 10900, 0);
        checkpoint(level, 11300, "Điểm danh 3");
        facade(level, Level.FacadeKind.SPORTS_HALL, 12460, 13300);
        prop(level, Level.PropKind.LAMP, 11460, 0);
        prop(level, Level.PropKind.LAMP, 12520, 0);

        // Further back.
        backdrop(level, Level.Backdrop.DORM, 900, 1);
        backdrop(level, Level.Backdrop.LAKE, 2300, 0);
        backdrop(level, Level.Backdrop.LAKE, 3500, 1);
        backdrop(level, Level.Backdrop.DORM, 9200, 0);
        backdrop(level, Level.Backdrop.C_LOW, 6700, 1);
        backdrop(level, Level.Backdrop.SPORTS_HALL, 12300, 0);

        double[][] orbs = {
            {2470, 400},                                   // off the last limit platform
            {6260, 360}, {6380, 300}, {6500, 240},          // off the floodlight
            {7630, 330}, {7740, 270},                       // up the first dorm
            {8950, 300},                                    // between the clotheslines
            {11140, 380}, {11260, 320},                     // towards the hall
        };
        level.spawner = start -> {
            List<Entity> list = new ArrayList<>();
            for (double[] o : orbs) list.add(new ParryOrb(o[0], o[1]));
            // Limit platforms over the first stretch of water.
            for (double x : new double[]{1990, 2140, 2290, 2440}) list.add(new Level2Platforms.LimitPlatform(x, g - 40));
            list.add(new Level2Platforms.GraphPlatforms(2700, 4, 150, t2 - 10, 46, 1.6, "y = sin x"));
            list.add(new Level2Platforms.GraphPlatforms(3360, 4, 140, g - 80, 52, 1.3, "y = 2 sin x"));
            list.add(new Level2Platforms.GraphPlatforms(6320, 4, 150, t2 + 10, 40, 1.8, "y = cos x"));
            for (Level.Platform p : level.platforms) {
                if (p.kind() == Level.PlatformKind.CLOTHESLINE) list.add(new Level2Platforms.ClothesLine(p.left(), p.right(), p.y()));
            }
            Level2Enemies.add(list, start);
            return list;
        };

        for (double fx : new double[]{1800, 4300, 7300, 10700}) {
            level.foreground.add(new Level.Prop(Level.PropKind.BUSH, fx, (int) fx % 2));
        }
        return level;
    }

    private static void zone(Level level, String name, double left, double right) {
        level.zones.add(new Level.Zone(name, left, right));
    }

    private static void paint(Level level, double left, double right, Level.GroundKind kind) {
        level.groundPaints.add(new Level.GroundPaint(left, right, kind));
    }

    private static void prop(Level level, Level.PropKind kind, double x, int variant) {
        level.props.add(new Level.Prop(kind, x, variant));
    }

    private static void platform(Level level, double left, double right, double y, Level.PlatformKind kind) {
        level.platforms.add(new Level.Platform(left, right, y, kind));
    }

    private static void facade(Level level, Level.FacadeKind kind, double left, double right) {
        level.facades.add(new Level.Facade(kind, left, right));
    }

    private static void coin(Level level, double x, double y) {
        level.coins.add(new Level.Coin(x, y));
    }

    private static void backdrop(Level level, Level.Backdrop kind, double x, int variant) {
        level.backdrops.add(new Level.Scenery(kind, x, variant));
    }

    private static void checkpoint(Level level, double x, String label) {
        level.checkpoints.add(new Level.Checkpoint(x, label));
    }
}
