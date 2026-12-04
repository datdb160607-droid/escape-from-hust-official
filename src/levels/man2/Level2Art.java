import java.awt.Font;
import java.awt.image.BufferedImage;
import java.util.Random;

// Scenery added for Màn 2
final class Level2Art {
    private static final int PX = CampusArt.PX, H = CampusArt.H, GROUND = CampusArt.GROUND;
    private static final int T2 = (int) Math.round(Level.LOW_Y / PX), T3 = (int) Math.round(Level.HIGH_Y / PX);
    static final int LAMP_BULB = 0xF4E7B0, FLOOD_BULB = 0xFFF8DC, NEON = 0xF3D36A;

    private Level2Art() {}

    static BufferedImage nightSky() {
        BufferedImage img = new BufferedImage(Screen.WIDTH / PX, H, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(img);
        for (int y = 0; y < H; y++) p.hline(0, y, img.getWidth(), CampusArt.lerp(0x0A0F20, 0x2A3550, Math.min(1, y / 210.0)));
        Random r = new Random(8);
        for (int i = 0; i < 26; i++) p.dot(r.nextInt(img.getWidth()), r.nextInt(110), i % 4 == 0 ? 0xC8D2F0 : 0x6A7898);
        p.done();
        return img;
    }

    static BufferedImage night(BufferedImage day, double brightness, boolean lights) {
        int w = day.getWidth(), h = day.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] px = day.getRGB(0, 0, w, h, null, 0, w);
        // Each pane of glass (a connected patch of glass colour) is lit or dark as a whole.
        int[] pane = new int[px.length];
        if (lights) {
            int next = 1;
            int[] queue = new int[px.length];
            for (int i = 0; i < px.length; i++) {
                if (pane[i] != 0 || (px[i] >>> 24) == 0 || !isGlass(px[i] & 0xFFFFFF)) continue;
                int head = 0, tail = 0;
                queue[tail++] = i;
                pane[i] = next;
                while (head < tail) {
                    int k = queue[head++], kx = k % w;
                    int[] around = {k - 1, k + 1, k - w, k + w};
                    for (int n = 0; n < 4; n++) {
                        int m = around[n];
                        if (m < 0 || m >= px.length || pane[m] != 0) continue;
                        if ((n == 0 && kx == 0) || (n == 1 && kx == w - 1)) continue;
                        if ((px[m] >>> 24) == 0 || !isGlass(px[m] & 0xFFFFFF)) continue;
                        pane[m] = next;
                        queue[tail++] = m;
                    }
                }
                next++;
            }
        }
        for (int i = 0; i < px.length; i++) {
            int argb = px[i];
            int a = argb >>> 24;
            if (a == 0) continue;
            int rgb = argb & 0xFFFFFF;
            int x = i % w, y = i / w;
            int c;
            if (rgb == LAMP_BULB || rgb == FLOOD_BULB || rgb == NEON) {
                c = rgb;
            } else if (lights && isGlass(rgb)) {
                boolean lit = Math.floorMod(pane[i] * 2654435761L, 5) < 2;
                c = lit ? (rgb == CampusArt.GLASS_LIGHT ? 0xFFE09A : 0xF2C46A) : 0x182233;
            } else {
                int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
                int nr = (int) (r * brightness * 0.5), ng = (int) (g * brightness * 0.58), nb = (int) Math.min(255, b * brightness * 0.82 + 16);
                c = (nr << 16) | (ng << 8) | nb;
            }
            px[i] = (a << 24) | c;
        }
        out.setRGB(0, 0, w, h, px, 0, w);
        return out;
    }

    private static boolean isGlass(int rgb) {
        return rgb == CampusArt.GLASS || rgb == CampusArt.GLASS_DARK || rgb == CampusArt.GLASS_LIGHT
            || rgb == CampusArt.FAR_WINDOW;
    }

    static void waterColumn(CampusArt.P p, int x) {
        for (int y = GROUND; y < H; y++) {
            int c = y < GROUND + 2 ? CampusArt.WATER_LIGHT : y < GROUND + 10 ? CampusArt.WATER : CampusArt.WATER_DARK;
            if ((x * 5 + y * 11) % 37 == 0) c = CampusArt.WATER_LIGHT;
            p.dot(x, y, c);
        }
    }

    static void trackColumn(CampusArt.P p, int x) {
        p.dot(x, GROUND, 0xE8E4DA);
        p.dot(x, GROUND + 1, 0xC9C4B8);
        for (int y = GROUND + 2; y < H; y++) {
            boolean lane = (y - GROUND - 2) % 9 == 0;
            int c = lane ? 0xF2EEE4 : ((x * 3 + y * 7) % 13 == 0 ? 0x9C4430 : 0xB5523B);
            p.dot(x, y, c);
        }
    }

