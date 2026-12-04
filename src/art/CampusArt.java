import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

// Procedural pixel art of the HUST campus
final class CampusArt {
    static final int PX = 2;                       // logical units per art pixel
    static final int H = Screen.HEIGHT / PX;       // 270 art pixels tall
    static final int GROUND = (int) (Level.GROUND_Y / PX); // 235

    static final double CLOUD_FACTOR = 0.08;
    static final double FAR_FACTOR = 0.22;
    static final double MID_FACTOR = 0.5;
    static final double FOREGROUND_FACTOR = 1.3;

    // The finished layers
    record Layers(BufferedImage sky, BufferedImage clouds, BufferedImage far, BufferedImage mid,
                  BufferedImage near, BufferedImage foreground) {}

    static final int SKY_TOP = 0x78BFEA, SKY_LOW = 0xD6EEF5;
    static final int CLOUD = 0xFFFFFF, CLOUD_SHADE = 0xDDE9F1, CLOUD_DARK = 0xC5D7E4;
    static final int FAR_CITY = 0xAEC6D5, FAR_CITY_DARK = 0x9DB8C9, FAR_WINDOW = 0xC6D8E3;
    static final int FAR_TREE = 0x86AD98, FAR_TREE_DARK = 0x77A08A;
    static final int MID_TREE = 0x4E8A5A, MID_TREE_DARK = 0x3F7A4C, MID_TREE_LIGHT = 0x65A06B;
    static final int LEAF_DARK = 0x2D5C39, LEAF = 0x3E7C46, LEAF_LIGHT = 0x5AA257, LEAF_HI = 0x8AC66A;
    static final int FLAME = 0xE8452C, FLAME_LIGHT = 0xF57A3E, FLAME_DARK = 0xB92D1E, FERN = 0x74B651;
    static final int LILAC = 0x9B6BC8, LILAC_LIGHT = 0xBE93E0, LILAC_DARK = 0x744BA5;
    static final int WILLOW = 0x7DBA5B, WILLOW_LIGHT = 0xA4D274, WILLOW_DARK = 0x5E9A45;
    static final int TRUNK = 0x6B4E38, TRUNK_DARK = 0x4F392A, WHITEWASH = 0xF1EFE4;
    static final int BRICK = 0xB4523B, BRICK_DARK = 0x9C4430, MORTAR = 0x84392A, BRICK_LIGHT = 0xC46448;
    static final int KERB = 0xC8C6BE, KERB_DARK = 0xA3A19A, GRASS = 0x5E9C48, GRASS_DARK = 0x4B843B;
    static final int ASPHALT = 0x56595F, ASPHALT_DARK = 0x4A4D53, ROAD_LINE = 0xE6E4DA;
    static final int PAVEMENT = 0xC9C2B4, PAVEMENT_DARK = 0xB2AB9D;
    static final int STONE_TILE = 0xB9B7AF, STONE_TILE_DARK = 0xA19F97;
    static final int OCHRE = 0xE2B24E, OCHRE_DARK = 0xC8973A, OCHRE_DEEP = 0xA77A2B;
    static final int WHITE_WALL = 0xF1EEE6, WHITE_SHADE = 0xD9D5CB, WHITE_DEEP = 0xBDB8AC;
    static final int CREAM = 0xEDE3C8, CREAM_SHADE = 0xD5C9A9;
    static final int GLASS = 0x5D7F92, GLASS_DARK = 0x445F70, GLASS_LIGHT = 0x8EB1C2;
    static final int SHUTTER = 0x4C7D5A, NAVY = 0x22385D, NAVY_LIGHT = 0x34507D;
    static final int CONCRETE = 0xB9B9B3, CONCRETE_DARK = 0x9C9C96, CONCRETE_DEEP = 0x7F7F7A;
    static final int HUST_RED = 0xCD1628, HUST_RED_DARK = 0x9E0F1E, HUST_YELLOW = 0xF3C309;
    static final int STONE = 0xDDDBD2, STONE_SHADE = 0xC3C0B6, STONE_DARK = 0xA4A197;
    static final int METAL = 0x3C4148, METAL_LIGHT = 0x5C636C, STEEL = 0x9AA2AA;
    static final int WOOD = 0x9B6A3F, WOOD_DARK = 0x7A512F, WOOD_LIGHT = 0xB98352;
    static final int WATER = 0x7FB7CF, WATER_DARK = 0x6AA3BD, WATER_LIGHT = 0xA9D3E3;
    static final int HOLE = 0x2A221D, DIRT = 0x6E5038, DIRT_DARK = 0x54402E;
    static final int ORANGE = 0xF08A24, SAFETY_YELLOW = 0xF2C230, INK = 0x24262B;

    private final Level level;
    private final Font font12;
    private final Font font8;

    private CampusArt(Level level, Font font12, Font font8) {
        this.level = level;
        this.font12 = font12.deriveFont(12f);
        this.font8 = font8.deriveFont(8f);
    }

    static Layers build(Level level, GameAssets assets) {
        CampusArt art = new CampusArt(level, assets.pixelFont, assets.smallPixelFont);
        if (level.dawn) {
            return new Layers(gpu(Level3Art.dawnSky()), gpu(Level3Art.dawn(art.clouds(), 0.95)),
                gpu(Level3Art.dawn(art.far(), 0.85)), gpu(Level3Art.dawn(art.mid(), 0.9)),
                gpu(Level3Art.dawn(art.near(), 0.97)), gpu(Level3Art.dawn(art.foreground(), 0.9)));
        }
        if (level.night) {
            // Night: a dark sky, rain clouds, everything else dimmed with windows and lamps lit.
            return new Layers(gpu(Level2Art.nightSky()), gpu(Level2Art.night(art.clouds(), 0.42, false)),
                gpu(Level2Art.night(art.far(), 0.5, true)), gpu(Level2Art.night(art.mid(), 0.55, true)),
                gpu(Level2Art.night(art.near(), 0.62, true)), gpu(Level2Art.night(art.foreground(), 0.5, false)));
        }
        return new Layers(gpu(art.sky()), gpu(art.clouds()), gpu(art.far()), gpu(art.mid()),
            gpu(art.near()), gpu(art.foreground()));
    }

    static BufferedImage gpu(BufferedImage source) {
        if (java.awt.GraphicsEnvironment.isHeadless()) return source;
        BufferedImage copy = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
            .getDefaultConfiguration().createCompatibleImage(source.getWidth(), source.getHeight(),
                java.awt.Transparency.TRANSLUCENT);
        Graphics2D g = copy.createGraphics();
        g.setComposite(java.awt.AlphaComposite.Src);
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return copy;
    }

    private int layerWidth(double factor) {
        return (int) Math.ceil(((level.width - Screen.WIDTH) * factor + Screen.WIDTH) / PX) + 8;
    }

    private static int layerX(double worldX, double factor) {
        return (int) Math.round(((worldX - Screen.WIDTH / 2.0) * factor + Screen.WIDTH / 2.0) / PX);
    }

    private static BufferedImage image(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    }

    static final class P {
        final BufferedImage img;
        final Graphics2D g;

        P(BufferedImage img) {
            this.img = img;
            this.g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        }

        void rect(int x, int y, int w, int h, int rgb) {
            if (w <= 0 || h <= 0) return;
            g.setColor(new Color(rgb));
            g.fillRect(x, y, w, h);
        }

        void dot(int x, int y, int rgb) {
            if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) img.setRGB(x, y, 0xFF000000 | rgb);
        }

        void hline(int x, int y, int w, int rgb) { rect(x, y, w, 1, rgb); }

        void vline(int x, int y, int h, int rgb) { rect(x, y, 1, h, rgb); }

