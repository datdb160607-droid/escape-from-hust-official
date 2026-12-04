import java.awt.Font;
import java.awt.image.BufferedImage;
import java.util.Random;

// Scenery added for Màn 3
final class Level3Art {
    private static final int PX = CampusArt.PX, H = CampusArt.H, GROUND = CampusArt.GROUND;
    static final double CEILING_Y = 150;
    private static final int CEIL = (int) (CEILING_Y / PX);
    static final int TUBE = 0xF2F6FF;          // fluorescent tubes: stay bright

    private Level3Art() {}

    static BufferedImage dawnSky() {
        BufferedImage img = new BufferedImage(Screen.WIDTH / PX, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        for (int y = 0; y < H; y++) {
            double k = Math.min(1, y / 220.0);
            int c = k < 0.5 ? CampusArt.lerp(0x2E3A6E, 0xC4607A, k * 2) : CampusArt.lerp(0xC4607A, 0xFFC27A, (k - 0.5) * 2);
            p.hline(0, y, img.getWidth(), c);
        }
        // The sun coming up over the city.
        int sx = img.getWidth() - 120, sy = 196;
        p.blob(sx, sy, 46, 46, 0xFFD27A);
        p.blob(sx, sy, 38, 38, 0xFFE9B0);
        Random r = new Random(4);
        for (int i = 0; i < 12; i++) p.dot(r.nextInt(img.getWidth()), r.nextInt(60), 0xC8D2F0);
        p.done();
        return img;
    }

    static BufferedImage dawn(BufferedImage day, double brightness) {
        int w = day.getWidth(), h = day.getHeight();
        int[] px = day.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < px.length; i++) {
            int a = px[i] >>> 24;
            if (a == 0) continue;
            int rgb = px[i] & 0xFFFFFF;
            if (rgb == TUBE || rgb == Level2Art.LAMP_BULB) continue;
            int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
            int nr = (int) Math.min(255, r * brightness * 1.06 + 14), ng = (int) (g * brightness * 0.9), nb = (int) (b * brightness * 0.78);
            px[i] = (a << 24) | (nr << 16) | (ng << 8) | nb;
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, px, 0, w);
        return out;
    }

    static void labFloorColumn(CampusArt.P p, int x) {
        p.dot(x, GROUND, 0x8A9096);
        p.dot(x, GROUND + 1, 0x6E747A);
        for (int y = GROUND + 2; y < H; y++) {
            boolean seam = (y - GROUND - 2) % 12 == 0 || x % 24 == 0;
            p.dot(x, y, seam ? 0xA9B0B6 : ((x / 24 + (y - GROUND) / 12) % 2 == 0 ? 0xCDD3D8 : 0xC2C9CF));
        }
    }

    static void roofColumn(CampusArt.P p, int x) {
        p.dot(x, GROUND, 0xB9B9B3);
        p.dot(x, GROUND + 1, 0x8C8C86);
        for (int y = GROUND + 2; y < H; y++) {
            int c = (x * 5 + y * 3) % 23 == 0 ? 0x8E8E88 : 0x9C9C96;
            if (y == GROUND + 14) c = 0x7A7A74;
            p.dot(x, y, c);
        }
    }

    static void conveyor(CampusArt.P p, int l, int r) {
        p.rect(l, GROUND - 2, r - l, 8, 0x2A2D33);
        p.rect(l, GROUND - 2, r - l, 2, 0x4A4F58);
        for (int x = l + 4; x < r - 4; x += 10) p.blob(x, GROUND + 3, 2.5, 2.5, 0x6E747A);
        p.rect(l - 3, GROUND - 4, 4, 12, 0xF3C309);
        p.rect(r - 1, GROUND - 4, 4, 12, 0xF3C309);
    }

    static void labBench(CampusArt.P p, int l, int r, int top) {
        p.rect(l, top, r - l, GROUND - top, 0x5A6470);
        p.rect(l, top, r - l, 4, 0x2A2D33);
        p.rect(l + 3, top + 8, (r - l) / 2 - 5, GROUND - top - 12, 0x6E7884);
        p.rect((l + r) / 2 + 2, top + 8, (r - l) / 2 - 5, GROUND - top - 12, 0x6E7884);
        Random rnd = new Random(l);
        for (int x = l + 6; x < r - 8; x += 12 + rnd.nextInt(8)) {
            int kind = rnd.nextInt(3);
            if (kind == 0) { p.rect(x, top - 8, 4, 8, 0xCFE8F2); p.rect(x, top - 4, 4, 4, 0x6CC8E8); }
            else if (kind == 1) { p.blob(x + 2, top - 4, 4, 4, 0xCFE8F2); p.rect(x + 1, top - 12, 2, 6, 0xCFE8F2); p.blob(x + 2, top - 3, 3, 2, 0xE86A9A); }
            else { p.rect(x, top - 5, 7, 5, 0x3C4148); p.dot(x + 2, top - 3, 0x5CFF7A); }
        }
    }

