import java.awt.Font;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

// Thầy GOAT's office: one screen
final class GoatRoom {
    private static final int PX = CampusArt.PX, H = CampusArt.H, GROUND = CampusArt.GROUND;
    static final double DESK_LEFT = 330, DESK_RIGHT = 630;
    static final double SHELF_LEFT_END = 200, SHELF_RIGHT_START = 760;

    private GoatRoom() {}

    static Level build() {
        Level level = new Level("Phòng thầy GOAT", Screen.WIDTH, 110);
        level.theme = Level.Theme.GOAT_OFFICE;
        level.ground.add(new Level.Span(0, Screen.WIDTH));
        // Bookcases: two shelves each. The desk top is a third ledge in the middle.
        level.platforms.add(new Level.Platform(20, SHELF_LEFT_END, Level.LOW_Y, Level.PlatformKind.SHELF));
        level.platforms.add(new Level.Platform(20, 172, Level.HIGH_Y, Level.PlatformKind.SHELF));
        level.platforms.add(new Level.Platform(SHELF_RIGHT_START, 940, Level.LOW_Y, Level.PlatformKind.SHELF));
        level.platforms.add(new Level.Platform(788, 940, Level.HIGH_Y, Level.PlatformKind.SHELF));
        level.platforms.add(new Level.Platform(DESK_LEFT, DESK_RIGHT, Level.LOW_Y, Level.PlatformKind.SHELF));
        level.zones.add(new Level.Zone("Phòng thầy GOAT", 0, Screen.WIDTH));
        level.arenaLeft = 0;
        level.arenaRight = Screen.WIDTH;
        level.respawnsOverride = 0;
        level.connectionsRoute = false;
        level.spawner = start -> List.of(new GoatBoss());
        return level;
    }

    static CampusArt.Layers art(Level level, GameAssets assets) {
        Font font12 = assets.pixelFont.deriveFont(12f);
        Font small = assets.smallPixelFont.deriveFont(8f);
        int w = Screen.WIDTH / PX + 8;
        BufferedImage empty = new BufferedImage(w, H, BufferedImage.TYPE_INT_ARGB);
        return new CampusArt.Layers(CampusArt.gpu(wall(font12, small)), CampusArt.gpu(new BufferedImage(1400, H, BufferedImage.TYPE_INT_ARGB)),
            CampusArt.gpu(empty), CampusArt.gpu(empty), CampusArt.gpu(furniture(font12, small)), CampusArt.gpu(empty));
    }

