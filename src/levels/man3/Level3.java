import java.util.ArrayList;
import java.util.List;

// Màn 3 "Vật lý đại cương", the last exam, at sunrise
final class Level3 {
    static final double WIDTH = 13600;
    static final double MINI_LEFT = 5900, MINI_RIGHT = 6860;
    static final double ARENA_LEFT = 11600, ARENA_RIGHT = 12560;
    static final double FLIP_LEFT = 7300, FLIP_RIGHT = 8300;

    private Level3() {}

    static Level build() {
        Level level = new Level("Vật lý đại cương", WIDTH, 150);
        double g = Level.GROUND_Y, t2 = Level.LOW_Y, t3 = Level.HIGH_Y;
        level.dawn = true;

        zone(level, "Sân trường lúc bình minh", 0, 2000);
        zone(level, "Phòng thí nghiệm Cơ học", 2000, 5800);
        zone(level, "Phòng thí nghiệm Điện từ", 5800, 9200);
        zone(level, "Hành lang lên mái", 9200, 10200);
        zone(level, "Mái nhà", 10200, WIDTH);
        level.arenaLeft = ARENA_LEFT;
        level.arenaRight = ARENA_RIGHT;
        level.exitX = 13150;

        // Floor: a well under the pendulums, and a gap between two roofs.
        level.ground.add(new Level.Span(-200, 4100));
        level.ground.add(new Level.Span(4650, 10900));
        level.ground.add(new Level.Span(11120, WIDTH + 200));
        paint(level, -200, 2000, Level.GroundKind.BRICK);
        paint(level, 2000, 10200, Level.GroundKind.LAB_FLOOR);
        paint(level, 10200, WIDTH + 200, Level.GroundKind.ROOF);

        prop(level, Level.PropKind.LAMP, 300, 0);
        prop(level, Level.PropKind.BENCH, 460, 0);
        platform(level, 600, 1000, t2, Level.PlatformKind.SHED_ROOF);
        prop(level, Level.PropKind.BIKES, 760, 1);
        prop(level, Level.PropKind.PHUONG, 1260, 0);
        platform(level, 1140, 1360, t3, Level.PlatformKind.BRANCH);
        coin(level, 1420, t3 - 30);                                  // off the tip of the branch
        prop(level, Level.PropKind.BANG_LANG, 1700, 0);
        prop(level, Level.PropKind.LAMP, 1880, 0);

        facade(level, Level.FacadeKind.LAB, 2000, 10200);
        level.conveyors.add(new Level.Conveyor(2300, 2800, -130));   // against you
        platform(level, 2950, 3150, t2, Level.PlatformKind.LAB_BENCH);
        platform(level, 3060, 3260, t3, Level.PlatformKind.SHELF);
        coin(level, 3250, t3 - 40);                                   // at the far end of the high shelf
        platform(level, 3580, 3780, 200, Level.PlatformKind.SHELF);   // only a spring reaches this
        coin(level, 3700, 160);
        level.conveyors.add(new Level.Conveyor(4780, 5300, 180));    // with you
        platform(level, 5000, 5200, t2, Level.PlatformKind.LAB_BENCH);
        checkpoint(level, 5600, "Điểm danh 1");

        // Newton's cradle right after the first roll call: shelves either side to shoot from (the swings reach them).
        platform(level, 5990, 6140, t2, Level.PlatformKind.SHELF);
        platform(level, 6620, 6770, t2, Level.PlatformKind.SHELF);

        level.gravityFlips.add(new Level.Span(FLIP_LEFT, FLIP_RIGHT));
        ceiling(level, FLIP_LEFT - 40, FLIP_LEFT + 460);
        ceiling(level, FLIP_LEFT + 540, FLIP_RIGHT + 40);
        coin(level, FLIP_LEFT + 740, 206);                            // on the ceiling side
        checkpoint(level, 8600, "Điểm danh 2");
        platform(level, 8900, 9100, t2, Level.PlatformKind.LAB_BENCH);
        platform(level, 9300, 9460, t2, Level.PlatformKind.LAB_BENCH);
        platform(level, 9640, 9840, 200, Level.PlatformKind.SHELF);
        coin(level, 9740, 160);                                       // spring up to the top shelf

        prop(level, Level.PropKind.WATER_TANK, 10420, 0);
        prop(level, Level.PropKind.ANTENNA, 10620, 0);
        level.winds.add(new Level.Conveyor(10300, 11500, -110));     // a headwind
        prop(level, Level.PropKind.WATER_TANK, 11300, 1);
        checkpoint(level, 11450, "Điểm danh 3");
        prop(level, Level.PropKind.ANTENNA, 12780, 0);
        prop(level, Level.PropKind.WATER_TANK, 13000, 0);

        backdrop(level, Level.Backdrop.C_BLOCK, 600, 0);
        backdrop(level, Level.Backdrop.D_BLOCK, 1500, 1);
        backdrop(level, Level.Backdrop.C_LOW, 10800, 0);
        backdrop(level, Level.Backdrop.C1_BLOCK, 12200, 0);

        double[][] orbs = {
            {4370, 330},                                    // between the two pendulums
            {11010, 380},                                   // over the gap between the roofs
            {9560, 300},                                    // up from the corridor bench
        };
        level.spawner = start -> {
            List<Entity> list = new ArrayList<>();
            for (double[] o : orbs) list.add(new ParryOrb(o[0], o[1]));
            for (Level.Conveyor c : level.conveyors) list.add(new Level3Gadgets.ConveyorArrows(c));
            list.add(new Level3Gadgets.Spring(3500, g));
            list.add(new Level3Gadgets.Spring(9560, g));
            list.add(new Level3Gadgets.Spring(10820, g));
            list.add(new Level3Gadgets.Pendulum(4250, Level3Art.CEILING_Y, 190, 0.55, 1.7, 0));
            list.add(new Level3Gadgets.Pendulum(4500, Level3Art.CEILING_Y, 190, 0.55, 1.7, 2.0));
            list.add(new Level3Gadgets.Magnet(7060, 300, false));
            list.add(new Level3Gadgets.Magnet(9900, 330, true));
            list.add(new Level3Gadgets.FlipField(FLIP_LEFT, FLIP_RIGHT, Level3Art.CEILING_Y));
            Level3Enemies.add(list, start);
            return list;
        };
        for (double fx : new double[]{1900, 10300}) level.foreground.add(new Level.Prop(Level.PropKind.BUSH, fx, (int) fx % 2));
        return level;
    }

    private static void ceiling(Level level, double left, double right) {
        level.ceilings.add(new Level.Platform(left, right, Level3Art.CEILING_Y, Level.PlatformKind.BALCONY));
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