    static void shelf(CampusArt.P p, int l, int r, int top) {
        p.rect(l, top, r - l, 3, 0x8A9096);
        p.rect(l, top + 3, r - l, 1, 0x5C636C);
        for (int x = l + 4; x < r - 4; x += 30) for (int i = 0; i < 5; i++) p.rect(x + i, top + 4, 1, 5 - i, 0x5C636C);
        Random rnd = new Random(l * 7L);
        for (int x = l + 3; x < r - 6; x += 9 + rnd.nextInt(6)) p.rect(x, top - 6 - rnd.nextInt(4), 5, 6 + rnd.nextInt(4), new int[]{0xCD1628, 0x2F64C8, 0xE2B24E, 0xCFE8F2}[rnd.nextInt(4)]);
    }

    static void waterTank(CampusArt.P p, int x) {
        int top = GROUND - 90;
        for (int i = -16; i <= 16; i += 16) p.rect(x + i - 1, GROUND - 40, 3, 40, 0x5C636C);
        p.rect(x - 28, top, 56, 52, 0xD8D8D2);
        p.rect(x - 28, top, 56, 4, 0xB9B9B3);
        for (int y = top + 10; y < top + 50; y += 10) p.hline(x - 28, y, 56, 0xC4C4BE);
        p.rect(x + 22, top, 6, 52, 0xB0B0AA);
    }

    static void antenna(CampusArt.P p, int x) {
        p.rect(x - 1, GROUND - 120, 3, 120, 0x5C636C);
        for (int i = 0; i < 4; i++) p.hline(x - 10 + i * 2, GROUND - 110 + i * 14, 21 - i * 4, 0x5C636C);
        p.blob(x, GROUND - 124, 3, 3, 0xE84A3A);
    }

    static void ceilingHoles(CampusArt.P p, Level level) {
        for (Level.Span zone : level.gravityFlips) {
            for (double wx = zone.left(); wx < zone.right(); wx += PX) {
                boolean covered = false;
                for (Level.Platform c : level.ceilings) if (wx >= c.left() && wx <= c.right()) covered = true;
                if (covered) continue;
                int x = (int) (wx / PX);
                p.rect(x, 0, 1, CEIL, 0x1A1C22);
                p.dot(x, CEIL - 1, 0xE84A3A);
            }
        }
    }

    static void labFacade(CampusArt.P p, int l, int r, Font font12) {
        Random rnd = new Random(l * 13L);
        // Back wall.
        p.rect(l, CEIL, r - l, GROUND - CEIL, 0xDCE3E6);
        for (int y = CEIL + 8; y < GROUND; y += 8) p.hline(l, y, r - l, 0xCDD5D9);
        p.rect(l, GROUND - 30, r - l, 30, 0x9AA6AE);
        // Windows onto the dawn, chalkboards and cabinets along the wall.
        String[] formulas = {"F = ma", "E = mc²", "v = s/t", "p = mv", "W = F·s", "a = F/m", "F = kx", "F = qvB"};
        int i = 0;
        for (int x = l + 20; x < r - 80; x += 150 + rnd.nextInt(40), i++) {
            switch (i % 3) {
                case 0 -> {
                    p.rect(x, CEIL + 22, 60, 46, 0x8A9096);
                    for (int y = 0; y < 42; y++) p.hline(x + 2, CEIL + 24 + y, 56, CampusArt.lerp(0xC4607A, 0xFFC27A, y / 42.0));
                    p.vline(x + 30, CEIL + 22, 46, 0x8A9096);
                }
                case 1 -> {
                    p.rect(x, CEIL + 20, 78, 46, 0x6B4A32);
                    p.rect(x + 3, CEIL + 23, 72, 40, 0x2F4F3A);
                    p.text(formulas[i % formulas.length], x + 8, CEIL + 40, font12, 0xEDEDE2);
                    p.text(formulas[(i + 3) % formulas.length], x + 8, CEIL + 56, font12, 0xB9C2B4);
                }
                default -> {
                    p.rect(x, GROUND - 74, 44, 44, 0xB4BCC4);
                    p.rect(x + 2, GROUND - 72, 19, 40, 0xC9D0D6);
                    p.rect(x + 23, GROUND - 72, 19, 40, 0xC9D0D6);
                    p.dot(x + 20, GROUND - 52, 0x5C636C);
                    p.dot(x + 24, GROUND - 52, 0x5C636C);
                    p.text("!", x + 19, GROUND - 78, font12, 0xF3C309);
                }
            }
        }
        // Ceiling slab, pipes and fluorescent tubes.
        p.rect(l, 0, r - l, CEIL, 0x6E747A);
        p.rect(l, CEIL - 4, r - l, 4, 0x4A4F58);
        p.rect(l, CEIL - 1, r - l, 1, 0x2A2D33);
        p.rect(l, CEIL + 4, r - l, 3, 0x9AA2AA);
        for (int x = l + 30; x < r; x += 90) {
            p.rect(x, CEIL + 2, 30, 3, 0x5C636C);
            p.rect(x + 2, CEIL + 5, 26, 2, TUBE);
        }
        for (int x = l; x < r; x += 36) p.rect(x, 0, 2, CEIL - 4, 0x5C636C);
    }
}
