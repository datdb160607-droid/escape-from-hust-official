// Màn 1 "Nhập môn Lập trình"
final class Level1 {
    static final double WIDTH = 13700;
    static final double ARENA_LEFT = 10800;
    static final double ARENA_RIGHT = 11760;

    private Level1() {}

    static Level build() {
        Level level = new Level("Nhập môn Lập trình", WIDTH, 150);
        double g = Level.GROUND_Y, t2 = Level.LOW_Y, t3 = Level.HIGH_Y;

        zone(level, "Cổng Trần Đại Nghĩa", 0, 1600);
        zone(level, "Đường phượng · khu nhà D", 1600, 4400);
        zone(level, "Thư viện Tạ Quang Bửu", 4400, 7600);
        zone(level, "Dãy nhà C", 7600, 10800);
        zone(level, "Quảng trường C1", 10800, 11760);
        zone(level, "Đường ra cổng Parabol", 11760, WIDTH);
        level.arenaLeft = 10800;
        level.arenaRight = 11760;
        level.exitX = 13250;

        // Ground with road-works pits.
        level.ground.add(new Level.Span(-200, 2060));
        level.ground.add(new Level.Span(2240, 3880));
        level.ground.add(new Level.Span(4060, 9260));
        level.ground.add(new Level.Span(9440, WIDTH + 200));

        prop(level, Level.PropKind.STALL, 60, 0);
        prop(level, Level.PropKind.STALL, 330, 1);
        prop(level, Level.PropKind.LAMP, 520, 0);
        prop(level, Level.PropKind.GATE_SIGN, 640, 0);
        platform(level, 890, 1000, t2, Level.PlatformKind.BOOTH_ROOF);
        // Long motorbike shed (tier 2), then a flame-tree branch (tier 3) with a point off its tip.
        prop(level, Level.PropKind.PHUONG, 1190, 0);
        platform(level, 1080, 1720, t2, Level.PlatformKind.SHED_ROOF);
        prop(level, Level.PropKind.BIKES, 1300, 0);
        prop(level, Level.PropKind.BIKES, 1540, 1);
        prop(level, Level.PropKind.PHUONG, 1780, 1);
        platform(level, 1660, 1840, t3, Level.PlatformKind.BRANCH);
        coin(level, 1905, t3 - 24);

        platform(level, 1900, 1990, t2, Level.PlatformKind.PLANTER);
        prop(level, Level.PropKind.BARRIER, 2040, 0);
        prop(level, Level.PropKind.CONE, 2012, 0);
        prop(level, Level.PropKind.BARRIER, 2262, 0);
        facade(level, Level.FacadeKind.D_BLOCK, 2300, 3500);
        platform(level, 2300, 3500, t2, Level.PlatformKind.BALCONY);
        platform(level, 2420, 2780, t3, Level.PlatformKind.BALCONY);
        platform(level, 3020, 3380, t3, Level.PlatformKind.BALCONY);
        coin(level, 2900, t3 - 70);                               // double-jump up between the balconies
        prop(level, Level.PropKind.BENCH, 2600, 0);
        prop(level, Level.PropKind.BENCH, 3200, 1);
        prop(level, Level.PropKind.PHUONG, 3560, 2);
        // Covered walkway over the second pit.
        platform(level, 3640, 4320, t2, Level.PlatformKind.WALKWAY_ROOF);
        prop(level, Level.PropKind.BARRIER, 3860, 0);
        prop(level, Level.PropKind.BARRIER, 4082, 0);
        prop(level, Level.PropKind.CONE, 4110, 0);
        prop(level, Level.PropKind.BANG_LANG, 4260, 0);
        checkpoint(level, 4420, "Điểm danh 1");

        prop(level, Level.PropKind.WILLOW, 4560, 0);
        prop(level, Level.PropKind.BENCH, 4700, 1);
        platform(level, 4760, 5040, t2, Level.PlatformKind.WALKWAY_ROOF);
        prop(level, Level.PropKind.PALM, 4980, 0);
        facade(level, Level.FacadeKind.LIBRARY, 5100, 6200);
        platform(level, 5100, 6200, t2, Level.PlatformKind.PODIUM_ROOF);
        platform(level, 5450, 5850, t3, Level.PlatformKind.BALCONY);
        coin(level, 6000, t3 - 60);                               // leap off the ledge, land on the podium
        prop(level, Level.PropKind.PALM, 6280, 1);
        checkpoint(level, 6360, "Điểm danh 2");                   // right before the mini-boss
        // Mini-boss clearing (6400-7360).
        platform(level, 6560, 6670, t2, Level.PlatformKind.PLANTER);
        prop(level, Level.PropKind.XA_CU, 6880, 1);
        platform(level, 6760, 7000, t3, Level.PlatformKind.BRANCH);
        platform(level, 7090, 7200, t2, Level.PlatformKind.PLANTER);
        prop(level, Level.PropKind.WILLOW, 7440, 0);

        prop(level, Level.PropKind.XA_CU, 7740, 0);
        facade(level, Level.FacadeKind.C_BLOCK, 8000, 9200);
        platform(level, 8000, 9200, t2, Level.PlatformKind.BALCONY);
        platform(level, 8100, 8440, t3, Level.PlatformKind.BALCONY);
        platform(level, 8545, 8600, t3 - 10, Level.PlatformKind.AC_UNIT);
        platform(level, 8700, 9100, t3, Level.PlatformKind.BALCONY);
        coin(level, 8572, t3 - 52);                               // on top of the AC unit
        prop(level, Level.PropKind.BENCH, 8300, 1);
        prop(level, Level.PropKind.BENCH, 8900, 0);
        prop(level, Level.PropKind.BARRIER, 9240, 0);
        prop(level, Level.PropKind.CONE, 9212, 0);
        prop(level, Level.PropKind.BARRIER, 9462, 0);
        // Walkway with a pocket between two planters: drop through the roof to reach the point.
        platform(level, 9520, 10300, t2, Level.PlatformKind.WALKWAY_ROOF);
        platform(level, 9790, 9870, t2, Level.PlatformKind.PLANTER);
        platform(level, 9990, 10070, t2, Level.PlatformKind.PLANTER);
        coin(level, 9930, g - 34);
        prop(level, Level.PropKind.LAMP, 10380, 0);
        prop(level, Level.PropKind.XA_CU, 10480, 1);
        prop(level, Level.PropKind.PHUONG, 10640, 0);
        checkpoint(level, 10760, "Điểm danh 3");

        prop(level, Level.PropKind.FLAGPOLE, 10900, 0);
        prop(level, Level.PropKind.STONE, 11420, 0);
        prop(level, Level.PropKind.BENCH, 11080, 1);
        prop(level, Level.PropKind.BENCH, 11730, 0);

        prop(level, Level.PropKind.PHUONG, 11900, 1);
        prop(level, Level.PropKind.BENCH, 12060, 0);
        prop(level, Level.PropKind.BANG_LANG, 12260, 0);
        prop(level, Level.PropKind.LAMP, 12420, 0);
        prop(level, Level.PropKind.XA_CU, 12620, 0);
        prop(level, Level.PropKind.PHUONG, 12900, 2);
        prop(level, Level.PropKind.PARABOL_GATE, level.exitX, 0);
        prop(level, Level.PropKind.HEDGE, 13560, 0);

        // Buildings further back.
        backdrop(level, Level.Backdrop.DORM, 260, 0);
        backdrop(level, Level.Backdrop.D35_BLOCK, 1100, 0);
        backdrop(level, Level.Backdrop.D_BLOCK, 4000, 1);
        backdrop(level, Level.Backdrop.LAKE, 4700, 0);
        backdrop(level, Level.Backdrop.LAKE, 6800, 1);
        backdrop(level, Level.Backdrop.C_BLOCK, 7700, 1);
        backdrop(level, Level.Backdrop.C_BLOCK, 9900, 2);
        backdrop(level, Level.Backdrop.C1_BLOCK, 11280, 0);
        backdrop(level, Level.Backdrop.C_LOW, 12150, 0);
        backdrop(level, Level.Backdrop.C_LOW, 12900, 1);

        // Pink "=" orbs: parry chains over pits, up the tiers and as shortcuts.
        double[][] orbs = {
            {1040, 300},                                   // booth roof → shed roof
            {2105, 345}, {2195, 335},                       // over the first pit
            {2840, 230}, {2960, 230},                       // across the gap between the D balconies
            {3935, 405}, {4015, 400},                       // under the walkway, over the second pit
            {4560, 395}, {4680, 335}, {4810, 275}, {4940, 215}, // stairway up past the walkway to the podium
            {6210, 300}, {6330, 240},                       // off the podium towards the clearing
            {9300, 360}, {9400, 345},                       // over the third pit
            {12200, 380}, {12330, 320}, {12460, 380},       // a last bounce on the way out
        };
        level.spawner = start -> {
            java.util.List<Entity> list = new java.util.ArrayList<>();
            for (double[] o : orbs) list.add(new ParryOrb(o[0], o[1]));
            Level1Enemies.add(list, start);
            return list;
        };

        for (double fx : new double[]{1950, 4620, 6300, 7560, 12500}) {
            level.foreground.add(new Level.Prop(Level.PropKind.BUSH, fx, (int) fx % 2));
        }
        return level;
    }

    private static void zone(Level level, String name, double left, double right) {
        level.zones.add(new Level.Zone(name, left, right));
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