    static void courtColumn(CampusArt.P p, int x) {
        p.dot(x, GROUND, CampusArt.KERB);
        p.dot(x, GROUND + 1, CampusArt.KERB_DARK);
        for (int y = GROUND + 2; y < H; y++) {
            int c = (x * 7 + y * 3) % 19 == 0 ? 0x7E8A90 : 0x8E9AA0;
            if (y == GROUND + 12 || x % 120 == 0) c = 0xE8E2CF;
            p.dot(x, y, c);
        }
    }

    static void clotheslinePosts(CampusArt.P p, int l, int r, int top) {
        for (int x : new int[]{l - 2, r}) {
            p.rect(x, top - 6, 2, GROUND - top + 6, 0x6E7880);
            p.rect(x - 2, top - 6, 6, 2, 0x5A646C);
        }
    }

    static void bleacher(CampusArt.P p, int l, int r, int top) {
        p.rect(l, top, r - l, 6, 0xB9B9B3);
        p.rect(l, top, r - l, 1, 0xD6D6D0);
        p.rect(l, top + 5, r - l, 1, 0x8C8C86);
        int[] seats = {0x2F64C8, 0xCD1628, 0x2F64C8, 0xF2C230};
        for (int x = l + 2, i = 0; x < r - 4; x += 7, i++) {
            p.rect(x, top - 5, 5, 5, seats[(i / 3) % seats.length]);
            p.rect(x, top - 5, 5, 1, 0xFFFFFF & CampusArt.lerp(seats[(i / 3) % seats.length], 0xFFFFFF, 0.3));
        }
    }

    static void floodlightTop(CampusArt.P p, int l, int r, int top) {
        p.rect(l, top, r - l, 3, 0x4A5058);
        for (int x = l; x < r; x += 3) p.dot(x, top + 1, 0x2E3238);
        for (int x = l; x <= r; x += 5) p.vline(x, top - 6, 6, 0x5C636C);
        p.hline(l, top - 6, r - l + 1, 0x5C636C);
    }

    static void floodlightMast(CampusArt.P p, int x) {
        int top = T3 - 44;
        p.rect(x - 2, top + 10, 5, GROUND - top - 10, 0x5C636C);
        for (int y = top + 12; y < GROUND; y += 6) {
            p.dot(x - 2, y, 0x3C4148);
            p.dot(x + 2, y + 3, 0x3C4148);
        }
        p.rect(x - 14, top, 29, 12, 0x3C4148);
        for (int i = 0; i < 4; i++)
            for (int j = 0; j < 2; j++) p.rect(x - 12 + i * 7, top + 2 + j * 5, 5, 4, FLOOD_BULB);
    }

    static void hallSign(CampusArt.P p, int x, Font font12) {
        String text = "NHÀ THI ĐẤU";
        int w = p.textWidth(text, font12) + 12, top = T2 - 30;
        p.rect(x - 2, top + 16, 3, GROUND - top - 16, 0x5C636C);
        p.rect(x - w / 2, top, w, 18, 0x23304A);
        p.rect(x - w / 2, top, w, 1, 0x34507D);
        p.text(text, x - w / 2 + 6, top + 13, font12, NEON);
    }

    static void dormFacade(CampusArt.P p, int l, int r) {
        Random rnd = new Random(l * 31L);
        int top = 18;
        p.rect(l, top, r - l, GROUND - top, 0xE2D6BC);
        p.rect(l - 3, top - 4, r - l + 6, 4, 0xC9BCA0);
        for (int x = l + 40; x < r; x += 80) p.rect(x, top, 4, GROUND - top, 0xD2C5A8);   // pilasters
        int[] floors = {top + 4, top + 30, top + 56, T3 + 6, T2 + 8};
        int[] laundry = {0xD95C5C, 0x6C9BD2, 0xF2C230, 0xFFFFFF, 0x6CBF7A, 0xC27BD8};
        for (int f = 0; f < floors.length; f++) {
            int fy = floors[f];
            for (int x = l + 8; x < r - 16; x += 22) {
                if (f == floors.length - 1 && Math.abs(x - (l + r) / 2) < 30) continue;      // lobby door
                p.rect(x, fy, 13, 16, CampusArt.GLASS);
                p.rect(x, fy, 13, 1, CampusArt.GLASS_DARK);
                p.vline(x + 6, fy, 16, 0xC9BCA0);
                if (f < 3 && rnd.nextInt(3) == 0) {
                    // Washing hung out on the railing.
                    for (int k = 0; k < 3; k++) p.rect(x + 1 + k * 4, fy + 17, 3, 4 + rnd.nextInt(3), laundry[rnd.nextInt(laundry.length)]);
                }
                if (rnd.nextInt(5) == 0) {
                    p.rect(x + 14, fy + 8, 6, 5, 0xE4E4E0);
                    p.dot(x + 16, fy + 10, 0x9A9A96);
                }
            }
            if (f < 3) {
                p.rect(l, fy + 17, r - l, 2, 0xC9BCA0);         // slab edge of the floor above's balcony
            }
        }
        int door = (l + r) / 2;
        p.rect(door - 20, T2 + 12, 40, GROUND - T2 - 12, CampusArt.GLASS_DARK);
        p.rect(door - 22, T2 + 8, 44, 4, 0x8A2A2A);
        p.rect(door - 1, T2 + 12, 2, GROUND - T2 - 12, 0xC9BCA0);
    }

