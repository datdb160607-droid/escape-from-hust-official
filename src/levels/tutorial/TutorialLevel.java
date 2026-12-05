import java.util.ArrayList;
import java.util.List;

// The short tutorial before Màn 1: a lecture hall where chalkboards teach each move in order
final class TutorialLevel {
    static final double WIDTH = 6680;

    private TutorialLevel() {}

    static Level build() {
        Level level = new Level("Hướng dẫn", WIDTH, 140);
        level.theme = Level.Theme.LECTURE_HALL;
        level.practice = true;
        double t2 = Level.LOW_Y, t3 = Level.HIGH_Y;
        level.zones.add(new Level.Zone("Giảng đường · Hướng dẫn", 0, WIDTH));

        level.ground.add(new Level.Span(-200, 2200));
        level.ground.add(new Level.Span(2520, 4350));
        level.ground.add(new Level.Span(4950, WIDTH + 200));

        // 1. Run, jump, double jump; climb tier 2 then tier 3.
        sign(level, 330, "{LEFT} {RIGHT} : chạy    {JUMP} : nhảy", "{JUMP} lần nữa trên không: NHẢY ĐÔI");
        platform(level, 600, 720, t2, Level.PlatformKind.DESK);
        platform(level, 830, 1100, t3, Level.PlatformKind.SHELF);
        platform(level, 1180, 1280, t2, Level.PlatformKind.BOOKSTACK);
        // 2. Duck under paper planes.
        sign(level, 1450, "↓ : cúi người", "Cúi xuống để né máy bay giấy!");
        // 3. Dash across a wide gap.
        sign(level, 2020, "{DASH} : lướt (dash)", "Nhảy, nhảy đôi rồi lướt qua khe");
        // 4. Drop down from a platform.
        sign(level, 2760, "{DOWN} + {JUMP} : nhảy xuống khỏi bục", "");
        platform(level, 2900, 3000, t2, Level.PlatformKind.DESK);
        platform(level, 3060, 3360, t3, Level.PlatformKind.SHELF);
        // 5. Shoot.
        sign(level, 3560, "{SHOOT} : bắn    {SWAP} : đổi vũ khí", "Bắn vỡ tấm bia!");
        // 6. Parry: first on one orb over safe floor, then a chain over a gap too wide to jump.
        sign(level, 4110, "PARRY: nhảy ({JUMP}) vào vật HỒNG", "→ nảy lên, +1 thẻ, được nhảy lại");
        sign(level, 4660, "Đang bay thì bấm {JUMP} khi chạm vật hồng.", "Bấm {JUMP} liên tục để nảy qua khe!");
        // 7. Special move.
        sign(level, 5160, "{SPECIAL} : chiêu đặc biệt (tốn 1 thẻ)", "Đủ 5 thẻ: chiêu CƯỜNG HÓA!");
        // 8. Lock and aim.
        sign(level, 5760, "Giữ {LOCK} : đứng yên, ngắm 8 hướng", "Bắn rơi chiếc đồng hồ!");
        sign(level, 6360, "Hết giờ học!", "Vào thi thôi →");

        for (double fx : new double[]{900, 2700, 4150, 6000}) {
            level.foreground.add(new Level.Prop(Level.PropKind.BUSH, fx, 0));
        }

        level.spawner = start -> {
            List<Entity> list = new ArrayList<>();
            list.add(new TutorialProps.PlaneLauncher(1900, Level.GROUND_Y));
            TutorialProps.TargetBoard target = new TutorialProps.TargetBoard(3820, Level.GROUND_Y);
            list.add(target);
            list.add(new TutorialProps.Barrier(3930, target));
            list.add(new ParryOrb(4180, Level.GROUND_Y - 135));                 // practice, over the floor
            list.add(new ParryOrb(4450, Level.GROUND_Y - 130));
            list.add(new ParryOrb(4620, Level.GROUND_Y - 135));
            list.add(new ParryOrb(4790, Level.GROUND_Y - 130));
            list.add(new ParryOrb(5080, Level.GROUND_Y - 125));                 // spare, for more cards
            list.add(new TutorialProps.HardExam(5480, Level.GROUND_Y));
            TutorialProps.WallClock clock = new TutorialProps.WallClock(6120, Level.GROUND_Y - 280);
            list.add(clock);
            list.add(new TutorialProps.Barrier(6210, clock));
            list.add(new TutorialProps.ExitDoor(6520));
            return list;
        };
        return level;
    }

    private static void sign(Level level, double x, String line1, String line2) {
        level.signs.add(new Level.Sign(x, 0, line2.isEmpty() ? new String[]{Controls.text(line1)} : new String[]{Controls.text(line1), Controls.text(line2)}));
    }

    private static void platform(Level level, double left, double right, double y, Level.PlatformKind kind) {
        level.platforms.add(new Level.Platform(left, right, y, kind));
    }
}
