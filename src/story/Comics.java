import java.awt.Font;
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

    // --- Layers: each panel is put together from pictures ---------------------------------------
    // A still layer covers the panel and is painted once; an animation is a panel-sized layer that changes on the
    // clock where it stands (a face blinking, rain falling), recorded tick by tick; a piece is a small picture
    // that moves about and is placed on whole art pixels.

    private static void still(CampusArt.P p, String name) {
        p.g.drawImage(Art.get("comic/layer/" + name), 0, 0, null);
    }

    private static void moving(CampusArt.P p, String name, double t) {
        Art.draw(p.g, Art.loop("comic/anim/" + name, t), 0, 0);
    }

    private static void piece(CampusArt.P p, String name, double x, double y, int ox, int oy) {
        p.g.drawImage(Art.get("comic/piece/" + name), (int) Math.floor(x) - ox, (int) Math.floor(y) - oy, null);
    }

    // A character's head and shoulders where it stands, moving its face on the clock: the head as one animation,
    // and its sweat, tears or steam as another laid over it (so each keeps few pictures).
    private static void bust(CampusArt.P p, String name, double t) {
        moving(p, name, t);
        moving(p, name + "-extras", t);
    }

    private static void face(CampusArt.P p, String name, double t) {
        bust(p, name, t);
    }

    // Rays turning slowly behind a character: they come round every 30 degrees, 157 ticks.
    private static void sparkle(CampusArt.P p, String name, double t) {
        moving(p, name, t);
    }

    // Speed lines sweeping left, round the panel's width.
    private static void speed(CampusArt.P p, String name, double t) {
        moving(p, name, t);
    }

    // Two-panel page: a big left panel and a narrow right one.
    private static final int TOP = 24, LEFT_W = 560, RIGHT_X = 604, RIGHT_W = 336, FULL_H = 480;

    List<ComicScreen.Page> intro() {
        return List.of(
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::bedroomLetter, "Hà Nội, một buổi sáng tháng Tám."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    sparkle(p, "sparkle-gold", t);
                    bust(p, "intro-it1-hero", t);
                }, null, ComicScreen.Bubble.shout("IT1!!! Mình đỗ IT1 rồi!!!", 170, 70, 170, 160))),
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::walkToSchool, "Ngày đầu nhập học..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    speed(p, "speed-blue", t);
                    bust(p, "intro-excited-hero", t);
                }, null, ComicScreen.Bubble.say("Bách Khoa ơi, tớ tới đây!", 170, 74, 150, 170))),
            page(
                panel(20, TOP, 920, 300, this::monsterMountain, "Nhưng sau cánh cổng ấy..."),
                panel(20, 348, 450, 168, (p, w, h, t) -> {
                    still(p, "intro-shock-wall");
                    face(p, "intro-shock-hero", t);
                }, null, ComicScreen.Bubble.shout("Cái gì thế này?!", 320, 70, 200, 90)),
                panel(490, 348, 450, 168, (p, w, h, t) -> {
                    sparkle(p, "sparkle-coral-wide", t);
                    face(p, "intro-ready-hero", t);
                }, null, ComicScreen.Bubble.say("Được! Chiến thôi!", 130, 80, 290, 90))));
    }

    private void bedroomLetter(CampusArt.P p, int w, int h, double t) {
        // Wall, window with morning sky, a poster, the desk.
        still(p, "bedroom");
        bust(p, "bedroom-hero", t);
        // The admission letter held up, shaking with excitement.
        double shake = Math.sin(t * 30) * 1.2;
        int lx = (int) (w * 0.58 + shake), ly = (int) (h * 0.42);
        piece(p, "admission-letter", lx, ly, 16, 2);
    }

    private void walkToSchool(CampusArt.P p, int w, int h, double t) {
        still(p, "walk-sky");
        // Trees and the street sliding by: a row of trees every 70 and paving lines every 24, on whole pixels.
        double scroll = (t * 40) % 70;
        piece(p, "walk-trees", -scroll, h - 150, 70, 0);
        piece(p, "walk-street", -(scroll * 2 % 24), h - 64, 24, 0);
        still(p, "walk-kerb");
        int frame = (int) (t * 9) % 6;
        piece(p, "school-bag", w * 0.45 - 20, h - 14 - 64, 13, 17);
        ComicArt.heroSprite(p, assets, 2, frame, w * 0.45, h - 14, 1.7, 1);
        // The strap over her shoulder.
        int sx = (int) (w * 0.45 - 12);
        piece(p, "school-bag-strap", sx, h - 14 - 76, 0, 0);
    }

    private void monsterMountain(CampusArt.P p, int w, int h, double t) {
        // An ominous dusk over a heap of maths monsters and piled-up code.
        Random r = new Random(5);
        String[] code = {"for(;;)", "while(1)", "x/0", "NULL", "{ }", "i++", "goto 10", "malloc()", "segfault", "if(", "return;", "#include"};
        int[] hillY = new int[21];
        for (int i = 0; i <= 20; i++) hillY[i] = r.nextInt(10);
        still(p, "monster-hill");
        // Monsters and code stacked on it, each bobbing on whole pixels.
        String[][] glyphs = {Glyphs.PLUS, Glyphs.TIMES, Glyphs.INTEGRAL, Glyphs.PI, Glyphs.SIGMA, Glyphs.EQUALS};
        int[] colours = {0xF3C309, 0xE8452C, 0x6BC6F2, 0x9B6BC8, 0x5CFF7A, 0xFF5FA8};
        for (int i = 0; i < 110; i++) {
            double x = 60 + r.nextDouble() * (w - 120);
            double peak = Math.exp(-Math.pow((x - w / 2.0) / (w / 3.4), 2));
            double top = h - 40 - peak * (h - 80);
            double y = top + r.nextDouble() * (h - 40 - top) * 0.85 + 6;
            double bob = Math.sin(t * 3 + i) * 1.2;
            if (i % 3 == 0) {
                String text = code[i % code.length];
                int colour = i % 2 == 0 ? 0x5CFF7A : 0xB6FFC4;
                piece(p, "monster-code-" + Art.slug(text) + (i % 2 == 0 ? "" : "-pale"), x - 20, y + bob, 0, 12);
            } else if (i % 5 == 1) {
                // A rolling zero with eyes.
                piece(p, "monster-zero", x, y + bob, 15, 15);
            } else {
                int k = i % glyphs.length;
                piece(p, "monster-glyph-" + k, x, y + bob, 18, 18);
            }
        }
        // The gate sign in front, and our hero, tiny, looking up.
        still(p, "monster-gate");
        ComicArt.heroSprite(p, assets, 1, 4, 64, h - 4, 1.1, 1);
    }

    List<ComicScreen.Page> intro2() {
        return List.of(
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::dormDesk, "Đêm trước kỳ thi Giải tích 1, ký túc xá..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    still(p, "dorm-lamp-wall");
                    bust(p, "dorm-sad-hero", t);
                }, null, ComicScreen.Bubble.say("Mai thi rồi... mà chưa học chữ nào.", 170, 70, 170, 160))),
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::notebookMonsters, "Bỗng trang vở động đậy..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    speed(p, "speed-night", t);
                    bust(p, "dorm-shock-hero", t);
                }, null, ComicScreen.Bubble.shout("Chúng nó bò ra khỏi vở?!", 170, 70, 170, 160))),
            page(
                panel(20, TOP, 450, FULL_H, (p, w, h, t) -> {
                    sparkle(p, "sparkle-coral", t);
                    bust(p, "dorm-excited-hero", t);
                }, null, ComicScreen.Bubble.shout("Một đêm là đủ!", 225, 70, 225, 150)),
                panel(490, TOP, 450, FULL_H, this::rainyNight, "Ra khỏi ký túc xá, về phía nhà thi đấu...")));
    }

    private void dormDesk(CampusArt.P p, int w, int h, double t) {
        // Window with rain streaks and lit windows across the way.
        still(p, "dorm-window");
        for (int i = 0; i < 14; i++) {
            int x = 32 + (i * 23) % 106, y = (int) ((i * 37 + t * 140) % 88) + 25;
            piece(p, "dorm-window-raindrop", x, y, 0, 0);
        }
        still(p, "dorm-desk");
        bust(p, "dorm-desk-hero", t);
        still(p, "dorm-desk-front");
    }

    private void notebookMonsters(CampusArt.P p, int w, int h, double t) {
        // An open notebook, squared paper, formulas on the page.
        int nx = 30, ny = 70, nw = w - 60, nh = h - 110;
        still(p, "notebook");
        // Some of them climbing out, with eyes.
        String[][] glyphs = {Glyphs.INTEGRAL, Glyphs.SIGMA, Glyphs.PI};
        int[] colours = {0x6BC6F2, 0x5CFF7A, 0x9B6BC8};
        for (int i = 0; i < 3; i++) {
            double rise = ((t * 0.6 + i * 0.33) % 1);
            double gx = nx + 60 + i * (nw - 120) / 2.0, gy = ny + nh * 0.6 - rise * 120;
            int k = i;
            piece(p, "notebook-glyph-" + i, gx, gy, 20, 20);
        }
        piece(p, "notebook-lim", nx + nw - 70, (int) (ny + 20 - Math.abs(Math.sin(t * 3)) * 16), 0, 12);
    }

    private void rainyNight(CampusArt.P p, int w, int h, double t) {
        still(p, "rainy-night");
        // Rain: forty drops, each on whole pixels.
        for (int i = 0; i < 40; i++) {
            int x = (i * 53) % w, y = (int) ((i * 41 + t * 220) % h);
            piece(p, "rain-drop", x, y, 2, 0);
        }
        ComicArt.heroSprite(p, assets, 2, (int) (t * 9) % 6, w * 0.3, h * 0.82, 1.3, 1);
    }

    List<ComicScreen.Page> intro3() {
        return List.of(
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::dawnPhone, "Rạng sáng hôm thi môn cuối..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    still(p, "dawn-sky");
                    bust(p, "dawn-ready-hero", t);
                }, null, ComicScreen.Bubble.say("Môn cuối rồi. Qua là ra trường!", 170, 70, 170, 160))),
            page(
                panel(20, TOP, LEFT_W, FULL_H, this::appleUp, "Ngoài sân, dưới gốc cây táo..."),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> {
                    speed(p, "speed-dawn", t);
                    bust(p, "apple-shock-hero", t);
                }, null, ComicScreen.Bubble.shout("Táo... rơi NGƯỢC lên trời?!", 170, 70, 170, 160))),
            page(
                panel(20, TOP, 450, FULL_H, (p, w, h, t) -> {
                    sparkle(p, "sparkle-amber", t);
                    bust(p, "newton-excited-hero", t);
                }, null, ComicScreen.Bubble.shout("Newton đấy à? Chiến luôn!", 225, 70, 225, 150)),
                panel(490, TOP, 450, FULL_H, this::labAtDawn, "Vào phòng thí nghiệm Vật lý, lên mái nhà...")));
    }

    private void dawnPhone(CampusArt.P p, int w, int h, double t) {
        // A dorm room at first light, the phone lighting up on the pillow.
        still(p, "dawn-room");
        // The phone, big, with the exam reminder; it buzzes now and then.
        boolean buzz = t % 1.5 < 0.4;
        int px = w - 136 + (buzz ? (int) Math.round(Math.sin(t * 60)) : 0), py = 26;
        piece(p, "dawn-phone", px, py, 2, 2);
        if (buzz) piece(p, "dawn-phone-buzz", px - 18, py + 30, 0, 0);
    }

    private void appleUp(CampusArt.P p, int w, int h, double t) {
        int tx = (int) (w * 0.28);
        still(p, "apple-yard");
        // One apple going the wrong way, with motion lines below it.
        double rise = (t * 50) % 150;
        int ax = tx + 46, ay = (int) (h - 60 - rise);
        piece(p, "apple-rising", ax, ay, 8, 12);
        ComicArt.heroSprite(p, assets, 1, 4, w * 0.76, h - 40, 1.2, -1);
    }
    private void labAtDawn(CampusArt.P p, int w, int h, double t) {
        still(p, "lab-at-dawn");
        ComicArt.heroSprite(p, assets, 2, (int) (t * 9) % 6, w * 0.26, h - 16, 1.0, 1);
    }

    List<ComicScreen.Page> callDad() {
        return List.of(
            page(
                panel(20, TOP, 450, FULL_H, (p, w, h, t) -> {
                    still(p, "call-wall");
                    bust(p, "call-cry-hero", t);
                    still(p, "call-phone-paper");
                }, "Sau buổi nhận quyết định...",
                    ComicScreen.Bubble.say("Bố ơi... con bị đuổi học rồi...", 225, 70, 225, 150)),
                panel(490, TOP, 450, FULL_H, (p, w, h, t) -> {
                    livingRoom(p, "living-room", t);
                    bust(p, "call-smug-dad", t);
                    still(p, "call-dad-phone");
                }, null, ComicScreen.Bubble.say("Chuyện nhỏ! Bố quen thầy GOAT.", 225, 70, 250, 150))),
            page(
                panel(20, TOP, 450, 300, (p, w, h, t) -> {
                    livingRoom(p, "living-room-short", t);
                    bust(p, "call-talk-dad", t);
                    still(p, "call-dad-phone-talk");
                }, null, ComicScreen.Bubble.say("Con lên phòng thầy GOAT. Cứ bảo là con của bố.", 170, 70, 300, 140)),
                panel(490, TOP, 450, 300, (p, w, h, t) -> {
                    sparkle(p, "sparkle-orange-short", t);
                    bust(p, "call-ready-hero", t);
                }, null, ComicScreen.Bubble.shout("Vâng ạ!", 330, 80, 230, 130)),
                panel(20, 348, 920, 168, this::goatDoor, "Tầng cao nhất, cuối hành lang...")));
    }

    private void goatDoor(CampusArt.P p, int w, int h, double t) {
        still(p, "goat-corridor");
        // The door, glowing at the edges: an animation on the clock where it stands.
        int dx = w - 150, dy = 10;
        moving(p, "goat-door", t);
        ComicArt.heroSprite(p, assets, 2, (int) (t * 8) % 6, 120 + (t * 20) % 200, h - 10, 0.9, 1);
    }

    List<ComicScreen.Page> farm() {
        return List.of(
            page(
                panel(20, TOP, 450, FULL_H, (p, w, h, t) -> {
                    // Inside a coach: a window with fields rushing by (bushes every 60, round every 40 ticks).
                    int wx = 20, wy = 30, ww = w - 40, wh = 110;
                    still(p, "coach");
                    moving(p, "coach-fields", t);
                    still(p, "coach-window");
                    bust(p, "coach-sad-hero", t);
                }, "Chuyến xe cuối ngày về quê.",
                    ComicScreen.Bubble.say("Thôi... về quê vậy.", 225, 240, 225, 290)),
                panel(490, TOP, 450, FULL_H, this::farmLand, "Một năm sau...")),
            page(
                panel(20, TOP, 560, FULL_H, (p, w, h, t) -> {
                    pond(p, "pond", t);
                    bust(p, "pond-happy-hero", t);
                    still(p, "pond-hat");
                    moving(p, "pond-fish-caught", t);
                }, null, ComicScreen.Bubble.say("Trồng rau nuôi cá... cũng vui mà!", 280, 60, 230, 130)),
                panel(RIGHT_X, TOP, RIGHT_W, FULL_H, (p, w, h, t) -> still(p, "the-end"), "Kết: Về quê làm giàu.")));
    }

    private void farmLand(CampusArt.P p, int w, int h, double t) {
        double hx = w * 0.35, feet = h * 0.86;
        still(p, "farm-land");
        // Our hero, in a conical hat, watering the vegetables.
        ComicArt.heroSprite(p, assets, 1, 4 + (int) (t * 6.5) % 4, hx, feet, 1.0, 1);
        still(p, "farm-hat");
        for (int i = 0; i < 5; i++) {
            double k = (t * 2 + i * 0.2) % 1;
            piece(p, "farm-water-drop", (int) (hx + 26 + k * 10), (int) (feet - 30 + k * 26), 0, 0);
        }
    }

    // A living room with the TV flickering between two pictures.
    private static void livingRoom(CampusArt.P p, String name, double t) {
        boolean on = (int) (t * 2) % 2 == 0;
        still(p, name + (on ? "" : "-flicker"));
    }

    private static void pond(CampusArt.P p, String name, double t) {
        int w = p.img.getWidth(), h = p.img.getHeight();
        still(p, name);
        // Ripples drifting across, on whole pixels.
        for (int i = 0; i < 12; i++) {
            int y = (int) (h * 0.5 + i * 10);
            piece(p, name + "-ripple", (int) ((i * 37 + t * 20) % w), y, 0, 0);
        }
        // Fish jumping in the background, its tail turning as it goes.
        double k = (t * 0.7) % 1;
        int tilt = (int) Math.round((k - 0.5) * 12);
        piece(p, name + "-fish-" + tilt, w * 0.85, h * 0.55 - Math.sin(k * Math.PI) * 40, 12, 12);
    }
}
