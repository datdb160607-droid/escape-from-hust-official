import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

// "Chọn môn thi": three level cards
final class LevelSelectScreen implements Screen {
    private static final int SHOP = 3;
    private final App app;
    private int index;           // 0-2 cards, 3 shop
    private boolean popup;
    private int popupIndex;
    private double clock;
    private static BufferedImage thumbnail;

    LevelSelectScreen(App app) {
        this.app = app;
        if (app.save.shopTutorialPending && !app.save.shopTutorialDone && app.shopGuide == 0) app.shopGuide = 1;
        if (app.shopGuide == 2) app.shopGuide = 3;     // came back from the shop
        if (app.shopGuide == 3) index = 0;
    }

    private boolean level2Open() {
        return true;           // open from the start (it used to need Màn 1 passed first)
    }

    private boolean cardOpen(int card) {
        return card == 0 || card == 1 && level2Open() || card == 2;
    }

    private int popupCard;

    private String[] popupItems() {
        String level = "Độ khó: " + app.save.difficultyPick();
        java.util.List<String> items = new java.util.ArrayList<>();
        if (popupCard == 0) {
            items.add(app.save.tutorialDone ? "Vào thi" : "Vào thi (học Hướng dẫn trước)");
            items.add("Hướng dẫn");
        } else {
            items.add("Vào thi");
        }
        items.add(level);
        if (app.save.devMode) {
            items.add("Đánh boss cuối (dev)");
            items.add("Thử kết ẩn (dev)");
        }
        items.add("Quay lại");
        return items.toArray(new String[0]);
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        if (popup) {
            updatePopup(controls);
            return;
        }
        if (index < SHOP) {
            if (controls.pressed(Controls.Action.LEFT)) { index = (index + 2) % 3; app.sound(Audio.Sfx.MENU_MOVE); }
            if (controls.pressed(Controls.Action.RIGHT)) { index = (index + 1) % 3; app.sound(Audio.Sfx.MENU_MOVE); }
            if (controls.pressed(Controls.Action.DOWN)) { index = SHOP; app.sound(Audio.Sfx.MENU_MOVE); }
        } else if (controls.pressed(Controls.Action.UP)) {
            index = 0;
            app.sound(Audio.Sfx.MENU_MOVE);
        }
        if (controls.confirm()) {
            if (index == SHOP) {
                app.sound(Audio.Sfx.MENU_SELECT);
                if (app.shopGuide == 1) app.shopGuide = 2;
                app.showShop(this);
            } else if (cardOpen(index)) {
                app.sound(Audio.Sfx.MENU_SELECT);
                popup = true;
                popupCard = index;
                popupIndex = 0;
            } else {
                app.sound(Audio.Sfx.HURT);   // locked
            }
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            app.showMainMenu();
        }
    }

    private double lockedNote;      // "not unlocked yet" message after trying to enter

    private void updatePopup(Controls controls) {
        lockedNote = Math.max(0, lockedNote - 1 / 60.0);
        String[] items = popupItems();
        int n = items.length;
        if (controls.pressed(Controls.Action.UP)) { popupIndex = (popupIndex + n - 1) % n; app.sound(Audio.Sfx.MENU_MOVE); lockedNote = 0; }
        if (controls.pressed(Controls.Action.DOWN)) { popupIndex = (popupIndex + 1) % n; app.sound(Audio.Sfx.MENU_MOVE); lockedNote = 0; }
        String item = items[popupIndex];
        boolean toggle = item.startsWith("Độ khó") && (controls.pressed(Controls.Action.LEFT) || controls.pressed(Controls.Action.RIGHT));
        if (controls.confirm() || toggle) {
            app.sound(Audio.Sfx.MENU_SELECT);
            if ((item.startsWith("Vào thi") || item.startsWith("Đánh boss")) && app.save.pickedLockedTalent()) {
                app.sound(Audio.Sfx.HURT);
                lockedNote = 2.0;
            } else if (item.startsWith("Vào thi")) {
                if (popupCard == 2) {
                    app.showLoadout(app::enterLevel3);
                } else if (popupCard == 1) {
                    app.showLoadout(app::enterLevel2);
                } else {
                    if (app.shopGuide == 3) app.shopGuide = 4;
                    if (!app.save.tutorialDone) app.startTutorial(true);
                    else app.showLoadout(app::enterLevel1);
                }
            } else if (item.equals("Hướng dẫn")) {
                app.startTutorial(false);
            } else if (item.startsWith("Độ khó")) {
                cycleDifficulty(controls.pressed(Controls.Action.LEFT) ? -1 : 1);
                app.save.write();
            } else if (item.startsWith("Đánh boss")) {
                app.startBoss(popupCard + 1);
            } else if (item.startsWith("Thử kết ẩn")) {
                app.callDad(popupCard + 1);
            } else {
                popup = false;
            }
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            popup = false;
        }
    }
    // Thường, Khó, Lớp tài năng (shown locked until all three levels are cleared on Khó).
    private void cycleDifficulty(int dir) {
        int now = app.save.easy ? 0 : app.save.talent ? 2 : 1;
        int next = ((now + dir) % 3 + 3) % 3;
        app.save.easy = next == 0;
        app.save.talent = next == 2;
    }

