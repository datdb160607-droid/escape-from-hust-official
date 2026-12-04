import java.awt.Font;
import java.awt.image.BufferedImage;
import java.util.Random;

// Procedural pixel art for the tutorial lecture hall, in the same layer format as CampusArt
final class LectureHallArt {
    private static final int PX = CampusArt.PX, H = CampusArt.H, GROUND = CampusArt.GROUND;
    static final int WALL = 0xEDE3C8, WALL_SHADE = 0xDCCFAE, WAINSCOT = 0x8B5E3C, WAINSCOT_DARK = 0x6E482C;
    static final int CEILING = 0x5B4636, CEILING_DARK = 0x45342A, BEAM = 0x3A2C22;
    static final int FLOOR = 0xA8743F, FLOOR_DARK = 0x8E5F31, FLOOR_LIGHT = 0xBC8650;
    static final int BOARD = 0x2F4F3A, BOARD_DARK = 0x243E2D, CHALK = 0xEDEDE2, CHALK_DIM = 0xB9C2B4;
    static final int DESK = 0x9B6A3F, DESK_DARK = 0x7A512F, DESK_LIGHT = 0xB98352, SEAT = 0x5C3B23;

    private final Level level;
    private final Font font12;

    private LectureHallArt(Level level, Font font12) {
        this.level = level;
        this.font12 = font12.deriveFont(12f);
    }

    static CampusArt.Layers build(Level level, GameAssets assets) {
        LectureHallArt art = new LectureHallArt(level, assets.pixelFont);
        return new CampusArt.Layers(CampusArt.gpu(art.wall()), CampusArt.gpu(new BufferedImage(1400, H, BufferedImage.TYPE_INT_ARGB)),
            CampusArt.gpu(art.windows()), CampusArt.gpu(art.seating()), CampusArt.gpu(art.near()),
            CampusArt.gpu(art.frontRow()));
    }

    private int layerWidth(double factor) {
        return (int) Math.ceil(((level.width - Screen.WIDTH) * factor + Screen.WIDTH) / PX) + 8;
    }