    private static BufferedImage wall(Font font12, Font small) {
        BufferedImage img = new BufferedImage(Screen.WIDTH / PX, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        int w = img.getWidth();
        p.rect(0, 0, w, H, 0xEFE2C2);
        for (int x = 0; x < w; x += 10) p.vline(x, 0, 150, 0xE6D6B0);
        p.rect(0, 0, w, 14, 0x4A3222);
        p.rect(0, 14, w, 3, 0x6B4A32);
        p.rect(0, 150, w, GROUND - 150, 0x6B4A32);
        p.rect(0, 150, w, 3, 0x8A6244);
        for (int x = 0; x < w; x += 30) {
            p.rect(x + 3, 157, 24, GROUND - 162, 0x5C3E2A);
            p.rect(x + 4, 158, 22, 1, 0x7A5638);
        }
        // Tall window behind the desk, with the campus outside.
        int wx = w / 2 - 70, wy = 24, ww = 140, wh = 100;
        p.rect(wx - 4, wy - 4, ww + 8, wh + 8, 0x4A3222);
        for (int y = 0; y < wh; y++) p.hline(wx, wy + y, ww, CampusArt.lerp(0x78BFEA, 0xD6EEF5, y / (double) wh));
        p.shadedBlob(wx + 30, wy + 84, 28, 20, CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT);
        p.shadedBlob(wx + 110, wy + 80, 32, 24, CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT);
        p.rect(wx + 50, wy + 50, 40, 50, CampusArt.WHITE_WALL);
        for (int i = 0; i < 3; i++) p.rect(wx + 54 + i * 12, wy + 58, 8, 8, CampusArt.GLASS);
        p.vline(wx + ww / 2, wy, wh, 0x4A3222);
        p.hline(wx, wy + wh / 2, ww, 0x4A3222);
        // Heavy red curtains.
        for (int side = -1; side <= 1; side += 2) {
            int cx = side < 0 ? wx - 18 : wx + ww + 2;
            p.rect(cx, wy - 8, 16, wh + 22, CampusArt.HUST_RED_DARK);
            for (int i = 0; i < 4; i++) p.vline(cx + 2 + i * 4, wy - 8, wh + 22, CampusArt.HUST_RED);
        }
        // Framed diplomas.
        for (int i = 0; i < 2; i++) {
            int fx = 116 + i * 30, fy = 40;
            p.rect(fx, fy, 22, 28, 0xB98352);
            p.rect(fx + 2, fy + 2, 18, 24, 0xFBF8EE);
            p.rect(fx + 5, fy + 6, 12, 1, 0x8A8070);
            p.rect(fx + 5, fy + 10, 12, 1, 0x8A8070);
            p.blob(fx + 11, fy + 19, 3, 3, CampusArt.HUST_RED);
        }
        p.rect(w - 168, 40, 22, 28, 0xB98352);
        p.rect(w - 166, 42, 18, 24, 0xFBF8EE);
        p.text("PhD", w - 164, 56, small, 0x2A2D33);
        // A wall clock.
        p.blob(w - 128, 56, 12, 12, 0x4A3222);
        p.blob(w - 128, 56, 10, 10, 0xFBF8EE);
        p.vline(w - 128, 49, 7, 0x2A2D33);
        p.hline(w - 128, 56, 5, 0x2A2D33);
        p.done();
        return img;
    }

    private static BufferedImage furniture(Font font12, Font small) {
        int w = Screen.WIDTH / PX + 8;
        BufferedImage img = new BufferedImage(w, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        // Red carpet with a gold border.
        p.rect(0, GROUND, w, H - GROUND, 0x7A2228);
        p.rect(0, GROUND, w, 2, 0xC9A23A);
        for (int x = 0; x < w; x += 16) p.rect(x + 4, GROUND + 10, 8, 2, 0x8E2E34);
        bookcase(p, 10, 100, (int) (Level.HIGH_Y / PX), (int) (Level.LOW_Y / PX), new Random(1), false);
        bookcase(p, (int) (SHELF_RIGHT_START / PX), 470, (int) (Level.HIGH_Y / PX), (int) (Level.LOW_Y / PX), new Random(2), true);
        // The huge teacher's desk.
        int dl = (int) (DESK_LEFT / PX), dr = (int) (DESK_RIGHT / PX), top = (int) (Level.LOW_Y / PX);
        p.rect(dl - 4, top, dr - dl + 8, 6, 0x5A3A24);
        p.rect(dl - 4, top, dr - dl + 8, 2, 0x8A6244);
        p.rect(dl, top + 6, dr - dl, GROUND - top - 6, 0x6B4A32);
        for (int i = 0; i < 3; i++) {
            int px = dl + 8 + i * ((dr - dl - 16) / 3);
            p.rect(px, top + 12, (dr - dl - 16) / 3 - 6, GROUND - top - 18, 0x5C3E2A);
            p.rect(px + 2, top + 14, (dr - dl - 16) / 3 - 10, 1, 0x7A5638);
        }
        // Name plate.
        int cx = (dl + dr) / 2;
        p.rect(cx - 34, top + 16, 68, 14, 0xC9A23A);
        p.rect(cx - 32, top + 18, 64, 10, 0x2A2224);
        int tw = p.textWidth("THẦY GOAT", font12);
        p.text("THẦY GOAT", cx - tw / 2, top + 27, font12, 0xF3D36A);
        // Things on the desk: paper stacks, a laptop, a mug.
        for (int i = 0; i < 3; i++) p.rect(dl + 6, top - 4 - i * 3, 18, 3, i % 2 == 0 ? 0xFBF8EE : 0xE8E2D0);
        p.rect(dr - 30, top - 8, 22, 2, 0x3C4148);
        p.rect(dr - 28, top - 20, 18, 12, 0x5C636C);
        p.rect(dr - 27, top - 19, 16, 10, 0x8EC8F0);
        p.rect(dr - 44, top - 8, 7, 8, 0xFBF8EE);
        p.dot(dr - 36, top - 6, 0xFBF8EE);
        p.done();
        return img;
    }

    private static void bookcase(CampusArt.P p, int left, int right, int high, int low, Random r, boolean mirror) {
        int top = high - 52;
        p.rect(left, top, right - left, GROUND - top, 0x5A3A24);
        p.rect(left + 3, top + 3, right - left - 6, GROUND - top - 6, 0x3E281A);
        // Shelf boards at the two platform heights, plus one more up top.
        int[] boards = {top + 3, high, low};
        for (int b : boards) {
            p.rect(left, b, right - left, 4, 0x8A6244);
            p.rect(left, b, right - left, 1, 0xA8784E);
        }
        // Books between the boards.
        int[][] rows = {{top + 7, high}, {high + 4, low}, {low + 4, GROUND}};
        int[] colours = {0xCD1628, 0x2F64C8, 0x3E9A58, 0xE2B24E, 0x9B6BC8, 0xEDE3C8, 0x23304A};
        for (int[] row : rows) {
            int x = left + 5;
            while (x < right - 8) {
                int bw = 4 + r.nextInt(4), bh = Math.max(6, row[1] - row[0] - 4 - r.nextInt(8));
                if (r.nextInt(9) == 0) { x += 6; continue; }
                int c = colours[r.nextInt(colours.length)];
                p.rect(x, row[1] - bh, bw, bh, c);
                p.rect(x, row[1] - bh + 3, bw, 1, CampusArt.darken(c, 0.75));
                x += bw + 1;
            }
        }
    }
}