    @Override
    public void render(Graphics2D g) {
        Ui.notebook(g, clock);
        Ui.big(g, "CHỌN MÔN THI", Screen.WIDTH / 2.0, 46, 1.4, Ui.RED);
        // Wallet.
        g.setColor(new Color(CampusArt.HUST_YELLOW));
        g.fillOval(96, 22, 26, 26);
        g.setColor(new Color(CampusArt.HUST_RED));
        g.fillRect(106, 26, 6, 18);
        g.fillRect(100, 32, 18, 6);
        Fonts.outlined(g, "Điểm cộng: " + app.save.wallet(), Fonts.f24, 210, 34, 0x2A2D33, Ui.PAPER);
        String pick = "Độ khó: " + app.save.difficultyPick().replace(" (khóa)", "");
        double pickX = Math.min(820, Screen.WIDTH - 12 - g.getFontMetrics(Fonts.f24).stringWidth(pick) / 2.0);
        Fonts.outlined(g, pick, Fonts.f24, pickX, 34, app.save.talentOn() ? CampusArt.HUST_RED : 0x2A2D33, Ui.PAPER);

        for (int i = 0; i < 3; i++) drawCard(g, i, 120 + i * 250, 86, 220, 290);
        drawVendingMachine(g, Screen.WIDTH / 2, 396, index == SHOP);

        if (app.shopGuide == 1) {
            Ui.arrowDown(g, Screen.WIDTH / 2 + 110, 400, clock);
            Ui.subtitle(g, "Bạn có " + app.save.wallet() + " Điểm cộng! Xuống CĂNG TIN (↓) để mua đồ", clock);
        } else if (app.shopGuide == 3) {
            Ui.arrowDown(g, 230, 40, clock);
            Ui.subtitle(g, "Chọn Màn 1 → Vào thi: trước mỗi màn bạn được chọn trang bị", clock);
        }
        if (popup) drawPopup(g);
    }

    private void drawCard(Graphics2D g, int i, int x, int y, int w, int h) {
        boolean on = index == i && !popup;
        int lift = on ? (int) (Math.sin(clock * 5) * 3) - 6 : 0;
        y += lift;
        boolean open = cardOpen(i);
        int levelId = i + 1;
        Ui.card(g, x, y, w, h, open ? 0xFFFDF5 : 0xD8D5CC, on);
        Fonts.outlined(g, "MÀN " + (i + 1), Fonts.f24, x + w / 2.0, y + 24, open ? Ui.RED : 0x6B6B6B, Ui.PAPER);
        if (open) {
            g.drawImage(i == 0 ? thumbnail() : i == 1 ? thumbnail2() : thumbnail3(), x + 10, y + 44, w - 20, 120, null);
            g.setColor(new Color(Ui.INK));
            g.drawRect(x + 10, y + 44, w - 21, 119);
            Fonts.outlined(g, App.levelName(levelId), Fonts.f24, x + w / 2.0, y + 186, 0x2A2D33, 0xFFFDF5);
            Double best = app.save.bestGrade.get(levelId);
            String gradeText = best == null ? "Chưa thi" : "Điểm cao nhất: " + ResultsScreen.format(best);
            Fonts.outlined(g, gradeText, Fonts.f12, x + w / 2.0, y + 218, 0x2A2D33, 0xFFFDF5);
            int taken = app.save.coinsTaken(levelId).size();
            Fonts.outlined(g, "Điểm cộng nhặt được: " + taken + "/5", Fonts.f12, x + w / 2.0, y + 240, 0x2A2D33, 0xFFFDF5);
            if (app.save.levelsCleared.contains(levelId)) {
                g.setColor(new Color(CampusArt.HUST_RED));
                g.fillRect(x + w - 78, y + h - 34, 70, 24);
                Fonts.outlined(g, "QUA MÔN", Fonts.f12, x + w - 43, y + h - 23, 0xFFFFFF, CampusArt.HUST_RED);
            }
        } else {
            g.setColor(new Color(0xB4B0A6));
            g.fillRect(x + 10, y + 44, w - 20, 120);
            Fonts.outlined(g, "?", Fonts.f36, x + w / 2.0, y + 100, 0x8C8778, 0xB4B0A6);
            // Padlock.
            g.setColor(new Color(0x6B6B6B));
            g.fillRect(x + w / 2 - 18, y + 196, 36, 28);
            g.drawRect(x + w / 2 - 11, y + 182, 22, 16);
            Fonts.outlined(g, i == 1 ? "Qua Màn 1 để mở" : "Sắp ra mắt", i == 1 ? Fonts.f12 : Fonts.f24, x + w / 2.0, y + 252, 0x6B6B6B, 0xD8D5CC);
        }
    }

