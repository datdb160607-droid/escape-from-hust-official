import java.util.ArrayList;
import java.util.List;

// The geometry and scenery of one side-scrolling level, in logical units
final class Level {
    static final double GROUND_Y = 470;
    static final double LOW_Y = GROUND_Y - 100;
    static final double HIGH_Y = GROUND_Y - 206;
    static final double FALL_Y = Screen.HEIGHT + 120;

    // Box kinds reach the ground and block the hero from the side; the rest are overhead ledges
    enum PlatformKind {
        PLANTER(true), CAR(true), BOOTH_ROOF(true), SHED_ROOF(false), AWNING(false), WALKWAY_ROOF(false),
        BRANCH(false), DESK(true), BOOKSTACK(true), SHELF(false), PODIUM(true),
        BALCONY(false),
        AC_UNIT(false),
        PODIUM_ROOF(false),
        TEMPORARY(false),
        CLOTHESLINE(false),
        BLEACHER(false),
        FLOODLIGHT_TOP(false),
        LAB_BENCH(true);

        final boolean box;

        PlatformKind(boolean box) {
            this.box = box;
        }
    }

    // Which art set draws the level
    enum Theme { CAMPUS, LECTURE_HALL, GOAT_OFFICE }

    // A chalkboard with instructions (tutorial), drawn into the near layer
    record Sign(double x, double width, String[] lines) {}

    // One-way platform: solid from above, passable from below and by dropping down
    record Platform(double left, double right, double y, PlatformKind kind) {
        boolean under(double x, double halfWidth) {
            return x + halfWidth > left && x - halfWidth < right;
        }
    }

    record Span(double left, double right) {}

    record Zone(String name, double left, double right) {}

    record Checkpoint(double x, String label) {}

    record Coin(double x, double y) {}

    // Scenery drawn by CampusArt
    enum PropKind {
        PHUONG, XA_CU, BANG_LANG, WILLOW, PALM, BENCH, LAMP, STALL, GATE_SIGN, SLIDING_GATE,
        CONE, BARRIER, BIKES, STONE, PARABOL_GATE, FOUNTAIN, FLAGPOLE, HEDGE, BUSH,
        FLOODLIGHT,
        HALL_SIGN,
        WATER_TANK, ANTENNA
    }

    record Prop(PropKind kind, double x, int variant) {}

    // A building or landmark in the middle parallax layer, centred on worldX when in view
    enum Backdrop { D35_BLOCK, D_BLOCK, LIBRARY, LAKE, C_BLOCK, C1_BLOCK, C_LOW, DORM, SPORTS_HALL }

    record Scenery(Backdrop kind, double worldX, int variant) {}

    // A building front in the gameplay layer; its balconies are platforms
    enum FacadeKind { D_BLOCK, C_BLOCK, LIBRARY, DORM, STANDS, SPORTS_HALL, LAB }

    // How the ground is paved along a stretch (levels other than Màn 1 list theirs)
    enum GroundKind { STREET, BRICK, LAKESIDE, PLAZA, TRACK, COURT, LAB_FLOOR, ROOF }

    record GroundPaint(double left, double right, GroundKind kind) {}

    record Facade(FacadeKind kind, double left, double right) {}

    final String name;
    final double width;
    final double startX;
    final List<Span> ground = new ArrayList<>();
    final List<Platform> platforms = new ArrayList<>();
    final List<Zone> zones = new ArrayList<>();
    final List<Checkpoint> checkpoints = new ArrayList<>();
    final List<Coin> coins = new ArrayList<>();
    final List<Prop> props = new ArrayList<>();
    final List<Prop> foreground = new ArrayList<>();
    final List<Scenery> backdrops = new ArrayList<>();
    final List<Sign> signs = new ArrayList<>();
    final List<Facade> facades = new ArrayList<>();
    Theme theme = Theme.CAMPUS;
    boolean night;
    boolean rain;
    boolean dawn;
    final List<Span> puddles = new ArrayList<>();
    final List<Span> water = new ArrayList<>();
    final List<GroundPaint> groundPaints = new ArrayList<>();
    final List<Platform> ceilings = new ArrayList<>();
    final List<Span> gravityFlips = new ArrayList<>();
    // Màn 3: conveyor belts on the floor: span and speed (positive moves right)
    record Conveyor(double left, double right, double speed) {}
    final List<Conveyor> conveyors = new ArrayList<>();
    final List<Conveyor> winds = new ArrayList<>();

    boolean flippedAt(double x) {
        for (Span s : gravityFlips) if (x >= s.left() && x <= s.right()) return true;
        return false;
    }

    double conveyorAt(double x) {
        for (Conveyor c : conveyors) if (x >= c.left() && x <= c.right()) return c.speed();
        return 0;
    }

    double windAt(double x) {
        for (Conveyor c : winds) if (x >= c.left() && x <= c.right()) return c.speed();
        return 0;
    }

    Audio.Song music = Audio.Song.RUN;
    java.util.function.DoubleFunction<List<Entity>> spawner = start -> List.of();
    boolean practice;
    double arenaLeft;
    double arenaRight;
    double exitX;
    int respawnsOverride = -1;
    boolean connectionsRoute = true;

    Level(String name, double width, double startX) {
        this.name = name;
        this.width = width;
        this.startX = startX;
    }

    boolean inPuddle(double x) {
        for (Span s : puddles) if (x >= s.left() && x <= s.right()) return true;
        return false;
    }

    boolean waterAt(double x) {
        for (Span s : water) if (x >= s.left() && x <= s.right()) return true;
        return false;
    }

    boolean groundUnder(double x) {
        for (Span span : ground) {
            if (x >= span.left() - 6 && x <= span.right() + 6) {
                return true;
            }
        }
        return false;
    }

    boolean safeGround(double x, double halfWidth) {
        for (Span span : ground) {
            if (x - halfWidth - 40 >= span.left() && x + halfWidth + 40 <= span.right()) {
                return true;
            }
        }
        return false;
    }

    Platform landingPlatform(double x, double halfWidth, double prevFeet, double nextFeet, Platform ignored) {
        Platform best = null;
        for (Platform platform : platforms) {
            if (platform == ignored || !platform.under(x, halfWidth)) {
                continue;
            }
            if (prevFeet <= platform.y() + 0.5 && nextFeet >= platform.y()) {
                if (best == null || platform.y() < best.y()) {
                    best = platform;
                }
            }
        }
        return best;
    }

    Zone zoneAt(double x) {
        for (Zone zone : zones) {
            if (x >= zone.left() && x < zone.right()) {
                return zone;
            }
        }
        return zones.isEmpty() ? null : zones.get(zones.size() - 1);
    }

    List<Span> pits() {
        List<Span> pits = new ArrayList<>();
        for (int i = 0; i + 1 < ground.size(); i++) {
            pits.add(new Span(ground.get(i).right(), ground.get(i + 1).left()));
        }
        return pits;
    }
}
