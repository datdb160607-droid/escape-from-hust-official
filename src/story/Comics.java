import java.awt.Color;
import java.awt.Font;
import java.awt.Polygon;
import java.util.List;
import java.util.Random;

// The comics' pages: Màn 1's opening
final class Comics {
    private final GameAssets assets;
    private final Font small;     // 8px, ASCII only
    private final Font font12;    // 12px, full Vietnamese

    Comics(GameAssets assets) {
        this.assets = assets;
        this.small = assets.smallPixelFont.deriveFont(8f);
        this.font12 = assets.pixelFont.deriveFont(12f);
    }

    private static ComicScreen.Panel panel(int x, int y, int w, int h, ComicScreen.Painter art, String caption,
                                           ComicScreen.Bubble... bubbles) {
        return new ComicScreen.Panel(x, y, w, h, art, caption, List.of(bubbles));
    }

    private static ComicScreen.Page page(ComicScreen.Panel... panels) {
        return new ComicScreen.Page(List.of(panels));
    }

    // Two-panel page: a big left panel and a narrow right one.
    private static final int TOP = 24, LEFT_W = 560, RIGHT_X = 604, RIGHT_W = 336, FULL_H = 480;

    List<ComicScreen.Page> intro() {
        return List.of(
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::bedroomLetter, "Hà Nội, một buổi sáng tháng Tám."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    sparkleBackground(p, w, h, t, 0xFFF4C2, 0xFFD84A);
                    ComicArt.bust(p, ComicArt.Who.HERO, w / 2.0, h * 0.42, 46, ComicArt.Face.STARRY, t, small);
                }, null, ComicScreen.Bubble.shout("IT1!!! Mình đỗ IT1 rồi!!!", 170, 70, 170, 160))),
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::walkToSchool, "Ngày đầu nhập học..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    speedLines(p, w, h, t, 0xDCEBFF, 0xA9C8F2);
                    ComicArt.bust(p, ComicArt.Who.HERO, w / 2.0, h * 0.45, 44, ComicArt.Face.EXCITED, t, small);
                }, null, ComicScreen.Bubble.say("Bách Khoa ơi, tớ tới đây!", 170, 74, 150, 170))),
            page(
                panel(20, TOP, 920, 300, this::monsterMountain, "Nhưng sau cánh cổng ấy..."),
                panel(20, 348, 450, 168, (p, w, h, t) -> {
                    p.rect(0, 0, w, h, 0x2B2440);
                    for (int i = 0; i < 40; i++) p.vline((i * 37) % w, 0, h, 0x352D50);
                    ComicArt.face(p, ComicArt.Who.HERO, w * 0.3, h * 0.55, 30, ComicArt.Face.SHOCK, t);
                }, null, ComicScreen.Bubble.shout("Cái gì thế này?!", 320, 70, 200, 90)),
                panel(490, 348, 450, 168, (p, w, h, t) -> {
                    sparkleBackground(p, w, h, t, 0xFFE0D6, 0xF26A4F);
                    ComicArt.face(p, ComicArt.Who.HERO, w * 0.72, h * 0.55, 30, ComicArt.Face.DETERMINED, t);
                }, null, ComicScreen.Bubble.say("Được! Chiến thôi!", 130, 80, 290, 90))));
    }

    private void bedroomLetter(CampusArt.P p, int w, int h, double t) {
        // Wall, window with morning sky, a poster, the desk.
        p.rect(0, 0, w, h, 0xF0E2C8);
        for (int y = 0; y < h; y += 8) p.hline(0, y, w, 0xE8D8BA);
        p.rect(22, 20, 90, 70, 0xFFFFFF);
        for (int y = 0; y < 62; y++) p.hline(26, 24 + y, 82, CampusArt.lerp(0x8CC8EE, 0xE2F2F8, y / 62.0));
        p.shadedBlob(48, 60, 16, 10, 0xD8E6EE, 0xFFFFFF, 0xFFFFFF);
        p.vline(67, 24, 62, 0xFFFFFF);
        p.hline(26, 55, 82, 0xFFFFFF);
        p.rect(200, 24, 54, 70, 0x2E4A7A);
        p.text("HUST", 210, 52, small, CampusArt.HUST_YELLOW);
        p.rect(206, 60, 42, 2, 0xFFFFFF);
        p.rect(0, h - 40, w, 40, CampusArt.WOOD);
        p.rect(0, h - 40, w, 4, CampusArt.WOOD_LIGHT);
        ComicArt.bust(p, ComicArt.Who.HERO, w * 0.36, h * 0.47, 36, ComicArt.Face.HAPPY, t, small);
        // The admission letter held up, shaking with excitement.
        double shake = Math.sin(t * 30) * 1.2;
        int lx = (int) (w * 0.58 + shake), ly = (int) (h * 0.42);
        p.rect(lx - 2, ly - 2, 100, 128, 0x8A8070);
        p.rect(lx, ly, 96, 124, 0xFFFFFF);
        p.rect(lx, ly, 96, 16, CampusArt.HUST_RED);
        p.text("HUST", lx + 4, ly + 11, small, 0xFFFFFF);
        p.text("GIẤY BÁO", lx + 22, ly + 32, font12, 0x2A2D33);
        p.text("TRÚNG TUYỂN", lx + 10, ly + 46, font12, 0x2A2D33);
        for (int i = 0; i < 4; i++) p.hline(lx + 10, ly + 56 + i * 7, 76 - (i % 2) * 18, 0xB8B2A6);
        p.text("IT1", lx + 30, ly + 104, font12, CampusArt.HUST_RED);
        p.blob(lx + 76, ly + 100, 11, 11, 0xE0505A);
        p.blob(lx + 76, ly + 100, 8, 8, 0xFFFFFF);
        p.blob(lx + 76, ly + 100, 6, 6, 0xE0505A);
        ComicArt.hand(p, lx - 2, ly + 70, 10, false);
        ComicArt.hand(p, lx + 98, ly + 70, 10, false);
    }

    private void walkToSchool(CampusArt.P p, int w, int h, double t) {
        for (int y = 0; y < h; y++) p.hline(0, y, w, CampusArt.lerp(0x78BFEA, 0xD6EEF5, y / (double) h));
        p.blob(w - 40, 34, 18, 18, 0xFFE27A);
        // Trees and the street sliding by.
        double scroll = (t * 40) % 70;
        for (int i = -1; i < w / 70 + 2; i++) {
            double x = i * 70 - scroll;
            p.rect((int) x + 14, h - 110, 6, 50, CampusArt.TRUNK);
            p.shadedBlob(x + 17, h - 120, 28, 24, CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT);
        }
        p.rect(0, h - 62, w, 62, CampusArt.PAVEMENT);
        for (int i = 0; i < w; i += 24) p.vline((int) (i - scroll * 2 % 24), h - 62, 62, CampusArt.PAVEMENT_DARK);
        p.rect(0, h - 64, w, 3, CampusArt.KERB);
        int frame = (int) (t * 9) % 6;
        schoolBag(p, w * 0.45 - 20, h - 14 - 64);
        ComicArt.heroSprite(p, assets, 2, frame, w * 0.45, h - 14, 1.7, 1);
        // The strap over her shoulder.
        p.g.setColor(new Color(0x23304A));
        p.g.drawLine((int) (w * 0.45 - 12), (int) (h - 14 - 76), (int) (w * 0.45 + 2), (int) (h - 14 - 52));
    }

    private void monsterMountain(CampusArt.P p, int w, int h, double t) {
        // An ominous dusk over a heap of maths monsters and piled-up code.
        for (int y = 0; y < h; y++) p.hline(0, y, w, CampusArt.lerp(0x2B2440, 0x8E5A7A, y / (double) h));
        Random r = new Random(5);
        String[] code = {"for(;;)", "while(1)", "x/0", "NULL", "{ }", "i++", "goto 10", "malloc()", "segfault", "if(", "return;", "#include"};
        // Mountain silhouette.
        Polygon hill = new Polygon();
        hill.addPoint(40, h - 40);
        for (int i = 0; i <= 20; i++) {
            double x = 40 + i * (w - 80) / 20.0;
            double peak = Math.exp(-Math.pow((i - 10) / 6.0, 2));
            hill.addPoint((int) x, (int) (h - 40 - peak * (h - 70) - r.nextInt(10)));
        }
        hill.addPoint(w - 40, h - 40);
        p.g.setColor(new Color(0x1C1830));
        p.g.fillPolygon(hill);
        // Monsters and code stacked on it.
        String[][] glyphs = {Glyphs.PLUS, Glyphs.TIMES, Glyphs.INTEGRAL, Glyphs.PI, Glyphs.SIGMA, Glyphs.EQUALS};
        int[] colours = {0xF3C309, 0xE8452C, 0x6BC6F2, 0x9B6BC8, 0x5CFF7A, 0xFF5FA8};
        for (int i = 0; i < 110; i++) {
            double x = 60 + r.nextDouble() * (w - 120);
            double peak = Math.exp(-Math.pow((x - w / 2.0) / (w / 3.4), 2));
            double top = h - 40 - peak * (h - 80);
            double y = top + r.nextDouble() * (h - 40 - top) * 0.85 + 6;
            double bob = Math.sin(t * 3 + i) * 1.2;
            if (i % 3 == 0) {
                p.text(code[i % code.length], (int) x - 20, (int) (y + bob), font12, i % 2 == 0 ? 0x5CFF7A : 0xB6FFC4);
            } else if (i % 5 == 1) {
                // A rolling zero with eyes.
                p.blob(x, y + bob, 13, 13, 0xF2F2F2);
                p.blob(x, y + bob, 8, 8, 0x1C1830);
                p.rect((int) x - 4, (int) (y + bob) - 2, 2, 2, 0xFF3B3B);
                p.rect((int) x + 3, (int) (y + bob) - 2, 2, 2, 0xFF3B3B);
            } else {
                int k = i % glyphs.length;
                Glyphs.draw(p.g, glyphs[k], x, y + bob, 3, colours[k], 0x1C1830);
                p.rect((int) x - 4, (int) (y + bob) - 2, 2, 2, 0xFFFFFF);
                p.rect((int) x + 3, (int) (y + bob) - 2, 2, 2, 0xFFFFFF);
            }
        }
        // The gate sign in front, and our hero, tiny, looking up.
        p.rect(0, h - 40, w, 40, CampusArt.BRICK);
        for (int x = 0; x < w; x += 12) p.vline(x, h - 40, 40, CampusArt.MORTAR);
        p.rect(w / 2 - 100, h - 36, 200, 22, CampusArt.STONE);
        p.rect(w / 2 - 100, h - 36, 200, 2, CampusArt.STONE_DARK);
        int tw = p.textWidth("ĐẠI HỌC BÁCH KHOA HÀ NỘI", font12);
        p.text("ĐẠI HỌC BÁCH KHOA HÀ NỘI", w / 2 - tw / 2, h - 20, font12, CampusArt.HUST_RED);
        ComicArt.heroSprite(p, assets, 1, 4, 64, h - 4, 1.1, 1);
    }

    List<ComicScreen.Page> intro2() {
        return List.of(
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::dormDesk, "Đêm trước kỳ thi Giải tích 1, ký túc xá..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    p.rect(0, 0, w, h, 0x2A2D44);
                    p.blob(w * 0.3, h * 0.2, 60, 60, 0x3A3A50);          // the lamp's glow
                    ComicArt.bust(p, ComicArt.Who.HERO, w / 2.0, h * 0.48, 44, ComicArt.Face.SAD, t, small);
                }, null, ComicScreen.Bubble.say("Mai thi rồi... mà chưa học chữ nào.", 170, 70, 170, 160))),
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::notebookMonsters, "Bỗng trang vở động đậy..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    speedLines(p, w, h, t, 0x2A2D44, 0x4A4E6A);
                    ComicArt.bust(p, ComicArt.Who.HERO, w / 2.0, h * 0.48, 44, ComicArt.Face.SHOCK, t, small);
                }, null, ComicScreen.Bubble.shout("Chúng nó bò ra khỏi vở?!", 170, 70, 170, 160))),
            page(
                panel(20, TOP, 450, FULL_H, (p, w, h, t) -> {
                    sparkleBackground(p, w, h, t, 0xFFE0D6, 0xF26A4F);
                    ComicArt.bust(p, ComicArt.Who.HERO, w * 0.5, h * 0.48, 46, ComicArt.Face.EXCITED, t, small);
                }, null, ComicScreen.Bubble.shout("Một đêm là đủ!", 225, 70, 225, 150)),
                panel(490, TOP, 450, FULL_H, this::rainyNight, "Ra khỏi ký túc xá, về phía nhà thi đấu...")));
    }

    private void dormDesk(CampusArt.P p, int w, int h, double t) {
        p.rect(0, 0, w, h, 0x2A2D44);
        // Window with rain streaks and lit windows across the way.
        p.rect(30, 24, 110, 90, 0x10142A);
        for (int i = 0; i < 6; i++) p.rect(44 + i * 16, 40 + (i % 2) * 20, 8, 10, i % 3 == 0 ? 0xF2C46A : 0x1E2640);
        for (int i = 0; i < 14; i++) {
            int x = 32 + (i * 23) % 106, y = (int) ((i * 37 + t * 140) % 88) + 25;
            p.vline(x, y, 5, 0x6A7898);
        }
        p.rect(28, 22, 114, 3, 0x5A5E74);
        p.rect(28, 112, 114, 3, 0x5A5E74);
        // Clock: midnight.
        p.blob(w - 50, 46, 18, 18, 0xE8E2CF);
        p.vline(w - 50, 32, 14, 0x2A2D33);
        p.text("00:00", w - 66, 76, small, 0xF26A4F);
        // Desk, lamp, a tall pile of books and the exam outline.
        p.rect(0, h - 70, w, 70, 0x5A3A24);
        p.rect(0, h - 70, w, 4, 0x7A5638);
        p.rect(w - 90, h - 130, 6, 60, 0x3C4148);
        p.blob(w - 87, h - 136, 20, 10, 0xF2C46A);
        for (int i = 0; i < 7; i++) p.rect(30 + (i % 2) * 4, h - 82 - i * 9, 70, 8, new int[]{0x2F64C8, 0xCD1628, 0x3E9A58, 0xE2B24E}[i % 4]);
        p.rect(120, h - 96, 80, 26, 0xFBF8EE);
        p.text("DE CUONG", 128, h - 80, small, 0x2A2D33);
        ComicArt.bust(p, ComicArt.Who.HERO, w * 0.55, h * 0.5, 34, ComicArt.Face.SAD, t, small);
        p.rect(0, h - 66, w, 66, 0x5A3A24);                   // the desk in front of her
        p.rect(0, h - 66, w, 3, 0x7A5638);
    }

    private void notebookMonsters(CampusArt.P p, int w, int h, double t) {
        p.rect(0, 0, w, h, 0x2A2D44);
        // An open notebook, squared paper.
        int nx = 30, ny = 70, nw = w - 60, nh = h - 110;
        p.rect(nx, ny, nw, nh, 0xF4EFE0);
        for (int x = nx; x < nx + nw; x += 10) p.vline(x, ny, nh, 0xD6E2EE);
        for (int y = ny; y < ny + nh; y += 10) p.hline(nx, y, nw, 0xD6E2EE);
        p.vline(nx + nw / 2, ny, nh, 0xB8B2A6);
        // Formulas on the page; some of them climbing out, with eyes.
        String[] writing = {"lim x→0", "f(x) dx", "f'(x)", "e^x", "dy/dx", "Σ 1/n²"};
        for (int i = 0; i < writing.length; i++) p.text(writing[i], nx + 14 + (i % 2) * (nw / 2), ny + 26 + (i / 2) * 40, font12, 0x2A4A8A);
        String[][] glyphs = {Glyphs.INTEGRAL, Glyphs.SIGMA, Glyphs.PI};
        int[] colours = {0x6BC6F2, 0x5CFF7A, 0x9B6BC8};
        for (int i = 0; i < 3; i++) {
            double rise = ((t * 0.6 + i * 0.33) % 1);
            double gx = nx + 60 + i * (nw - 120) / 2.0, gy = ny + nh * 0.6 - rise * 120;
            Glyphs.draw(p.g, glyphs[i], gx, gy, 3, colours[i], 0x1C1830);
            p.rect((int) gx - 4, (int) gy - 3, 2, 2, 0xFFFFFF);
            p.rect((int) gx + 3, (int) gy - 3, 2, 2, 0xFFFFFF);
        }
        p.text("lim", nx + nw - 70, (int) (ny + 20 - Math.abs(Math.sin(t * 3)) * 16), font12, 0xE07A3A);
    }

    private void rainyNight(CampusArt.P p, int w, int h, double t) {
        for (int y = 0; y < h; y++) p.hline(0, y, w, CampusArt.lerp(0x0A0F20, 0x2A3550, y / (double) h));
        // The sports hall roof far off, the dorm behind her, rain.
        for (int x = 0; x < w; x++) {
            double k = (x - w * 0.65) / (w * 0.3);
            if (Math.abs(k) <= 1) p.vline(x, (int) (h * 0.45 - 18 * (1 - k * k)), (int) (h * 0.55), 0x3A4658);
        }
        for (int i = 0; i < 8; i++) p.rect((int) (w * 0.42 + i * 12), (int) (h * 0.5), 8, 14, i % 3 == 0 ? 0xF2C46A : 0x1E2A3A);
        p.rect(0, (int) (h * 0.82), w, h, 0x2A2E3A);
        for (int i = 0; i < 40; i++) {
            int x = (i * 53) % w, y = (int) ((i * 41 + t * 220) % h);
            p.g.setColor(new Color(150, 170, 210));
            p.g.drawLine(x, y, x - 2, y + 7);
        }
        ComicArt.heroSprite(p, assets, 2, (int) (t * 9) % 6, w * 0.3, h * 0.82, 1.3, 1);
    }

    List<ComicScreen.Page> intro3() {
        return List.of(
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::dawnPhone, "Rạng sáng hôm thi môn cuối..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    for (int y = 0; y < h; y++) p.hline(0, y, w, CampusArt.lerp(0x3A3A6E, 0xF2A07A, y / (double) h));
                    ComicArt.bust(p, ComicArt.Who.HERO, w / 2.0, h * 0.48, 44, ComicArt.Face.DETERMINED, t, small);
                }, null, ComicScreen.Bubble.say("Môn cuối rồi. Qua là ra trường!", 170, 70, 170, 160))),
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::appleUp, "Ngoài sân, dưới gốc cây táo..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    speedLines(p, w, h, t, 0xFFE6C8, 0xF2A07A);
                    ComicArt.bust(p, ComicArt.Who.HERO, w / 2.0, h * 0.48, 44, ComicArt.Face.SHOCK, t, small);
                }, null, ComicScreen.Bubble.shout("Táo... rơi NGƯỢC lên trời?!", 170, 70, 170, 160))),
            page(
                panel(20, TOP, 450, FULL_H, (p, w, h, t) -> {
                    sparkleBackground(p, w, h, t, 0xFFF4C2, 0xFFB84A);
                    ComicArt.bust(p, ComicArt.Who.HERO, w * 0.5, h * 0.48, 46, ComicArt.Face.EXCITED, t, small);
                }, null, ComicScreen.Bubble.shout("Newton đấy à? Chiến luôn!", 225, 70, 225, 150)),
                panel(490, TOP, 450, FULL_H, this::labAtDawn, "Vào phòng thí nghiệm Vật lý, lên mái nhà...")));
    }

    private void dawnPhone(CampusArt.P p, int w, int h, double t) {
        // A dorm room at first light, the phone lighting up on the pillow.
        p.rect(0, 0, w, h, 0x4A3A5A);
        p.rect(14, 16, 96, 74, 0x2A2440);
        for (int y = 0; y < 66; y++) p.hline(18, 20 + y, 88, CampusArt.lerp(0x3A3A6E, 0xFFB27A, y / 66.0));
        p.blob(84, 78, 12, 12, 0xFFD27A);
        p.vline(62, 20, 66, 0x2A2440);
        p.rect(0, h - 60, w, 60, 0x6A4A6A);
        p.rect(0, h - 60, w, 4, 0x8A6A8A);
        p.rect(20, h - 74, 80, 18, 0xE8E2F2);                         // pillow
        // The phone, big, with the exam reminder; it buzzes now and then.
        boolean buzz = t % 1.5 < 0.4;
        int px = w - 136 + (buzz ? (int) Math.round(Math.sin(t * 60)) : 0), py = 26;
        p.rect(px - 2, py - 2, 124, 192, 0x14161C);
        p.rect(px, py, 120, 188, 0x23252B);
        p.rect(px + 6, py + 14, 108, 162, 0xF2F6FF);
        int tw = p.textWidth("06:00", font12);
        p.text("06:00", px + 60 - tw / 2, py + 38, font12, 0x2A2D33);
        p.rect(px + 10, py + 50, 100, 72, 0xFFFFFF);
        p.rect(px + 10, py + 50, 100, 16, CampusArt.HUST_RED);
        p.text("LỊCH THI", px + 14, py + 62, font12, 0xFFFFFF);
        p.text("Môn cuối:", px + 14, py + 80, font12, 0x2A2D33);
        p.text("Vật lý đại cương", px + 14, py + 96, font12, CampusArt.HUST_RED);
        p.text("7h00, phòng TN", px + 14, py + 113, font12, 0x5C636C);
        p.rect(px + 44, py + 180, 32, 3, 0x5C636C);
        if (buzz) for (int i = 0; i < 3; i++) p.vline(px - 8 - i * 5, py + 30 + i * 8, 10, 0xFFE066);
    }

    private void appleUp(CampusArt.P p, int w, int h, double t) {
        for (int y = 0; y < h; y++) p.hline(0, y, w, CampusArt.lerp(0x3A3A6E, 0xFFC27A, y / (double) h));
        p.blob(w - 60, h - 70, 24, 24, 0xFFD27A);
        p.rect(0, h - 40, w, 40, CampusArt.BRICK);
        for (int x = 0; x < w; x += 12) p.vline(x, h - 40, 40, CampusArt.MORTAR);
        // The apple tree.
        int tx = (int) (w * 0.28);
        p.rect(tx - 6, h - 120, 12, 80, CampusArt.TRUNK);
        p.shadedBlob(tx, h - 140, 64, 42, CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT);
        Random r = new Random(3);
        for (int i = 0; i < 8; i++) p.blob(tx - 48 + r.nextInt(96), h - 164 + r.nextInt(44), 3.5, 3.5, 0xD8262E);
        // One apple going the wrong way, with motion lines below it.
        double rise = (t * 50) % 150;
        int ax = tx + 46, ay = (int) (h - 60 - rise);
        p.blob(ax, ay, 6, 6, 0xD8262E);
        p.rect(ax - 1, ay - 9, 2, 4, CampusArt.TRUNK);
        for (int i = 1; i < 4; i++) p.vline(ax - 6 + i * 3, ay + 9 + i * 3, 8, 0xFFFFFF);
        p.text("g?", ax + 10, ay + 4, font12, 0xFFFFFF);
        ComicArt.heroSprite(p, assets, 1, 4, w * 0.76, h - 40, 1.2, -1);
    }
    private void labAtDawn(CampusArt.P p, int w, int h, double t) {
        for (int y = 0; y < h; y++) p.hline(0, y, w, CampusArt.lerp(0x2E3A6E, 0xFFC27A, y / (double) h));
        p.blob(w - 34, h - 70, 18, 18, 0xFFD27A);
        // The lab block, its roof against the sunrise, and the apple tree waiting up there.
        int top = (int) (h * 0.5), l = 20, r = w - 20;
        p.rect(l, top, r - l, h - top, 0xDCE3E6);
        for (int row = 0; row < 3; row++)
            for (int x = l + 12; x < r - 16; x += 30) p.rect(x, top + 26 + row * 30, 16, 18, row == 0 ? 0xF2C46A : 0x6E8AA8);
        p.rect(l - 4, top - 5, r - l + 8, 6, 0x8A9096);
        p.rect(l + 10, top + 6, r - l - 20, 15, 0x2F4F3A);
        int tw = p.textWidth("P. THÍ NGHIỆM VẬT LÝ", font12);
        p.text("P. THÍ NGHIỆM VẬT LÝ", (l + r) / 2 - tw / 2, top + 18, font12, 0xEDEDE2);
        int tx = r - 50;
        p.rect(tx - 4, top - 44, 8, 40, CampusArt.TRUNK);
        p.shadedBlob(tx, top - 60, 36, 24, CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT);
        for (int i = 0; i < 5; i++) p.blob(tx - 26 + i * 13, top - 66 + (i % 2) * 12, 3, 3, 0xD8262E);
        p.rect(0, h - 16, w, 16, CampusArt.BRICK);
        ComicArt.heroSprite(p, assets, 2, (int) (t * 9) % 6, w * 0.26, h - 16, 1.0, 1);
    }

    List<ComicScreen.Page> callDad() {
        return List.of(
            page(
                panel(20, TOP, 450, FULL_H, (p, w, h, t) -> {
                    p.rect(0, 0, w, h, 0x34466A);
                    for (int i = 0; i < 9; i++) p.rect(i * 30, 0, 14, h, 0x3B4F76);
                    ComicArt.bust(p, ComicArt.Who.HERO, w * 0.5, h * 0.42, 44, ComicArt.Face.CRY, t, small);
                    phone(p, w * 0.5 + 44, h * 0.44, false);
                    expulsionPaper(p, (int) (w * 0.1), (int) (h * 0.72));
                }, "Sau buổi nhận quyết định...",
                    ComicScreen.Bubble.say("Bố ơi... con bị đuổi học rồi...", 225, 70, 225, 150)),
                panel(490, TOP, 450, FULL_H, (p, w, h, t) -> {
                    livingRoom(p, w, h, t);
                    ComicArt.bust(p, ComicArt.Who.DAD, w * 0.5, h * 0.45, 44, ComicArt.Face.SMUG, t, small);
                    phone(p, w * 0.5 - 46, h * 0.47, true);
                }, null, ComicScreen.Bubble.say("Chuyện nhỏ! Bố quen thầy GOAT.", 225, 70, 250, 150))),
            page(
                panel(20, TOP, 450, 300, (p, w, h, t) -> {
                    livingRoom(p, w, h, t);
                    ComicArt.bust(p, ComicArt.Who.DAD, w * 0.62, h * 0.5, 40, ComicArt.Face.TALK, t, small);
                    phone(p, w * 0.62 - 42, h * 0.52, true);
                }, null, ComicScreen.Bubble.say("Con lên phòng thầy GOAT. Cứ bảo là con của bố.", 170, 70, 300, 140)),
                panel(490, TOP, 450, 300, (p, w, h, t) -> {
                    sparkleBackground(p, w, h, t, 0xFFE9D6, 0xF2A03D);
                    ComicArt.bust(p, ComicArt.Who.HERO, w * 0.35, h * 0.48, 40, ComicArt.Face.DETERMINED, t, small);
                }, null, ComicScreen.Bubble.shout("Vâng ạ!", 330, 80, 230, 130)),
                panel(20, 348, 920, 168, this::goatDoor, "Tầng cao nhất, cuối hành lang...")));
    }

    private void goatDoor(CampusArt.P p, int w, int h, double t) {
        p.rect(0, 0, w, h, 0x2A2530);
        // Corridor floor in perspective.
        for (int y = h - 50; y < h; y++) p.hline(0, y, w, CampusArt.lerp(0x5A4A3A, 0x3A2F25, (h - y) / 50.0));
        for (int i = 0; i < 6; i++) {
            int x = 30 + i * 60;
            p.rect(x, 20, 30, 40, 0x3A3445);
            p.rect(x + 2, 22, 26, 36, 0x46405A);
        }
        // The door, glowing at the edges.
        int dx = w - 150, dy = 10;
        double glow = 0.5 + 0.5 * Math.sin(t * 3);
        p.rect(dx - 6, dy - 4, 92, h - 46, CampusArt.lerp(0x7A5A20, 0xF3C309, glow));
        p.rect(dx, dy, 80, h - 54, CampusArt.WOOD_DARK);
        p.rect(dx + 6, dy + 6, 68, h - 66, CampusArt.WOOD);
        p.rect(dx + 64, dy + 50, 6, 6, CampusArt.HUST_YELLOW);
        p.rect(dx + 8, dy + 18, 64, 18, 0xF3E9CC);
        int tw = p.textWidth("THẦY GOAT", font12);
        p.text("THẦY GOAT", dx + 40 - tw / 2, dy + 31, font12, 0x6A1010);
        ComicArt.heroSprite(p, assets, 2, (int) (t * 8) % 6, 120 + (t * 20) % 200, h - 10, 0.9, 1);
    }

    List<ComicScreen.Page> farm() {
        return List.of(
            page(
                panel(20, TOP, 450, FULL_H, (p, w, h, t) -> {
                    // Inside a coach: a window with fields rushing by.
                    p.rect(0, 0, w, h, 0x6A6E78);
                    int wx = 20, wy = 30, ww = w - 40, wh = 110;
                    for (int y = 0; y < wh; y++) p.hline(wx, wy + y, ww, CampusArt.lerp(0xF2A86A, 0xF6D6A0, y / (double) wh));
                    double s = (t * 90) % 60;
                    for (int i = -1; i < ww / 60 + 2; i++) p.shadedBlob(wx + i * 60 - s, wy + wh - 16, 20, 14,
                        CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT);
                    p.rect(wx, wy + wh - 8, ww, 8, 0x7FA84A);
                    p.rect(wx - 4, wy - 4, ww + 8, 4, 0x3A3E46);
                    p.rect(wx - 4, wy + wh, ww + 8, 4, 0x3A3E46);
                    ComicArt.bust(p, ComicArt.Who.HERO, w * 0.5, h * 0.6, 42, ComicArt.Face.SAD, t, small);
                }, "Chuyến xe cuối ngày về quê.",
                    ComicScreen.Bubble.say("Thôi... về quê vậy.", 225, 240, 225, 290)),
                panel(490, TOP, 450, FULL_H, this::farmLand, "Một năm sau...")),
            page(
                panel(20, TOP, 560, FULL_H, (p, w, h, t) -> {
                    pond(p, w, h, t);
                    ComicArt.bust(p, ComicArt.Who.HERO, w * 0.42, h * 0.45, 42, ComicArt.Face.HAPPY, t, small);
                    conicalHat(p, w * 0.42, h * 0.45 - 30, 100);
                    fish(p, w * 0.42 + 62, h * 0.62, 26, Math.sin(t * 8) * 0.3);
                }, null, ComicScreen.Bubble.say("Trồng rau nuôi cá... cũng vui mà!", 280, 60, 230, 130)),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    for (int y = 0; y < h; y++) p.hline(0, y, w, CampusArt.lerp(0xF2A86A, 0xF6E0B0, y / (double) h));
                    p.blob(w / 2.0, h * 0.55, 34, 34, 0xFFD27A);
                    p.rect(0, (int) (h * 0.6), w, h, 0x6E9A3E);
                    for (int i = 0; i < 10; i++) p.hline(0, (int) (h * 0.62 + i * 9), w, 0x5E8A34);
                    Font big = font12.deriveFont(36f);
                    int tw = p.textWidth("HẾT", big);
                    p.text("HẾT", w / 2 - tw / 2, (int) (h * 0.38), big, 0x6A2A10);
                }, "Kết: Về quê làm giàu.")));
    }

    private void farmLand(CampusArt.P p, int w, int h, double t) {
        for (int y = 0; y < h * 0.4; y++) p.hline(0, y, w, CampusArt.lerp(0x8CC8EE, 0xE2F2F8, y / (h * 0.4)));
        p.blob(w * 0.8, 30, 14, 14, 0xFFE27A);
        // Far hills, rice field, rows of vegetables, a pond and a little house.
        p.shadedBlob(w * 0.2, h * 0.42, 90, 30, 0x5E8A54, 0x6E9E62, 0x80B072);
        p.shadedBlob(w * 0.75, h * 0.42, 110, 34, 0x5E8A54, 0x6E9E62, 0x80B072);
        p.rect(0, (int) (h * 0.4), w, h, 0x7FB24E);
        for (int i = 0; i < 7; i++) {
            int y = (int) (h * 0.55 + i * 12);
            p.hline(0, y, w, 0x6A4A2E);
            for (int x = (i % 2) * 6; x < w * 0.6; x += 12) p.blob(x, y - 3, 4, 3, CampusArt.LEAF_LIGHT);
        }
        p.rect(w - 70, (int) (h * 0.32), 50, 34, 0xEDE3C8);
        p.g.setColor(new Color(0xB4523B));
        p.g.fillPolygon(new int[]{w - 76, w - 45, w - 14}, new int[]{(int) (h * 0.32), (int) (h * 0.2), (int) (h * 0.32)}, 3);
        p.blob(w * 0.78, h * 0.78, 50, 22, CampusArt.WATER);
        p.blob(w * 0.78, h * 0.78, 38, 14, CampusArt.WATER_LIGHT);
        // Our hero, in a conical hat, watering the vegetables.
        double hx = w * 0.35, feet = h * 0.86;
        ComicArt.heroSprite(p, assets, 1, 4 + (int) (t * 6.5) % 4, hx, feet, 1.0, 1);
        conicalHat(p, hx - 2, feet - 50, 30);
        for (int i = 0; i < 5; i++) {
            double k = (t * 2 + i * 0.2) % 1;
            p.dot((int) (hx + 26 + k * 10), (int) (feet - 30 + k * 26), CampusArt.WATER_LIGHT);
        }
    }

    private static void sparkleBackground(CampusArt.P p, int w, int h, double t, int base, int ray) {
        p.rect(0, 0, w, h, base);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12 + t * 0.2;
            Polygon beam = new Polygon();
            beam.addPoint(w / 2, (int) (h * 0.42));
            beam.addPoint((int) (w / 2 + Math.cos(a) * w), (int) (h * 0.42 + Math.sin(a) * w));
            beam.addPoint((int) (w / 2 + Math.cos(a + 0.12) * w), (int) (h * 0.42 + Math.sin(a + 0.12) * w));
            if (i % 2 == 0) {
                p.g.setColor(new Color(ray & 0xFFFFFF | 0x60000000, true));
                p.g.fillPolygon(beam);
            }
        }
    }

    private static void speedLines(CampusArt.P p, int w, int h, double t, int base, int line) {
        p.rect(0, 0, w, h, base);
        Random r = new Random(3);
        for (int i = 0; i < 30; i++) {
            int y = r.nextInt(h), len = 30 + r.nextInt(60);
            int x = (int) ((r.nextInt(w) - t * 300) % w + w) % w;
            p.hline(x, y, len, line);
        }
    }

    private static void schoolBag(CampusArt.P p, double cx, double cy) {
        p.rect((int) cx - 12, (int) cy - 16, 24, 34, 0x14161C);
        p.rect((int) cx - 11, (int) cy - 15, 22, 32, 0x2E4A7A);
        p.rect((int) cx - 11, (int) cy - 15, 22, 5, 0x3E5E96);
        p.rect((int) cx - 8, (int) cy + 2, 16, 12, 0x23304A);
        p.rect((int) cx - 5, (int) cy + 4, 10, 6, CampusArt.HUST_RED);
        p.dot((int) cx, (int) cy + 7, CampusArt.HUST_YELLOW);
        p.rect((int) cx - 11, (int) cy - 2, 22, 1, 0x1E3358);
    }

    private static void books(CampusArt.P p, double cx, double y, int n) {
        int[] colours = {0x2F64C8, 0xCD1628, 0x3E9A58};
        for (int i = 0; i < n; i++) {
            int by = (int) (y - i * 7);
            p.rect((int) cx - 16 + (i % 2) * 2, by, 32, 6, colours[i % 3]);
            p.rect((int) cx - 14 + (i % 2) * 2, by + 1, 28, 1, 0xFFFFFF);
        }
    }

    private static void phone(CampusArt.P p, double x, double y, boolean left) {
        p.rect((int) x - 5, (int) y - 14, 10, 24, 0x23252B);
        p.rect((int) x - 4, (int) y - 12, 8, 18, 0x6A8CB0);
        ComicArt.hand(p, x + (left ? 4 : -4), y + 10, 8, true);
    }

    private void expulsionPaper(CampusArt.P p, int x, int y) {
        p.rect(x, y, 70, 56, 0xFBF8EE);
        p.rect(x + 6, y + 6, 58, 2, 0x8A8070);
        for (int i = 0; i < 3; i++) p.hline(x + 6, y + 14 + i * 6, 50, 0xB8B2A6);
        p.rect(x + 12, y + 34, 46, 14, 0xFBF8EE);
        p.g.setColor(new Color(0xCD1628));
        p.g.drawRect(x + 12, y + 34, 46, 14);
        p.text("DUOI HOC", x + 16, y + 44, small, CampusArt.HUST_RED);
    }

    private static void livingRoom(CampusArt.P p, int w, int h, double t) {
        p.rect(0, 0, w, h, 0xE9D7B6);
        for (int x = 0; x < w; x += 16) p.vline(x, 0, h, 0xE2CEAA);
        p.rect(14, 26, 70, 46, 0x23252B);
        p.rect(18, 30, 62, 38, (int) (t * 2) % 2 == 0 ? 0x4A6A8A : 0x5A7A9A);
        p.rect(w - 70, 20, 50, 60, 0xB98352);
        p.rect(w - 66, 24, 42, 52, 0x9ED4F0);
        p.rect(0, h - 30, w, 30, CampusArt.WOOD_DARK);
    }

    private static void pond(CampusArt.P p, int w, int h, double t) {
        for (int y = 0; y < h * 0.45; y++) p.hline(0, y, w, CampusArt.lerp(0x8CC8EE, 0xE2F2F8, y / (h * 0.45)));
        p.rect(0, (int) (h * 0.45), w, h, CampusArt.WATER);
        for (int i = 0; i < 12; i++) {
            int y = (int) (h * 0.5 + i * 10);
            p.hline((int) ((i * 37 + t * 20) % w), y, 30, CampusArt.WATER_LIGHT);
        }
        // Fish jumping in the background.
        double k = (t * 0.7) % 1;
        fish(p, w * 0.85, h * 0.55 - Math.sin(k * Math.PI) * 40, 12, k - 0.5);
    }

    private static void fish(CampusArt.P p, double x, double y, double size, double tilt) {
        p.shadedBlob(x, y, size, size * 0.5, 0xB86A2A, 0xE88A3A, 0xF8B060);
        Polygon tail = new Polygon();
        tail.addPoint((int) (x + size * 0.8), (int) y);
        tail.addPoint((int) (x + size * 1.4), (int) (y - size * 0.45 + tilt * 6));
        tail.addPoint((int) (x + size * 1.4), (int) (y + size * 0.45 + tilt * 6));
        p.g.setColor(new Color(0xD07A30));
        p.g.fillPolygon(tail);
        p.dot((int) (x - size * 0.6), (int) (y - size * 0.1), 0x1C1C1C);
    }

    private static void conicalHat(CampusArt.P p, double cx, double y, double width) {
        Polygon hat = new Polygon();
        hat.addPoint((int) (cx - width / 2), (int) y);
        hat.addPoint((int) (cx + width / 2), (int) y);
        hat.addPoint((int) cx, (int) (y - width * 0.42));
        p.g.setColor(new Color(0xE8D9A0));
        p.g.fillPolygon(hat);
        p.g.setColor(new Color(0xC9B678));
        for (int i = 1; i < 4; i++) {
            double k = i / 4.0;
            p.g.drawLine((int) (cx - width / 2 * k), (int) (y - width * 0.42 * (1 - k)), (int) (cx + width / 2 * k), (int) (y - width * 0.42 * (1 - k)));
        }
        p.hline((int) (cx - width / 2), (int) y, (int) width, 0xA8955A);
    }
}