    private BufferedImage thumbnail() {
        if (thumbnail == null) {
            thumbnail = new BufferedImage(Screen.WIDTH, Screen.HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D t = thumbnail.createGraphics();
            Ui.campus(t, app.campus(), Level1.ARENA_LEFT + 120, 0);
            t.dispose();
        }
        return thumbnail;
    }

    private static BufferedImage thumbnail2;

    private BufferedImage thumbnail2() {
        if (thumbnail2 == null) {
            thumbnail2 = new BufferedImage(Screen.WIDTH, Screen.HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D t = thumbnail2.createGraphics();
            Ui.campus(t, app.campus2(), Level2.ARENA_LEFT - 700, 0);
            t.dispose();
        }
        return thumbnail2;
    }

    private static BufferedImage thumbnail3;

    private BufferedImage thumbnail3() {
        if (thumbnail3 == null) {
            thumbnail3 = new BufferedImage(Screen.WIDTH, Screen.HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D t = thumbnail3.createGraphics();
            Ui.campus(t, app.campus3(), Level3.ARENA_LEFT - 300, 0);
            t.dispose();
        }
        return thumbnail3;
    }

    static void drawVendingMachine(Graphics2D g, int cx, int top, boolean selected) {
        int w = 120, h = 130, x = cx - w / 2;
        g.setColor(new Color(selected ? Ui.GOLD : Ui.INK));
        g.fillRect(x - 5, top - 5, w + 10, h + 10);
        g.setColor(new Color(CampusArt.HUST_RED));
        g.fillRect(x, top, w, h);
        g.setColor(new Color(0x9E0F1E));
        g.fillRect(x + w - 10, top, 10, h);
        g.setColor(new Color(0x8FC3E8));
        g.fillRect(x + 10, top + 30, 70, 86);
        int[] items = {0xF3C309, 0x2C9AC4, 0x8E4FC8, 0x3E9C5A, 0xE0532A, 0xFFFFFF};
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++) {
                g.setColor(new Color(items[(r * 3 + c) % items.length]));
                g.fillRect(x + 16 + c * 22, top + 38 + r * 26, 14, 18);
            }
        g.setColor(new Color(0x14161C));
        g.fillRect(x + 86, top + 34, 26, 20);
        g.setColor(new Color(0x5CFF7A));
        g.fillRect(x + 90, top + 40, 5, 5);
        g.fillRect(x + 103, top + 40, 5, 5);
        g.fillRect(x + 92, top + 48, 14, 2);
        g.setColor(new Color(0xC9C4B6));
        g.fillRect(x + 88, top + 64, 22, 30);
        g.setColor(new Color(Ui.INK));
        g.fillRect(x + 10, top + h - 12, 70, 8);
        g.setColor(new Color(0xFFFFFF));
        g.fillRect(x + 6, top + 6, w - 12, 18);
        Fonts.outlined(g, "CĂNG TIN", Fonts.f12, cx, top + 14, CampusArt.HUST_RED, 0xFFFFFF);
    }

    private String[] difficultyNote() {
        if (app.save.easy) return new String[]{"Thường: boss đủ phase nhưng ra đòn chậm hơn 15%,", "nhận thêm 20% sát thương. Lồng ngoặc của TV thấp hơn."};
        if (!app.save.talent) return new String[]{"Khó: đúng như thiết kế gốc của game."};
        String[] about = {"Lớp tài năng: boss trâu hơn 35%, nhanh hơn 10%,", "phase cuối mỗi boss có thêm một đòn đặc biệt."};
        if (app.save.talentUnlocked()) return about;
        return new String[]{about[0], about[1], "Khóa: qua cả 3 màn ở mức Khó để mở."};
    }

    private void drawPopup(Graphics2D g) {
        Ui.dim(g, 0.45f);
        Ui.board(g, 240, 100, 480, 370);
        Fonts.outlined(g, "Màn " + (popupCard + 1) + " · " + App.levelName(popupCard + 1), Fonts.f24, Screen.WIDTH / 2.0, 128, Ui.GOLD, Ui.INK);
        String[] items = popupItems();
        Ui.menu(g, items, popupIndex, Screen.WIDTH / 2, 180, items.length > 5 ? 36 : 40, clock);
        // What the highlighted difficulty means, at the bottom of the board.
        boolean onDifficulty = items[popupIndex].startsWith("Độ khó");
        if (lockedNote > 0) {
            Fonts.outlined(g, "Lớp tài năng chưa mở khóa!", Fonts.f24, Screen.WIDTH / 2.0, 398, 0xFF6A6A, Ui.INK);
            Fonts.outlined(g, "Qua cả 3 màn ở mức Khó để mở.", Fonts.f12, Screen.WIDTH / 2.0, 428, Ui.CHALK, Ui.INK);
        } else if (onDifficulty) {
            g.setColor(new Color(0x2A4634));
            g.fillRect(256, 384, 448, 2);
            String[] lines = difficultyNote();
            for (int i = 0; i < lines.length; i++) {
                int rgb = lines[i].startsWith("Khóa") ? 0xFF8A8A : Ui.CHALK;
                Fonts.outlined(g, lines[i], Fonts.f12, Screen.WIDTH / 2.0, 404 + i * 20, rgb, Ui.INK);
            }
        }
        if (app.shopGuide == 3 || app.shopGuide == 4) Ui.subtitle(g, "Chọn \"Vào thi\" rồi chọn trang bị", clock);
    }
}