        void blob(double cx, double cy, double rx, double ry, int rgb) {
            for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++)
                for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) {
                    double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry;
                    if (dx * dx + dy * dy <= 1) dot(x, y, rgb);
                }
        }

        void shadedBlob(double cx, double cy, double rx, double ry, int dark, int mid, int light) {
            for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++)
                for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) {
                    double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry;
                    double d = dx * dx + dy * dy;
                    if (d > 1) continue;
                    double lit = -dx * 0.45 - dy * 0.75;
                    int c = lit > 0.35 ? light : (lit < -0.25 || d > 0.82 && dy > 0 ? dark : mid);
                    dot(x, y, c);
                }
        }

        void text(String s, int x, int y, Font font, int rgb) {
            g.setFont(font);
            g.setColor(new Color(rgb));
            g.drawString(s, x, y);
        }

        int textWidth(String s, Font font) {
            FontMetrics m = g.getFontMetrics(font);
            return m.stringWidth(s);
        }

        void done() { g.dispose(); }
    }

    private BufferedImage sky() {
        BufferedImage img = image(Screen.WIDTH / PX, H);
        P p = new P(img);
        int bands = 9;
        int skyBottom = 200;
        for (int y = 0; y < H; y++) {
            double t = Math.min(1, y / (double) skyBottom);
            double band = Math.floor(t * bands) / bands;
            double next = Math.min(1, band + 1.0 / bands);
            double within = t * bands - Math.floor(t * bands);
            for (int x = 0; x < img.getWidth(); x++) {
                // Ordered dither between neighbouring bands keeps the gradient pixel-art.
                boolean step = within > BAYER[(y & 3) * 4 + (x & 3)];
                p.dot(x, y, lerp(SKY_TOP, SKY_LOW, step ? next : band));
            }
        }
        p.done();
        return img;
    }

    private static final double[] BAYER = {
        0.03, 0.53, 0.16, 0.66, 0.78, 0.28, 0.91, 0.41, 0.22, 0.72, 0.09, 0.59, 0.97, 0.47, 0.84, 0.34
    };

    private BufferedImage clouds() {
        BufferedImage img = image(layerWidth(CLOUD_FACTOR) + 240, H);
        P p = new P(img);
        Random r = new Random(11);
        for (int x = 20; x < img.getWidth() - 60; x += 110 + r.nextInt(120)) {
            int y = 18 + r.nextInt(70);
            int w = 40 + r.nextInt(50);
            cloud(p, x, y, w, r);
        }
        p.done();
        return img;
    }

    private void cloud(P p, int x, int y, int w, Random r) {
        int puffs = 3 + r.nextInt(3);
        for (int i = 0; i < puffs; i++) {
            double cx = x + w * (i + 0.5) / puffs;
            double ry = 6 + r.nextInt(7);
            p.blob(cx, y - ry * 0.3, w / (double) puffs * 0.8 + 3, ry, CLOUD);
        }
        p.rect(x + 2, y, w - 4, 5, CLOUD);
        p.rect(x + 4, y + 4, w - 8, 2, CLOUD_SHADE);
        p.rect(x + 8, y + 6, w - 16, 1, CLOUD_DARK);
    }

    private BufferedImage far() {
        int width = layerWidth(FAR_FACTOR);
        BufferedImage img = image(width, H);
        P p = new P(img);
        Random r = new Random(5);
        int base = GROUND - 2;
        for (int x = -10; x < width; ) {
            int w = 14 + r.nextInt(26);
            int h = 30 + r.nextInt(70);
            if (r.nextInt(5) == 0) h += 40; // occasional tall apartment tower
            int c = r.nextBoolean() ? FAR_CITY : FAR_CITY_DARK;
            p.rect(x, base - h, w, h, c);
            for (int wy = base - h + 4; wy < base - 8; wy += 6)
                for (int wx = x + 3; wx < x + w - 3; wx += 5)
                    if (r.nextInt(3) > 0) p.rect(wx, wy, 2, 2, FAR_WINDOW);
            if (r.nextInt(4) == 0) p.rect(x + w / 2, base - h - 6, 1, 6, c); // antenna
            x += w + r.nextInt(8);
        }
        // Distant tree line in front of the city.
        for (int x = 0; x < width; x++) {
            double n = Math.sin(x * 0.07) * 5 + Math.sin(x * 0.023 + 1.3) * 7 + Math.sin(x * 0.17) * 2;
            int top = (int) (base - 26 - n);
            p.rect(x, top, 1, H - top, FAR_TREE);
            if ((x + (int) n) % 9 < 3) p.dot(x, top, FAR_TREE_DARK);
        }
        p.rect(0, base + 8, width, H - base - 8, FAR_TREE_DARK);
        p.done();
        return img;
    }

    private BufferedImage mid() {
        int width = layerWidth(MID_FACTOR);
        BufferedImage img = image(width, H);
        P p = new P(img);
        int base = GROUND - 4;
        // Lakes first so buildings on the far shore sit behind them correctly.
        for (Level.Scenery s : level.backdrops) {
            int cx = layerX(s.worldX(), MID_FACTOR);
            switch (s.kind()) {
                case DORM -> dorm(p, cx, base);
                case D35_BLOCK -> slatBlock(p, cx, base);
                case D_BLOCK -> dBlock(p, cx, base, s.variant());
                case LIBRARY -> library(p, cx, base);
                case C_BLOCK -> cBlock(p, cx, base, s.variant());
                case C1_BLOCK -> c1Block(p, cx, base);
                case C_LOW -> cLow(p, cx, base, s.variant());
                case LAKE -> { }
                case SPORTS_HALL -> Level2Art.hallBackdrop(p, cx, base);
            }
        }
        // Tree line in front of the buildings' feet.
        Random r = new Random(21);
        for (int x = -10; x < width; x += 9 + r.nextInt(12)) {
            double rx = 8 + r.nextInt(10), ry = 7 + r.nextInt(8);
            p.shadedBlob(x, base - 6 - r.nextInt(8), rx, ry, MID_TREE_DARK, MID_TREE, MID_TREE_LIGHT);
        }
        p.rect(0, base - 4, width, H - base + 4, MID_TREE_DARK);
        for (Level.Scenery s : level.backdrops) {
            if (s.kind() == Level.Backdrop.LAKE) lake(p, layerX(s.worldX(), MID_FACTOR), base, s.variant());
        }
        p.done();
        return img;
    }

    private void dorm(P p, int cx, int base) {
        Random r = new Random(31);
        int w = 120, h = 104, x = cx - w / 2, y = base - h;
        p.rect(x, y, w, h, 0xE6DED2);
        p.rect(x + w - 10, y, 10, h, 0xCFC6B8);
        for (int f = 0; f < 7; f++) {
            int fy = y + 6 + f * 14;
            for (int c = 0; c < 6; c++) {
                int wx = x + 6 + c * 18;
                p.rect(wx, fy, 12, 8, GLASS);
                p.rect(wx - 1, fy + 8, 14, 2, 0xB7AFA2); // balcony
                if (r.nextInt(4) == 0) p.rect(wx + 2, fy + 5, 6, 3, r.nextBoolean() ? 0xD95C5C : 0x6C9BD2); // laundry
            }
        }
        p.rect(x - 2, y - 3, w + 4, 3, 0xB7AFA2);
    }

    private void slatBlock(P p, int cx, int base) {
        int w = 150, h = 92, x = cx - w / 2, y = base - h;
        p.rect(x, y, w, h, CONCRETE);
        p.rect(x, y, w, 4, CONCRETE_DARK);
        for (int f = 0; f < 5; f++) p.rect(x, y + 10 + f * 17, w, 7, GLASS_DARK);
        for (int sx = x + 2; sx < x + w - 2; sx += 4) p.rect(sx, y + 6, 2, h - 12, CONCRETE_DARK);
        p.rect(x + w - 8, y, 8, h, CONCRETE_DEEP);
        p.rect(x + 60, base - 14, 24, 14, GLASS_DARK);
    }

    private void dBlock(P p, int cx, int base, int variant) {
        Random r = new Random(40 + variant);
        int floors = 5, fh = 17, w = 230 + variant * 20, h = floors * fh + 8, x = cx - w / 2, y = base - h;
        p.rect(x, y, w, h, OCHRE);
        p.rect(x - 3, y - 4, w + 6, 4, WHITE_WALL);       // roof parapet
        p.rect(x - 3, y, w + 6, 1, WHITE_DEEP);
        for (int f = 0; f < floors; f++) {
            int fy = y + 6 + f * fh;
            for (int wx = x + 6; wx < x + w - 10; wx += 14) {
                p.rect(wx, fy, 9, 10, GLASS_DARK);
                boolean open = r.nextInt(3) == 0;
                p.rect(wx, fy, 2, 10, SHUTTER);
                p.rect(wx + 7, fy, 2, 10, SHUTTER);
                if (!open) p.rect(wx + 2, fy, 5, 10, SHUTTER);
                if (r.nextInt(6) == 0) p.rect(wx + 1, fy + 10, 3, 2, LEAF_LIGHT); // potted plant
            }
            p.rect(x, fy + 11, w, 2, WHITE_WALL);      // balcony rail
            p.rect(x, fy + 13, w, 1, OCHRE_DEEP);
        }
        for (int px = x; px <= x + w - 4; px += 42) p.rect(px, y, 4, h, WHITE_WALL); // pilasters
        p.rect(x + w - 6, y, 6, h, OCHRE_DARK);
        // Small blue and red banners.
        p.rect(x + 50, y + 10, 5, 18, 0x2F6DB5);
        p.rect(x + 130, y + 10, 5, 18, HUST_RED);
        p.rect(x + w / 2 - 12, base - 16, 24, 16, GLASS_DARK); // entrance
        p.rect(x + w / 2 - 14, base - 18, 28, 2, WHITE_WALL);
    }

    private void library(P p, int cx, int base) {
        Random r = new Random(77);
        int tw = 92, floors = 10, fh = 13, th = floors * fh, tx = cx - tw / 2, ty = base - th - 6;
        // Podium.
        int pw = 170, ph = 30, px = cx - pw / 2, py = base - ph;
        p.rect(px, py, pw, ph, WHITE_WALL);
        p.rect(px, py, pw, 6, NAVY);
        p.rect(px, py + 6, pw, 1, NAVY_LIGHT);
        for (int wx = px + 4; wx < px + pw - 6; wx += 10) p.rect(wx, py + 10, 7, 12, GLASS);
        p.rect(cx - 14, base - 18, 28, 18, GLASS_DARK);  // entrance
        p.rect(cx - 16, base - 20, 32, 2, WHITE_SHADE);
        // Tower.
        p.rect(tx, ty, tw, th, WHITE_WALL);
        p.rect(tx + tw - 7, ty, 7, th, WHITE_SHADE);
        for (int f = 1; f < floors - 1; f++) {
            int fy = ty + f * fh + 3;
            p.rect(tx + 4, fy, tw - 12, 6, GLASS);
            for (int mx = tx + 4; mx < tx + tw - 8; mx += 8) p.rect(mx, fy, 1, 6, WHITE_SHADE);
            if (r.nextInt(3) == 0) p.rect(tx + 6 + r.nextInt(tw - 20), fy + 1, 4, 2, GLASS_LIGHT);
        }
        p.rect(tx, ty + fh - 4, tw, 5, NAVY);              // top band
        p.rect(tx + 6, ty - 8, tw - 12, 8, WHITE_SHADE);  // recessed top storey
        for (int mx = tx + 9; mx < tx + tw - 12; mx += 7) p.rect(mx, ty - 6, 4, 4, GLASS_DARK);
        p.rect(tx - 4, ty - 10, tw + 8, 2, WHITE_DEEP);    // thin overhanging roof
        // Round badge above the entrance.
        p.blob(cx, py - 9, 7, 7, WHITE_WALL);
        p.blob(cx, py - 9, 6, 6, HUST_RED);
        p.blob(cx, py - 9, 3.2, 3.2, HUST_YELLOW);
        p.blob(cx, py - 9, 1.6, 1.6, HUST_RED);
    }

    private void lake(P p, int cx, int base, int variant) {
        int w = 260 + variant * 40, x = cx - w / 2, top = base - 14;
        p.rect(x, top, w, H - top, WATER);
        Random r = new Random(90 + variant);
        for (int i = 0; i < w / 6; i++) {
            int lx = x + r.nextInt(w - 10), ly = top + 3 + r.nextInt(H - top - 6);
            p.rect(lx, ly, 3 + r.nextInt(6), 1, r.nextBoolean() ? WATER_LIGHT : WATER_DARK);
        }
        p.rect(x, top - 2, w, 2, STONE_SHADE); // low stone edge
        p.rect(x, top, w, 1, WATER_DARK);
        // Weeping willows on the far bank.
        for (int i = 0; i < 3; i++) {
            int wx = x + 30 + i * (w - 60) / 2;
            p.rect(wx, top - 30, 2, 28, TRUNK_DARK);
            p.shadedBlob(wx, top - 34, 16, 10, WILLOW_DARK, WILLOW, WILLOW_LIGHT);
            for (int s = -14; s <= 14; s += 2) {
                int len = 12 + Math.abs(new Random(wx + s).nextInt(10));
                p.rect(wx + s, top - 30, 1, len, (s & 2) == 0 ? WILLOW : WILLOW_DARK);
            }
        }
    }

    private void cBlock(P p, int cx, int base, int variant) {
        Random r = new Random(60 + variant);
        int floors = 4, fh = 18, w = 260 + variant * 30, h = floors * fh + 6, x = cx - w / 2, y = base - h;
        int wall = variant == 1 ? CREAM : WHITE_WALL, shade = variant == 1 ? CREAM_SHADE : WHITE_SHADE;
        p.rect(x, y, w, h, wall);
        p.rect(x, y - 3, w, 3, shade);
        for (int f = 0; f < floors; f++) {
            int fy = y + 6 + f * fh;
            p.rect(x + 4, fy, w - 8, 7, GLASS);       // ribbon window
            for (int mx = x + 4; mx < x + w - 4; mx += 9) p.rect(mx, fy, 1, 7, shade);
            p.rect(x + 4, fy + 7, w - 8, 1, WHITE_DEEP);
            for (int i = 0; i < 4; i++) {
                if (r.nextInt(2) == 0) p.rect(x + 10 + r.nextInt(w - 30), fy + 8, 5, 4, 0xE4E4E0); // AC unit
            }
        }
        // Breeze-block lattice panel.
        int lx = x + w - 60, lw = 34;
        p.rect(lx, y + 4, lw, h - 8, shade);
        for (int gy = y + 6; gy < y + h - 6; gy += 4)
            for (int gx = lx + 2; gx < lx + lw - 2; gx += 4) p.rect(gx, gy, 2, 2, GLASS_DARK);
        // Vertical red banner.
        p.rect(x + 40, y + 6, 6, 34, HUST_RED);
        p.rect(x + 40, y + 40, 6, 2, HUST_RED_DARK);
        // Wave-shaped linking corridor roof on one side (inspired by the C1-C5 links).
        int corridorY = base - 30;
        for (int i = 0; i < 46; i++) {
            int wy = corridorY + (int) Math.round(Math.sin(i * 0.28) * 2);
            p.rect(x - 46 + i, wy, 1, 3, shade);
        }
        for (int cxp = x - 44; cxp < x; cxp += 12) p.rect(cxp, corridorY + 3, 2, base - corridorY - 3, WHITE_DEEP);
    }

    private void c1Block(P p, int cx, int base) {
        int floors = 4, fh = 20, w = 360, h = floors * fh + 8, x = cx - w / 2, y = base - h;
        p.rect(x, y, w, h, WHITE_WALL);
        p.rect(x + w - 10, y, 10, h, WHITE_SHADE);
        for (int f = 0; f < floors; f++) {
            int fy = y + 8 + f * fh;
            p.rect(x + 6, fy, w - 16, 8, GLASS);
            for (int mx = x + 6; mx < x + w - 10; mx += 10) p.rect(mx, fy, 1, 8, WHITE_SHADE);
            p.rect(x + 6, fy + 8, w - 16, 1, WHITE_DEEP);
            for (int ax = x + 20; ax < x + w - 20; ax += 37) p.rect(ax, fy + 9, 5, 4, 0xE4E4E0);
        }
        // Cantilevered canopy over the entrance.
        p.rect(cx - 40, base - 22, 80, 3, WHITE_DEEP);
        p.rect(cx - 30, base - 19, 60, 19, GLASS_DARK);
        // Roofline lettering.
        String name = "ĐẠI HỌC BÁCH KHOA HÀ NỘI";
        int tw = p.textWidth(name, font12);
        p.rect(cx - tw / 2 - 4, y - 16, tw + 8, 16, WHITE_SHADE);
        p.text(name, cx - tw / 2, y - 4, font12, HUST_RED);
        // Flagpole with the national flag.
        int fx = x + w - 40;
        p.rect(fx, y - 60, 1, 44, STEEL);
        p.rect(fx + 1, y - 60, 16, 11, 0xDA251D);
        star(p, fx + 9, y - 55, 0xFFDE00);
    }

    private void star(P p, int cx, int cy, int rgb) {
        p.rect(cx - 1, cy - 2, 2, 1, rgb);
        p.rect(cx - 3, cy - 1, 6, 1, rgb);
        p.rect(cx - 2, cy, 4, 1, rgb);
        p.rect(cx - 2, cy + 1, 1, 1, rgb);
        p.rect(cx + 1, cy + 1, 1, 1, rgb);
    }

    private void cLow(P p, int cx, int base, int variant) {
        int w = 200, h = 58, x = cx - w / 2, y = base - h;
        int wall = variant == 0 ? CREAM : OCHRE, shade = variant == 0 ? CREAM_SHADE : OCHRE_DARK;
        p.rect(x, y, w, h, wall);
        p.rect(x - 4, y - 10, w + 8, 10, 0xA7563F);           // red-tiled pitched roof
        for (int i = 0; i < 10; i++) p.rect(x - 4 + i, y - 10 + i / 2, 1, 10 - i / 2, 0x8E4733);
        p.rect(x - 4, y - 11, w + 8, 1, 0x8E4733);
        for (int f = 0; f < 3; f++)
            for (int wx = x + 8; wx < x + w - 10; wx += 16) {
                p.rect(wx, y + 6 + f * 17, 9, 10, GLASS);
                p.rect(wx, y + 16 + f * 17, 9, 1, WHITE_WALL);
            }
        p.rect(x + w - 6, y, 6, h, shade);
    }

    private BufferedImage near() {
        int width = (int) Math.ceil(level.width / PX) + 8;
        BufferedImage img = image(width, H);
        P p = new P(img);
        for (Level.Facade facade : level.facades) drawFacade(p, facade);
        Level3Art.ceilingHoles(p, level);
        // Props that stand behind platforms (trees, gates, buildings' awnings).
        for (Level.Prop prop : level.props) {
            if (isTall(prop.kind())) drawProp(p, prop);
        }
        for (Level.Platform platform : level.platforms) drawPlatform(p, platform);
        ground(p, width);
        for (Level.Prop prop : level.props) {
            if (!isTall(prop.kind())) drawProp(p, prop);
        }
        p.done();
        return img;
    }

    private static boolean isTall(Level.PropKind kind) {
        return switch (kind) {
            case PHUONG, XA_CU, BANG_LANG, WILLOW, PALM, PARABOL_GATE, FLAGPOLE, LAMP, STALL, FLOODLIGHT, HALL_SIGN, WATER_TANK, ANTENNA -> true;
            default -> false;
        };
    }

    private enum GroundStyle { STREET, BRICK, LAKESIDE, PLAZA, TRACK, COURT, LAB_FLOOR, ROOF }

    private GroundStyle groundStyle(double worldX) {
        for (Level.GroundPaint g : level.groundPaints) {
            if (worldX >= g.left() && worldX < g.right()) {
                return switch (g.kind()) {
                    case STREET -> GroundStyle.STREET;
                    case LAKESIDE -> GroundStyle.LAKESIDE;
                    case PLAZA -> GroundStyle.PLAZA;
                    case TRACK -> GroundStyle.TRACK;
                    case COURT -> GroundStyle.COURT;
                    case LAB_FLOOR -> GroundStyle.LAB_FLOOR;
                    case ROOF -> GroundStyle.ROOF;
                    default -> GroundStyle.BRICK;
                };
            }
        }
        if (!level.groundPaints.isEmpty()) return GroundStyle.BRICK;
        if (worldX < 470) return GroundStyle.STREET;
        if (worldX >= 4400 && worldX < 7600) return GroundStyle.LAKESIDE;
        if (worldX >= level.arenaLeft && worldX < level.arenaRight) return GroundStyle.PLAZA;
        return GroundStyle.BRICK;
    }

    private void ground(P p, int width) {
        for (int x = 0; x < width; x++) {
            double worldX = x * PX;
            if (!level.groundUnder(worldX)) {
                if (level.waterAt(worldX)) Level2Art.waterColumn(p, x);
                else pitColumn(p, x);
                continue;
            }
            switch (groundStyle(worldX)) {
                case TRACK -> Level2Art.trackColumn(p, x);
                case COURT -> Level2Art.courtColumn(p, x);
                case LAB_FLOOR -> Level3Art.labFloorColumn(p, x);
                case ROOF -> Level3Art.roofColumn(p, x);
                case STREET -> streetColumn(p, x);
                case LAKESIDE -> tileColumn(p, x, STONE_TILE, STONE_TILE_DARK, 10);
                case PLAZA -> brickColumn(p, x, true);
                default -> brickColumn(p, x, false);
            }
        }
        for (Level.Conveyor c : level.conveyors) Level3Art.conveyor(p, (int) (c.left() / PX), (int) (c.right() / PX));
        // Pit edges: broken paving and dirt walls.
        for (Level.Span pit : level.pits()) {
            if (level.waterAt((pit.left() + pit.right()) / 2)) continue;     // the lake has no dirt walls
            int l = (int) (pit.left() / PX), r = (int) (pit.right() / PX);
            p.rect(l - 2, GROUND, 3, H - GROUND, DIRT);
            p.rect(r - 1, GROUND, 3, H - GROUND, DIRT);
            p.rect(l - 4, GROUND - 1, 5, 2, KERB_DARK);
            p.rect(r - 1, GROUND - 1, 5, 2, KERB_DARK);
        }
    }

    private void kerbAndVerge(P p, int x) {
        p.dot(x, GROUND, KERB);
        p.dot(x, GROUND + 1, KERB);
        p.dot(x, GROUND + 2, KERB_DARK);
    }

    private void brickColumn(P p, int x, boolean plaza) {
        kerbAndVerge(p, x);
        int bw = plaza ? 10 : 8, bh = plaza ? 5 : 4;
        for (int y = GROUND + 3; y < H; y++) {
            int row = (y - GROUND - 3) / bh;
            int offset = (row % 2) * (bw / 2);
            boolean mortar = (y - GROUND - 3) % bh == 0 || (x + offset) % bw == 0;
            int c = mortar ? MORTAR : (((x + offset) / bw + row) % 5 == 0 ? BRICK_DARK
                : ((x + offset) / bw * 7 + row * 3) % 11 == 0 ? BRICK_LIGHT : BRICK);
            if (y > H - 10) c = darken(c, 0.82);
            p.dot(x, y, c);
        }
    }

    private void tileColumn(P p, int x, int tile, int line, int size) {
        kerbAndVerge(p, x);
        for (int y = GROUND + 3; y < H; y++) {
            boolean grout = (y - GROUND - 3) % size == 0 || x % (size * 2) == 0;
            p.dot(x, y, grout ? line : tile);
        }
    }

    private void streetColumn(P p, int x) {
        // Pavement strip, then the asphalt of Trần Đại Nghĩa street.
        kerbAndVerge(p, x);
        for (int y = GROUND + 3; y < GROUND + 16; y++) {
            boolean grout = (y - GROUND - 3) % 6 == 0 || x % 12 == 0;
            p.dot(x, y, grout ? PAVEMENT_DARK : PAVEMENT);
        }
        p.dot(x, GROUND + 16, KERB);
        p.dot(x, GROUND + 17, KERB_DARK);
        for (int y = GROUND + 18; y < H; y++) {
            int c = ((x * 7 + y * 13) % 17 == 0) ? ASPHALT_DARK : ASPHALT;
            if (y >= H - 9 && y < H - 7 && (x / 10) % 2 == 0) c = ROAD_LINE;
            p.dot(x, y, c);
        }
    }

    private void pitColumn(P p, int x) {
        for (int y = GROUND; y < H; y++) {
            p.dot(x, y, y < GROUND + 6 ? DIRT_DARK : HOLE);
        }
    }

    private void drawPlatform(P p, Level.Platform platform) {
        int l = (int) Math.round(platform.left() / PX), r = (int) Math.round(platform.right() / PX);
        int top = (int) Math.round(platform.y() / PX), w = r - l;
        switch (platform.kind()) {
            case PLANTER -> {
                // Brick planter box with shrubs on top.
                p.rect(l, top, w, GROUND - top, BRICK);
                for (int y = top + 3; y < GROUND; y += 4) {
                    int off = ((y - top) / 4) % 2 * 4;
                    p.hline(l, y, w, MORTAR);
                    for (int x = l + off; x < r; x += 8) p.vline(x, y - 3, 3, MORTAR);
                }
                p.rect(l - 1, top, w + 2, 3, KERB);
                p.rect(l - 1, top + 2, w + 2, 1, KERB_DARK);
                p.rect(r - 3, top + 3, 3, GROUND - top - 3, BRICK_DARK);
                for (int x = l + 2; x < r - 4; x += 7) p.shadedBlob(x + 3, top - 2, 4.5, 3, LEAF, LEAF_LIGHT, LEAF_HI);
                for (int x = l + 5; x < r - 4; x += 11) p.dot(x, top - 4, 0xF2D14B);
            }
            case CAR -> car(p, l, r, top, new Random(l).nextInt(4));
            case BOOTH_ROOF -> {
                p.rect(l + 3, top + 4, w - 6, GROUND - top - 4, CREAM);
                p.rect(l + 7, top + 10, w - 22, 12, GLASS);
                p.rect(l + 7, top + 10, w - 22, 1, GLASS_DARK);
                p.rect(r - 13, top + 10, 8, GROUND - top - 10, WOOD_DARK);
                p.rect(l, top, w, 4, 0x3E3A3A);           // dark roof slab
                p.rect(l, top + 3, w, 1, 0x2A2727);
                p.rect(r - 6, top + 4, 3, GROUND - top - 4, CREAM_SHADE);
            }
            case SHED_ROOF -> {
                // Motorbike shed: corrugated roof on thin posts.
                p.rect(l, top, w, 4, 0x6E8796);
                for (int x = l; x < r; x += 3) p.vline(x, top, 4, 0x587080);
                p.rect(l, top + 4, w, 1, 0x48606E);
                for (int x = l + 4; x < r; x += 50) p.rect(x, top + 5, 2, GROUND - top - 5, METAL_LIGHT);
                p.rect(r - 6, top + 5, 2, GROUND - top - 5, METAL_LIGHT);
            }
            case AWNING -> {
                p.rect(l, top, w, 5, WHITE_SHADE);
                p.rect(l, top + 4, w, 1, WHITE_DEEP);
                p.rect(l + 6, top + 5, 3, GROUND - top - 5, WHITE_WALL);
                p.rect(r - 9, top + 5, 3, GROUND - top - 5, WHITE_WALL);
                p.rect(l + 20, top + 12, w - 40, GROUND - top - 12, GLASS_DARK);
                p.rect(l + 20, top + 12, w - 40, 2, OCHRE_DARK);
            }
            case WALKWAY_ROOF -> {
                // Covered walkway with a gently waving roof edge.
                for (int x = l; x < r; x++) {
                    int wave = (int) Math.round(Math.sin((x - l) * 0.12) * 1.5);
                    p.rect(x, top, 1, 4, WHITE_WALL);
                    p.rect(x, top + 4, 1, 2 + wave + 1, WHITE_SHADE);
                }
                for (int x = l + 6; x < r - 4; x += 30) {
                    p.rect(x, top + 6, 3, GROUND - top - 6, WHITE_WALL);
                    p.rect(x + 2, top + 6, 1, GROUND - top - 6, WHITE_DEEP);
                }
            }
            case BALCONY -> {
                // Concrete slab with a railing: walk along it, jump up through it.
                for (int x = l; x < r; x += 6) p.rect(x, top - 8, 1, 8, WHITE_DEEP);
                p.rect(l, top - 9, w, 2, WHITE_WALL);
                p.rect(l, top, w, 4, WHITE_WALL);
                p.rect(l, top + 4, w, 2, WHITE_DEEP);
                p.rect(l, top + 6, w, 1, 0x8E8A80);
                for (int x = l + 8; x < r - 4; x += 40) {
                    for (int i = 0; i < 5; i++) p.rect(x + i, top + 6, 1, 5 - i, WHITE_DEEP); // bracket
                }
            }
            case AC_UNIT -> {
                p.rect(l, top, w, 10, 0xE4E4E0);
                p.rect(l, top, w, 1, 0xF4F4F0);
                p.rect(r - 2, top, 2, 10, 0xBDBDB8);
                p.blob(l + w / 2.0, top + 5, 3.5, 3.5, 0x9A9A96);
                for (int x = l + 2; x < r - 3; x += 3) p.vline(x, top + 2, 6, 0xC9C9C4);
                p.rect(l + 2, top + 10, 2, 4, METAL);
                p.rect(r - 4, top + 10, 2, 4, METAL);
            }
            case PODIUM_ROOF -> {
                p.rect(l, top, w, 4, WHITE_WALL);
                p.rect(l, top + 4, w, 6, NAVY);
                p.rect(l, top + 10, w, 1, NAVY_LIGHT);
            }
            case BRANCH -> {
                // A thick limb of the khaya tree behind it.
                p.rect(l, top, w, 5, TRUNK);
                p.rect(l, top + 4, w, 2, TRUNK_DARK);
                p.rect(l, top, w, 1, 0x86664A);
                for (int x = l + 6; x < r; x += 14) p.shadedBlob(x, top - 3, 6, 3.5, LEAF_DARK, LEAF, LEAF_LIGHT);
            }
            case CLOTHESLINE -> Level2Art.clotheslinePosts(p, l, r, top);
            case BLEACHER -> Level2Art.bleacher(p, l, r, top);
            case FLOODLIGHT_TOP -> Level2Art.floodlightTop(p, l, r, top);
            case LAB_BENCH -> Level3Art.labBench(p, l, r, top);
            case SHELF -> Level3Art.shelf(p, l, r, top);
            default -> { }
        }
    }

    private static final int T2 = (int) Math.round(Level.LOW_Y / PX);    // 185
    private static final int T3 = (int) Math.round(Level.HIGH_Y / PX);   // 132

    private void drawFacade(P p, Level.Facade facade) {
        int l = (int) Math.round(facade.left() / PX), r = (int) Math.round(facade.right() / PX);
        switch (facade.kind()) {
            case D_BLOCK -> dFacade(p, l, r);
            case C_BLOCK -> cFacade(p, l, r);
            case LIBRARY -> libraryFacade(p, l, r);
            case DORM -> Level2Art.dormFacade(p, l, r);
            case STANDS -> Level2Art.standsFacade(p, l, r);
            case SPORTS_HALL -> Level2Art.hallFacade(p, l, r, font12);
            case LAB -> Level3Art.labFacade(p, l, r, font12);
        }
    }

    private void shutterWindows(P p, int l, int r, int top, int bottom, Random rnd) {
        int h = bottom - top - 12;
        for (int x = l + 8; x < r - 14; x += 20) {
            int wy = top + 5;
            p.rect(x, wy, 12, h, GLASS_DARK);
            boolean open = rnd.nextInt(3) == 0;
            p.rect(x, wy, 3, h, SHUTTER);
            p.rect(x + 9, wy, 3, h, SHUTTER);
            if (!open) p.rect(x + 3, wy, 6, h, SHUTTER);
            for (int sy = wy + 2; sy < wy + h; sy += 3) {
                p.hline(x, sy, 3, darken(SHUTTER, 0.8));
                p.hline(x + 9, sy, 3, darken(SHUTTER, 0.8));
            }
            if (rnd.nextInt(5) == 0) p.shadedBlob(x + 6, bottom - 9, 4, 3, LEAF, LEAF_LIGHT, LEAF_HI); // pot plant
        }
    }

    private void dFacade(P p, int l, int r) {
        Random rnd = new Random(l);
        int top = 46;
        p.rect(l, top, r - l, GROUND - top, OCHRE);
        p.rect(l - 3, top - 5, r - l + 6, 5, WHITE_WALL);
        p.rect(l - 3, top, r - l + 6, 1, WHITE_DEEP);
        int upper = T3 - 53;
        shutterWindows(p, l, r, top + 2, upper - 2, rnd);
        shutterWindows(p, l, r, upper + 2, T3 - 12, rnd);
        shutterWindows(p, l, r, T3 + 6, T2 - 12, rnd);
        // Ground floor: entrance, notice board, windows.
        int door = (l + r) / 2;
        p.rect(door - 18, T2 + 12, 36, GROUND - T2 - 12, GLASS_DARK);
        p.rect(door - 20, T2 + 10, 40, 2, WHITE_WALL);
        p.rect(door - 1, T2 + 12, 2, GROUND - T2 - 12, WHITE_DEEP);
        for (int x = l + 10; x < r - 20; x += 46) {
            if (Math.abs(x + 7 - door) < 40) continue;
            p.rect(x, T2 + 16, 14, 22, GLASS);
            p.rect(x, T2 + 38, 14, 2, WHITE_WALL);
        }
        for (int x = l; x <= r - 4; x += 56) p.rect(x, top, 4, GROUND - top, WHITE_WALL);
        p.rect(r - 6, top, 6, GROUND - top, OCHRE_DARK);
        p.rect(l + 60, upper + 6, 6, 26, 0x2F6DB5);
        p.rect(r - 90, upper + 6, 6, 26, HUST_RED);
        String label = "NHÀ D";
        p.rect(door - 22, top + 6, 44, 14, WHITE_WALL);
        p.text(label, door - p.textWidth(label, font12) / 2, top + 17, font12, HUST_RED_DARK);
    }

    private void cFacade(P p, int l, int r) {
        Random rnd = new Random(l);
        int top = 52;
        p.rect(l, top, r - l, GROUND - top, WHITE_WALL);
        p.rect(l, top - 4, r - l, 4, WHITE_SHADE);
        int[][] bands = {{top + 8, T3 - 50}, {T3 - 40, T3 - 12}, {T3 + 8, T2 - 12}, {T2 + 14, GROUND - 14}};
        for (int[] band : bands) {
            p.rect(l + 6, band[0], r - l - 12, band[1] - band[0], GLASS);
            for (int x = l + 6; x < r - 6; x += 11) p.vline(x, band[0], band[1] - band[0], WHITE_SHADE);
            p.rect(l + 6, band[0], r - l - 12, 1, GLASS_DARK);
            p.rect(l + 6, band[1], r - l - 12, 1, WHITE_DEEP);
        }
        // Lattice panel and banner.
        int lx = r - 74;
        p.rect(lx, top + 4, 40, T2 - top - 16, WHITE_SHADE);
        for (int gy = top + 6; gy < T2 - 14; gy += 4)
            for (int gx = lx + 2; gx < lx + 38; gx += 4) p.rect(gx, gy, 2, 2, GLASS_DARK);
        p.rect(l + 50, top + 8, 7, 52, HUST_RED);
        p.rect(l + 50, top + 60, 7, 2, HUST_RED_DARK);
        for (int i = 0; i < 6; i++) {
            int ax = l + 80 + rnd.nextInt(r - l - 180);
            p.rect(ax, T3 - 10 - rnd.nextInt(3) * 40 + 30, 8, 6, 0xE4E4E0);
        }
        p.rect(r - 6, top, 6, GROUND - top, WHITE_SHADE);
        String label = "C" + (8 + rnd.nextInt(3));
        p.rect(l + 14, top + 8, 26, 14, HUST_RED);
        p.text(label, l + 27 - p.textWidth(label, font12) / 2, top + 19, font12, 0xFFFFFF);
    }

    private void libraryFacade(P p, int l, int r) {
        Random rnd = new Random(l);
        int towerL = (int) Math.round(5410.0 / PX), towerR = (int) Math.round(5890.0 / PX);
        // Tower (continues above the screen).
        p.rect(towerL, 0, towerR - towerL, T2, WHITE_WALL);
        p.rect(towerR - 8, 0, 8, T2, WHITE_SHADE);
        for (int y = 36; y < T2 - 8; y += 13) {
            if (Math.abs(y - T3) < 8) continue;
            p.rect(towerL + 6, y, towerR - towerL - 16, 6, GLASS);
            for (int x = towerL + 6; x < towerR - 10; x += 9) p.vline(x, y, 6, WHITE_SHADE);
            if (rnd.nextInt(2) == 0) p.rect(towerL + 10 + rnd.nextInt(towerR - towerL - 30), y + 1, 5, 2, GLASS_LIGHT);
        }
        p.rect(towerL, 14, towerR - towerL, 18, NAVY);
        p.rect(towerL, 31, towerR - towerL, 1, NAVY_LIGHT);
        String label = "THƯ VIỆN TẠ QUANG BỬU";
        p.text(label, (towerL + towerR) / 2 - p.textWidth(label, font12) / 2, 27, font12, 0xFFFFFF);
        // Round badge.
        int cx = (towerL + towerR) / 2;
        p.blob(cx, T3 - 26, 11, 11, WHITE_WALL);
        p.blob(cx, T3 - 26, 10, 10, HUST_RED);
        p.blob(cx, T3 - 26, 5, 5, HUST_YELLOW);
        p.blob(cx, T3 - 26, 2.5, 2.5, HUST_RED);
        // Podium.
        p.rect(l, T2, r - l, GROUND - T2, WHITE_WALL);
        for (int x = l + 6; x < r - 8; x += 16) p.rect(x, T2 + 16, 12, 30, GLASS);
        p.rect(cx - 24, GROUND - 34, 48, 34, GLASS_DARK);
        p.rect(cx - 1, GROUND - 34, 2, 34, WHITE_DEEP);
        p.rect(r - 6, T2, 6, GROUND - T2, WHITE_SHADE);
    }

    private void car(P p, int l, int r, int top, int colour) {
        int[] bodies = {0xE9E9E6, 0xA9B0B8, 0xC23A33, 0x3E5F8A};
        int body = bodies[colour], shade = darken(body, 0.8);
        int w = r - l;
        p.rect(l + 10, top, w - 22, 3, body);             // roof
        p.rect(l + 6, top + 3, w - 14, 13, body);
        p.rect(l + 9, top + 4, (w - 20) / 2 - 1, 9, GLASS);
        p.rect(l + 9 + (w - 20) / 2 + 1, top + 4, (w - 20) / 2 - 2, 9, GLASS);
        p.rect(l, top + 16, w, 18, body);                  // lower body
        p.rect(l, top + 26, w, 8, shade);
        p.rect(r - 4, top + 19, 4, 3, 0xF4E3A0);           // headlight
        p.rect(l, top + 19, 3, 3, 0xD43D35);               // tail light
        p.blob(l + 14, GROUND - 5, 6, 6, INK);
        p.blob(r - 14, GROUND - 5, 6, 6, INK);
        p.blob(l + 14, GROUND - 5, 2.5, 2.5, STEEL);
        p.blob(r - 14, GROUND - 5, 2.5, 2.5, STEEL);
    }

    private void drawProp(P p, Level.Prop prop) {
        int x = (int) Math.round(prop.x() / PX);
        Random r = new Random((long) prop.x() * 31 + prop.variant());
        switch (prop.kind()) {
            case PHUONG -> phuong(p, x, prop.variant(), r);
            case XA_CU -> xaCu(p, x, prop.variant(), r);
            case BANG_LANG -> bangLang(p, x, r);
            case WILLOW -> willow(p, x, r);
            case PALM -> palm(p, x, prop.variant());
            case BENCH -> bench(p, x);
            case LAMP -> lamp(p, x);
            case STALL -> stall(p, x, prop.variant());
            case GATE_SIGN -> gateSign(p, x);
            case SLIDING_GATE -> slidingGate(p, x);
            case CONE -> cone(p, x);
            case BARRIER -> barrier(p, x);
            case BIKES -> bikes(p, x, r);
            case STONE -> engravedStone(p, x);
            case PARABOL_GATE -> parabolGate(p, x);
            case FLAGPOLE -> flagpole(p, x);
            case HEDGE -> hedge(p, x, 70);
            case FLOODLIGHT -> Level2Art.floodlightMast(p, x);
            case HALL_SIGN -> Level2Art.hallSign(p, x, font12);
            case WATER_TANK -> Level3Art.waterTank(p, x);
            case ANTENNA -> Level3Art.antenna(p, x);
            case FOUNTAIN, BUSH -> { }
        }
    }

    private void trunk(P p, int x, int bottom, int top, int width, boolean whitewash) {
        p.rect(x - width / 2, top, width, bottom - top, TRUNK);
        p.rect(x + width / 2 - 2, top, 2, bottom - top, TRUNK_DARK);
        p.rect(x - width / 2, top, 1, bottom - top, 0x86664A);
        if (whitewash) {
            p.rect(x - width / 2, bottom - 15, width, 15, WHITEWASH);
            p.rect(x + width / 2 - 2, bottom - 15, 2, 15, 0xD6D3C6);
        }
        p.rect(x - width / 2 - 2, bottom - 2, width + 4, 2, TRUNK_DARK); // root flare
    }

    private void limb(P p, int x0, int y0, int x1, int y1, int w, int rgb) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            int lx = x0 + (x1 - x0) * i / Math.max(1, steps), ly = y0 + (y1 - y0) * i / Math.max(1, steps);
            p.rect(lx - w / 2, ly - w / 2, w, w, rgb);
        }
    }

    private void phuong(P p, int x, int variant, Random r) {
        int crownY = 122 + variant * 8, spread = 72 + variant * 8;
        trunk(p, x, GROUND, crownY + 34, 9, true);
        limb(p, x - 2, crownY + 36, x - spread / 2, crownY + 4, 5, TRUNK);
        limb(p, x + 2, crownY + 36, x + spread / 2 + 6, crownY + 2, 5, TRUNK);
        limb(p, x, crownY + 36, x + 4, crownY, 4, TRUNK_DARK);
        crown(p, x, crownY, spread, 18, r, LEAF, FERN, LEAF_HI);
        for (int i = 0; i < 34; i++) {
            double t = r.nextDouble() * 2 - 1;
            int fx = (int) (x + t * spread * 0.92);
            int fy = (int) (crownY - 12 * (1 - t * t) - 4 + r.nextInt(12));
            flowerCluster(p, fx, fy, FLAME, FLAME_LIGHT, FLAME_DARK, r);
        }
    }

    private void crown(P p, int x, int cy, int spread, int height, Random r, int dark, int mid, int light) {
        for (int i = 0; i <= 12; i++) {
            double t = i / 6.0 - 1;
            double bx = x + t * spread, by = cy + 4 + r.nextInt(4);
            p.blob(bx, by, 14 + r.nextInt(5), 7 + r.nextInt(3), darken(dark, 0.85));
        }
        for (int i = 0; i <= 14; i++) {
            double t = i / 7.0 - 1;
            double bx = x + t * spread * 0.95 + r.nextInt(5) - 2;
            double by = cy - height * 0.6 * (1 - t * t) + r.nextInt(4);
            p.shadedBlob(bx, by, 13 + r.nextInt(6), 9 + r.nextInt(3), dark, mid, light);
        }
    }

    private void flowerCluster(P p, int x, int y, int mid, int light, int dark, Random r) {
        p.rect(x, y, 3, 2, mid);
        p.rect(x + 1, y - 1, 2, 1, light);
        p.rect(x - 1, y + 1, 2, 2, mid);
        p.dot(x + 2, y + 2, dark);
        if (r.nextBoolean()) p.rect(x + 3, y + 1, 2, 2, mid);
    }
    private void xaCu(P p, int x, int variant, Random r) {
        int crownY = 40 + variant * 8;
        trunk(p, x, GROUND, crownY + 20, 13, false);
        p.rect(x - 6, crownY + 20, 13, 30, TRUNK_DARK);
        p.rect(x - 24, crownY + 30, 18, 4, TRUNK_DARK);
        p.rect(x + 6, crownY + 24, 20, 4, TRUNK_DARK);
        for (int i = 0; i < 12; i++) {
            double cx = x - 60 + r.nextInt(120), cy = crownY - 10 + r.nextInt(40);
            p.shadedBlob(cx, cy, 20 + r.nextInt(12), 14 + r.nextInt(8), LEAF_DARK, LEAF, LEAF_LIGHT);
        }
    }

    private void bangLang(P p, int x, Random r) {
        int crownY = 132;
        trunk(p, x, GROUND, crownY + 20, 8, false);
        limb(p, x, crownY + 24, x - 18, crownY + 4, 4, TRUNK);
        limb(p, x, crownY + 24, x + 20, crownY + 2, 4, TRUNK);
        for (int i = 0; i < 9; i++) {
            double t = i / 4.0 - 1;
            p.shadedBlob(x + t * 34 + r.nextInt(5) - 2, crownY - 10 * (1 - t * t) + r.nextInt(6), 15, 12,
                LEAF_DARK, LEAF, LEAF_LIGHT);
        }
        for (int i = 0; i < 22; i++) {
            double t = r.nextDouble() * 2 - 1;
            int fx = (int) (x + t * 38), fy = (int) (crownY - 22 * (1 - t * t * 0.7) + r.nextInt(14));
            for (int k = 0; k < 6; k++) {
                int w = k < 2 ? 1 : (k < 4 ? 2 : 3);
                p.rect(fx - w / 2, fy + k, w, 1, k == 0 ? LILAC_LIGHT : (k == 5 ? LILAC_DARK : LILAC));
            }
        }
    }

    private void willow(P p, int x, Random r) {
        int crownY = 132;
        for (int y = crownY; y < GROUND; y++) {
            int lean = (GROUND - y) / 9;
            p.rect(x + lean - 4, y, 9, 1, TRUNK);
            p.rect(x + lean + 3, y, 2, 1, TRUNK_DARK);
        }
        int cx = x + (GROUND - crownY) / 9;
        limb(p, cx, crownY + 6, cx - 26, crownY - 8, 4, TRUNK_DARK);
        limb(p, cx, crownY + 6, cx + 28, crownY - 6, 4, TRUNK_DARK);
        p.shadedBlob(cx - 18, crownY - 10, 30, 14, WILLOW_DARK, WILLOW, WILLOW_LIGHT);
        p.shadedBlob(cx + 20, crownY - 8, 30, 13, WILLOW_DARK, WILLOW, WILLOW_LIGHT);
        p.shadedBlob(cx, crownY - 18, 26, 11, WILLOW_DARK, WILLOW, WILLOW_LIGHT);
        for (int s = -48; s <= 48; s += 2) {
            int top = crownY - 6 + Math.abs(s) / 5;
            int len = 40 + r.nextInt(36) - Math.abs(s) / 3;
            int c = r.nextInt(3) == 0 ? WILLOW_DARK : (r.nextBoolean() ? WILLOW : WILLOW_LIGHT);
            for (int y = 0; y < len; y++) {
                int sway = (int) Math.round(Math.sin(y * 0.12 + s * 0.5) * 1.2);
                p.dot(cx + s + sway, top + y, c);
                if (y % 5 == 0) p.dot(cx + s + sway + 1, top + y, c);
            }
        }
    }

    private void palm(P p, int x, int variant) {
        int top = 90 + variant * 14;
        for (int y = top; y < GROUND; y++) {
            int bend = (int) Math.round(Math.sin((GROUND - y) / 60.0) * 6) * (variant == 0 ? 1 : -1);
            p.rect(x + bend - 2, y, 5, 1, (y % 4 == 0) ? 0x7F6347 : 0x9C7B55);
        }
        int cx = x + (int) Math.round(Math.sin((GROUND - top) / 60.0) * 6) * (variant == 0 ? 1 : -1);
        for (int a = 0; a < 7; a++) {
            double ang = Math.PI * (0.1 + a * 0.13);
            for (int t = 0; t < 30; t++) {
                double fx = cx + Math.cos(ang) * t * (a % 2 == 0 ? 1 : -1);
                double fy = top - Math.sin(ang) * t * 0.6 + t * t * 0.02;
                p.rect((int) fx, (int) fy, 2, 2, t > 22 ? LEAF_LIGHT : LEAF);
            }
        }
    }

    private void bench(P p, int x) {
        int w = 40, l = x - w / 2, seat = GROUND - 12;
        p.rect(l + 3, seat, 2, 12, METAL);
        p.rect(l + w - 5, seat, 2, 12, METAL);
        p.rect(l, seat, w, 2, WOOD);
        p.rect(l, seat + 2, w, 1, WOOD_DARK);
        p.rect(l + 1, seat - 4, w - 2, 2, WOOD);
        p.rect(l + 1, seat - 8, w - 2, 2, WOOD_LIGHT);
        p.rect(l + 3, seat - 9, 2, 9, METAL);
        p.rect(l + w - 5, seat - 9, 2, 9, METAL);
    }

    private void lamp(P p, int x) {
        p.rect(x - 1, GROUND - 92, 3, 92, 0x2F4A3C);
        p.rect(x - 3, GROUND - 3, 7, 3, 0x2F4A3C);
        p.rect(x - 5, GROUND - 100, 11, 8, 0x2F4A3C);
        p.rect(x - 4, GROUND - 99, 9, 6, 0xF4E7B0);
        p.rect(x - 6, GROUND - 102, 13, 2, 0x223629);
    }

    private void stall(P p, int x, int variant) {
        int top = GROUND - 66;
        p.rect(x, top, 2, GROUND - top, STEEL);
        int[] stripes = variant == 0 ? new int[]{0xD84A3A, 0xF4EFE6} : new int[]{0x3E9C5A, 0xF4EFE6};
        for (int i = -30; i <= 30; i++) {
            int h = 8 - Math.abs(i) / 5;
            p.rect(x + i, top + 8 - h, 1, h + 2, stripes[(Math.abs(i) / 6) % 2]);
        }
        p.rect(x - 30, top + 10, 61, 1, darken(stripes[0], 0.75));
        p.rect(x - 14, GROUND - 10, 28, 2, 0x8C6B4A);
        p.rect(x - 12, GROUND - 8, 2, 8, 0x8C6B4A);
        p.rect(x + 10, GROUND - 8, 2, 8, 0x8C6B4A);
        int[] stools = {0x2F7DD1, 0xD9413A, 0xF2C230};
        for (int s = 0; s < 3; s++) {
            int sx = x - 26 + s * 22;
            p.rect(sx, GROUND - 6, 8, 2, stools[s]);
            p.rect(sx + 1, GROUND - 4, 6, 4, darken(stools[s], 0.8));
        }
        String board = variant == 0 ? "Trà sữa" : "Cà phê";
        int bw = p.textWidth(board, font12) + 6;
        p.rect(x + 16, GROUND - 32, bw, 16, 0x2E3B36);
        p.rect(x + 16, GROUND - 16, 2, 16, WOOD_DARK);
        p.rect(x + 14 + bw, GROUND - 16, 2, 16, WOOD_DARK);
        p.text(board, x + 19, GROUND - 20, font12, 0xF4EFE6);
    }

    private void gateSign(P p, int x) {
        int w = 232, h = 44, l = x - w / 2, top = GROUND - h;
        p.rect(l, top, w, h, 0xE3D6B8);
        for (int y = top + 6; y < GROUND; y += 8) {
            int off = ((y - top) / 8) % 2 * 12;
            p.hline(l, y, w, 0xC9BB9B);
            for (int bx = l + off; bx < l + w; bx += 24) p.vline(bx, y - 8, 8, 0xC9BB9B);
        }
        p.rect(l, top, w, 3, 0xF0E6CF);
        p.rect(l + w - 4, top, 4, h, 0xC9BB9B);
        String vn = "ĐẠI HỌC BÁCH KHOA HÀ NỘI";
        String en = "HANOI UNIVERSITY OF SCIENCE AND TECHNOLOGY";
        p.rect(l + 6, top + 5, w - 12, 25, 0xEEE4CC);
        p.text(vn, x - p.textWidth(vn, font12) / 2, top + 16, font12, INK);
        p.text(en, x - p.textWidth(en, font8) / 2, top + 26, font8, 0x4A4C52);
        hedge(p, x, w + 6);
    }

    private void hedge(P p, int x, int w) {
        int l = x - w / 2, top = GROUND - 12;
        p.rect(l, top, w, 12, LEAF);
        for (int bx = l; bx < l + w; bx += 5) p.shadedBlob(bx + 2, top + 1, 4, 3, LEAF, LEAF_LIGHT, LEAF_HI);
        p.rect(l, GROUND - 3, w, 3, LEAF_DARK);
    }

    private void slidingGate(P p, int x) {
        int l = x - 34, top = GROUND - 40;
        p.rect(l, top, 68, 2, METAL);
        p.rect(l, GROUND - 4, 68, 2, METAL);
        for (int bx = l; bx < l + 68; bx += 4) p.rect(bx, top, 1, 40, METAL_LIGHT);
        p.rect(l + 68, top - 6, 6, 46, CONCRETE_DARK);
    }

    private void cone(P p, int x) {
        for (int i = 0; i < 12; i++) {
            int w = 2 + i / 2;
            p.rect(x - w / 2, GROUND - 13 + i, w, 1, (i >= 4 && i < 7) ? 0xF4F1E8 : ORANGE);
        }
        p.rect(x - 6, GROUND - 2, 12, 2, 0x3A3A3A);
    }

    private void barrier(P p, int x) {
        p.rect(x - 20, GROUND - 20, 2, 20, 0x5A5A5A);
        p.rect(x + 18, GROUND - 20, 2, 20, 0x5A5A5A);
        for (int i = -20; i < 20; i++)
            p.rect(x + i, GROUND - 22, 1, 6, ((i + 40) / 4) % 2 == 0 ? SAFETY_YELLOW : INK);
    }

    private void bikes(P p, int x, Random r) {
        int[] colours = {0xC0392B, 0x2C3E50, 0xE5E5E0, 0x2E86C1, 0x7D3C98, 0x1E8449};
        for (int i = -8; i <= 8; i++) {
            int bx = x + i * 10, c = colours[r.nextInt(colours.length)];
            p.blob(bx - 4, GROUND - 4, 3.5, 3.5, INK);
            p.blob(bx + 5, GROUND - 4, 3.5, 3.5, INK);
            p.rect(bx - 5, GROUND - 13, 11, 7, c);
            p.rect(bx - 3, GROUND - 16, 6, 3, 0x2A2A2A);       // seat
            p.rect(bx + 4, GROUND - 19, 2, 6, METAL);          // handlebar stem
        }
    }

    private void engravedStone(P p, int x) {
        int w = 244, h = 62, top = GROUND - h;
        p.blob(x, GROUND + 1, w / 2.0 + 16, 6, GRASS);
        p.rect(x - w / 2 - 16, GROUND - 1, w + 32, 3, GRASS_DARK);
        for (int y = top; y < GROUND; y++) {
            double t = (y - top) / (double) h;
            int half = (int) Math.round(w / 2.0 * Math.min(1, 0.72 + Math.sqrt(t) * 0.32));
            p.rect(x - half, y, half * 2, 1, STONE);
            p.rect(x + half - 6, y, 6, 1, STONE_SHADE);
            p.rect(x - half, y, 2, 1, STONE_SHADE);
            if (y > GROUND - 8) p.rect(x - half, y, half * 2, 1, STONE_SHADE);
        }
        Random r = new Random(9);
        for (int i = 0; i < 40; i++) p.dot(x - w / 2 + 10 + r.nextInt(w - 20), top + 4 + r.nextInt(h - 8), STONE_DARK);
        String vn = "ĐẠI HỌC BÁCH KHOA HÀ NỘI";
        String en = "HANOI UNIVERSITY OF SCIENCE AND TECHNOLOGY";
        p.text(vn, x - p.textWidth(vn, font12) / 2, top + 26, font12, 0xC0222A);
        p.text(en, x - p.textWidth(en, font8) / 2, top + 40, font8, 0xC0222A);
    }

    private void parabolGate(P p, int x) {
        int height = 200, half = 66, thick = 11;
        // Side canopies.
        for (int s = -1; s <= 1; s += 2) {
            int cl = s < 0 ? x - half - 110 : x + half + 10;
            p.rect(cl, GROUND - 40, 100, 4, CREAM_SHADE);
            p.rect(cl, GROUND - 41, 100, 1, CREAM);
            for (int c = cl + 6; c < cl + 100; c += 30) p.rect(c, GROUND - 36, 3, 36, CREAM);
        }
        for (int y = GROUND - height; y < GROUND; y++) {
            double t = (GROUND - y) / (double) height;          // 0 at ground, 1 at apex
            double outer = half * Math.sqrt(1 - t);
            double inner = Math.max(0, (half - thick) * Math.sqrt(Math.max(0, 1 - t * height / (height - 18.0))));
            for (int s = -1; s <= 1; s += 2) {
                int from = (int) Math.round(x + s * inner), to = (int) Math.round(x + s * outer);
                int a = Math.min(from, to), b = Math.max(from, to);
                if (inner <= 0.5 && s > 0) continue;
                if (inner <= 0.5) { a = (int) Math.round(x - outer); b = (int) Math.round(x + outer); }
                p.rect(a, y, b - a + 1, 1, 0xEDE6D3);
                p.dot(s < 0 ? a : b, y, 0xCFC6AE);
                if (y % 6 == 0) p.rect(a, y, b - a + 1, 1, 0xDCD3BC); // ribs
            }
        }
        // Lamp discs along the inner face.
        for (int i = 1; i < 7; i++) {
            double t = i / 8.0;
            int ly = GROUND - (int) (t * (height - 24));
            double inner = (half - thick) * Math.sqrt(Math.max(0, 1 - t * height / (height - 18.0)));
            p.blob(x - inner + 2, ly, 1.6, 1.6, 0xFFF3C4);
            p.blob(x + inner - 2, ly, 1.6, 1.6, 0xFFF3C4);
        }
    }

    private void flagpole(P p, int x) {
        p.rect(x, GROUND - 170, 2, 170, STEEL);
        p.rect(x - 3, GROUND - 4, 8, 4, CONCRETE);
        p.rect(x + 2, GROUND - 168, 28, 19, 0xDA251D);
        bigStar(p, x + 16, GROUND - 159, 0xFFDE00);
    }

    private void bigStar(P p, int cx, int cy, int rgb) {
        for (int y = -6; y <= 6; y++)
            for (int x = -6; x <= 6; x++) {
                double a = Math.atan2(y, x) + Math.PI / 2, rr = Math.hypot(x, y);
                double k = Math.cos(Math.PI / 5) / Math.cos((a % (2 * Math.PI / 5)) - Math.PI / 5);
                if (rr <= 6 * (0.42 + 0.58 * Math.pow(Math.abs(Math.cos(a * 2.5)), 4)) && rr <= 6 * k + 0.5)
                    p.dot(cx + x, cy + y, rgb);
            }
    }

    private BufferedImage foreground() {
        int width = layerWidth(FOREGROUND_FACTOR);
        BufferedImage img = image(width, H);
        P p = new P(img);
        for (Level.Prop prop : level.foreground) {
            int x = layerX(prop.x(), FOREGROUND_FACTOR);
            Random r = new Random((long) prop.x());
            for (int i = 0; i < 7; i++)
                p.shadedBlob(x - 50 + r.nextInt(100), H - 10 + r.nextInt(12), 26 + r.nextInt(14), 22 + r.nextInt(12),
                    0x14301C, 0x1D3F26, 0x2A5434);
            for (int i = 0; i < 30; i++) p.rect(x - 60 + r.nextInt(120), H - 34 + r.nextInt(30), 2, 2, 0x356640);
        }
        p.done();
        return img;
    }

    static int lerp(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = (int) Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = (int) Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    static int darken(int rgb, double f) {
        return lerp(0, rgb, f);
    }
}