    private BufferedImage wall() {
        BufferedImage img = new BufferedImage(Screen.WIDTH / PX, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        p.rect(0, 0, img.getWidth(), H, WALL);
        for (int y = 0; y < H; y += 6) p.hline(0, y, img.getWidth(), WALL_SHADE);
        p.rect(0, 0, img.getWidth(), 18, CEILING);
        p.rect(0, 18, img.getWidth(), 2, CEILING_DARK);
        p.rect(0, 176, img.getWidth(), H - 176, WAINSCOT);
        p.rect(0, 176, img.getWidth(), 3, WAINSCOT_DARK);
        for (int x = 0; x < img.getWidth(); x += 24) p.vline(x, 179, H - 179, WAINSCOT_DARK);
        p.done();
        return img;
    }

    private BufferedImage windows() {
        double f = CampusArt.FAR_FACTOR + 0.13;
        int width = layerWidth(f);
        BufferedImage img = new BufferedImage(width, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        Random r = new Random(3);
        for (int x = 20; x < width; x += 120) {
            int w = 64, top = 30, h = 92;
            p.rect(x - 4, top - 4, w + 8, h + 8, 0xF6F2E4);
            for (int y = 0; y < h; y++) p.hline(x, top + y, w, CampusArt.lerp(0x9ED4F0, 0xDDF0F7, y / (double) h));
            for (int i = 0; i < 5; i++)
                p.shadedBlob(x + r.nextInt(w), top + h - 10 - r.nextInt(30), 12 + r.nextInt(8), 10 + r.nextInt(6),
                    CampusArt.LEAF, CampusArt.LEAF_LIGHT, CampusArt.LEAF_HI);
            p.rect(x, top + h - 6, w, 6, CampusArt.LEAF_DARK);
            p.rect(x + w / 2 - 1, top, 3, h, 0xF6F2E4);
            p.rect(x, top + h / 2 - 1, w, 3, 0xF6F2E4);
            p.rect(x - 6, top + h + 4, w + 12, 4, 0xD8D0BC);       // sill
            // Hide the window shapes outside the wall area (above ceiling / below wainscot).
        }
        p.rect(0, 0, width, 20, CampusArt.lerp(CEILING, CEILING, 0));
        p.done();
        return img;
    }

    private BufferedImage seating() {
        double f = CampusArt.MID_FACTOR + 0.2;
        int width = layerWidth(f);
        BufferedImage img = new BufferedImage(width, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        for (int x = 0; x < width; x += 210) {
            // Pillar.
            p.rect(x, 20, 16, GROUND - 20, 0xE4D8BA);
            p.rect(x + 12, 20, 4, GROUND - 20, WALL_SHADE);
            // Ceiling fan.
            int fx = x + 105;
            p.rect(fx, 20, 2, 16, BEAM);
            p.rect(fx - 26, 36, 54, 3, 0x6A5544);
            p.rect(fx - 4, 34, 10, 7, BEAM);
            // Hanging lamp.
            p.rect(fx + 60, 20, 1, 22, BEAM);
            p.rect(fx + 54, 42, 14, 5, 0xF6F2E4);
        }
        // Raked rows of desks.
        for (int row = 0; row < 3; row++) {
            int top = 188 + row * 15;
            int shade = CampusArt.darken(DESK, 0.75 + row * 0.08);
            for (int x = row * 13; x < width; x += 38) {
                p.rect(x, top, 34, 4, shade);
                p.rect(x + 2, top + 4, 30, 10, CampusArt.darken(shade, 0.8));
                p.rect(x + 6, top - 8, 22, 8, CampusArt.darken(SEAT, 0.9 + row * 0.05));
            }
        }
        p.done();
        return img;
    }

    private BufferedImage near() {
        int width = (int) Math.ceil(level.width / PX) + 8;
        BufferedImage img = new BufferedImage(width, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        for (Level.Sign sign : level.signs) chalkboard(p, sign);
        for (Level.Platform platform : level.platforms) platform(p, platform);
        // Floorboards.
        for (int x = 0; x < width; x++) {
            if (!level.groundUnder(x * PX)) {
                for (int y = GROUND; y < H; y++) p.dot(x, y, y < GROUND + 5 ? 0x4A3324 : 0x1E1612);
                continue;
            }
            p.dot(x, GROUND, FLOOR_LIGHT);
            p.dot(x, GROUND + 1, FLOOR_DARK);
            for (int y = GROUND + 2; y < H; y++) {
                int plank = (y - GROUND - 2) / 7;
                boolean seam = (y - GROUND - 2) % 7 == 0 || (x + plank * 23) % 48 == 0;
                int c = seam ? FLOOR_DARK : ((x / 48 + plank) % 3 == 0 ? FLOOR_LIGHT : FLOOR);
                p.dot(x, y, y > H - 10 ? CampusArt.darken(c, 0.85) : c);
            }
        }
        // Gaps in the floor: "under repair" tape.
        for (Level.Span pit : level.pits()) {
            int l = (int) (pit.left() / PX), r = (int) (pit.right() / PX);
            for (int x = l - 6; x < r + 6; x++) {
                int c = ((x / 4) % 2 == 0) ? CampusArt.SAFETY_YELLOW : CampusArt.INK;
                if (x < l || x >= r) p.rect(x, GROUND - 14, 1, 3, c);
            }
            p.rect(l - 7, GROUND - 16, 2, 16, 0x5A5A5A);
            p.rect(r + 5, GROUND - 16, 2, 16, 0x5A5A5A);
        }
        p.done();
        return img;
    }

    private void chalkboard(CampusArt.P p, Level.Sign sign) {
        int widest = 0;
        for (String line : sign.lines()) widest = Math.max(widest, p.textWidth(line, font12));
        int w = Math.max(120, widest + 20), h = 16 + sign.lines().length * 15;
        int cx = (int) Math.round(sign.x() / PX), l = cx - w / 2, top = 34;
        p.rect(l - 4, top - 4, w + 8, h + 8, DESK_DARK);
        p.rect(l - 3, top - 3, w + 6, 1, DESK_LIGHT);
        p.rect(l, top, w, h, BOARD);
        Random r = new Random(cx);
        for (int i = 0; i < w / 4; i++) p.rect(l + r.nextInt(w - 6), top + r.nextInt(h - 2), 5, 1, BOARD_DARK);
        for (int i = 0; i < sign.lines().length; i++) {
            String line = sign.lines()[i];
            p.text(line, cx - p.textWidth(line, font12) / 2, top + 17 + i * 15, font12, i == 0 ? CHALK : CHALK_DIM);
        }
        p.rect(l + 6, top + h + 4, w - 12, 2, 0xC9BB9B);                  // chalk ledge
        p.rect(l + 14, top + h + 2, 6, 2, CHALK);
    }

    private void platform(CampusArt.P p, Level.Platform platform) {
        int l = (int) Math.round(platform.left() / PX), r = (int) Math.round(platform.right() / PX);
        int top = (int) Math.round(platform.y() / PX), w = r - l;
        switch (platform.kind()) {
            case DESK -> {
                p.rect(l, top, w, 4, DESK_LIGHT);
                p.rect(l, top + 4, w, 2, DESK_DARK);
                p.rect(l + 3, top + 6, w - 6, 20, DESK);
                p.rect(l + 3, top + 6, w - 6, 2, DESK_DARK);
                p.rect(l + 4, top + 26, 3, GROUND - top - 26, DESK_DARK);
                p.rect(r - 7, top + 26, 3, GROUND - top - 26, DESK_DARK);
                p.rect(l + 10, top - 6, 18, 6, 0xF4F1E6);                   // open book
                p.rect(l + 18, top - 6, 2, 6, 0xC9C4B6);
            }
            case BOOKSTACK -> {
                int[] colours = {0xCD1628, 0x2F6DB5, 0x3E9C5A, 0xF3C309, 0x8E4FC8, 0xE0532A};
                int y = GROUND;
                for (int i = 0; y > top; i++) {
                    int bh = Math.min(6, y - top);
                    int inset = (i * 7) % 5;
                    p.rect(l + inset, y - bh, w - inset * 2, bh, colours[i % colours.length]);
                    p.rect(l + inset, y - bh, w - inset * 2, 1, 0xF4F1E6);
                    y -= bh;
                }
            }
            case SHELF -> {
                // Wall-mounted bookshelf on brackets: walk under it, jump onto it.
                int[] colours = {0xCD1628, 0x2F6DB5, 0x3E9C5A, 0xF3C309, 0x8E4FC8};
                for (int bx = l + 4, i = 0; bx < r - 6; bx += 5, i++) {
                    int bh = 12 - (i * 3) % 5;
                    p.rect(bx, top - bh, 4, bh, colours[i % colours.length]);
                    p.rect(bx, top - bh, 4, 1, 0xF4F1E6);
                }
                p.rect(l, top, w, 4, DESK_LIGHT);
                p.rect(l, top + 4, w, 3, DESK_DARK);
                for (int bx = l + 10; bx < r - 6; bx += 60) {
                    for (int i = 0; i < 10; i++) p.rect(bx + i, top + 7, 2, 10 - i, 0x5A5A5A); // bracket
                }
            }
            case PODIUM -> {
                p.rect(l, top, w, 5, DESK_LIGHT);
                p.rect(l, top + 5, w, GROUND - top - 5, DESK);
                for (int y = top + 12; y < GROUND; y += 14) p.hline(l + 6, y, w - 12, DESK_DARK);
                p.rect(l + w / 2 - 12, top + 20, 24, 24, 0xF3C309);       // HUST plaque
                p.rect(l + w / 2 - 10, top + 22, 20, 20, CampusArt.HUST_RED);
                p.blob(l + w / 2, top + 32, 5, 5, CampusArt.HUST_YELLOW);
            }
            default -> { }
        }
    }

    private BufferedImage frontRow() {
        int width = layerWidth(CampusArt.FOREGROUND_FACTOR);
        BufferedImage img = new BufferedImage(width, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        for (Level.Prop prop : level.foreground) {
            int x = (int) Math.round(((prop.x() - Screen.WIDTH / 2.0) * CampusArt.FOREGROUND_FACTOR + Screen.WIDTH / 2.0) / PX);
            p.rect(x - 70, H - 40, 140, 6, 0x3A2C22);
            p.rect(x - 64, H - 34, 128, 34, 0x2A2019);
        }
        p.done();
        return img;
    }
}