    static void standsFacade(CampusArt.P p, int l, int r) {
        int top = T3 - 60;
        p.rect(l, top, r - l, GROUND - top, 0x8E8E88);
        for (int y = top + 8; y < GROUND; y += 8) {
            p.hline(l, y, r - l, 0xA8A8A2);
            p.hline(l, y + 1, r - l, 0x7A7A74);
            // Rows of seats in quiet colours: mostly grey-blue, a block of HUST red now and then.
            for (int x = l + 3 + (y / 8 % 2) * 3; x < r - 3; x += 7) {
                boolean red = ((x - l) / 70 + y / 40) % 5 == 0;
                p.rect(x, y - 3, 4, 3, red ? 0x8A3A3E : 0x5A6A80);
            }
        }
        // Canopy on steel trusses.
        p.rect(l - 6, top - 14, r - l + 12, 6, 0xD6D6D0);
        p.rect(l - 6, top - 9, r - l + 12, 1, 0xA9A9A3);
        for (int x = l; x <= r; x += 40) {
            p.rect(x, top - 8, 2, 8, 0x5C636C);
            for (int i = 0; i < 8; i++) p.dot(x + i, top - 8 + i, 0x5C636C);
        }
        // Entrance tunnels at the bottom.
        for (int x = l + 60; x < r - 40; x += 160) {
            p.rect(x, GROUND - 26, 28, 26, 0x2A2E36);
            p.rect(x - 2, GROUND - 28, 32, 2, 0xB9B9B3);
        }
    }

    static void hallFacade(CampusArt.P p, int l, int r, Font font12) {
        int top = 50;
        // Curved roof.
        for (int x = l - 8; x < r + 8; x++) {
            double k = (x - (l + r) / 2.0) / ((r - l) / 2.0 + 8);
            int y = (int) (top - 22 * (1 - k * k));
            p.rect(x, y, 1, top - y + 6, 0x7A8A96);
            p.dot(x, y, 0xA9B6C0);
        }
        p.rect(l, top + 6, r - l, GROUND - top - 6, 0xEDE7DA);
        p.rect(l, top + 6, r - l, 3, 0xC9C2B4);
        // Glass curtain wall, two storeys.
        for (int x = l + 10; x < r - 10; x += 16) {
            p.rect(x, top + 20, 12, 46, CampusArt.GLASS);
            p.rect(x, T3 + 10, 12, 40, CampusArt.GLASS);
        }
        p.rect(l + 6, T3, r - l - 12, 4, 0xC9C2B4);
        String text = "NHÀ THI ĐẤU BÁCH KHOA";
        int tw = p.textWidth(text, font12);
        p.rect((l + r) / 2 - tw / 2 - 6, top + 8, tw + 12, 12, 0x23304A);
        p.text(text, (l + r) / 2 - tw / 2, top + 18, font12, NEON);
        // Doors.
        int door = (l + r) / 2;
        p.rect(door - 34, T2 + 4, 68, GROUND - T2 - 4, CampusArt.GLASS_DARK);
        for (int x = door - 34; x <= door + 34; x += 17) p.vline(x, T2 + 4, GROUND - T2 - 4, 0xC9C2B4);
        p.rect(door - 40, T2, 80, 4, 0xC9C2B4);
    }

    static void hallBackdrop(CampusArt.P p, int cx, int base) {
        int w = 170, h = 60;
        for (int x = -w / 2; x <= w / 2; x++) {
            double k = x / (w / 2.0);
            int y = (int) (base - h - 18 * (1 - k * k));
            p.rect(cx + x, y, 1, base - y, 0x8A98A2);
        }
        for (int x = cx - w / 2 + 8; x < cx + w / 2 - 8; x += 12) p.rect(x, base - h + 10, 8, 20, CampusArt.GLASS);
    }
}
