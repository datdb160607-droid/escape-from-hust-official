import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

// "Chọn môn thi": three level cards
final class LevelSelectScreen implements Screen {
    private final App app;
    private int index;
    private boolean popup;
    private int popupIndex;
    private double clock;
    private static BufferedImage thumbnail;

    LevelSelectScreen(App app) {
        this.app = app;
    }

    private int popupCard;

    private String[] popupItems() {
        String level = "Độ khó: " + app.save.difficultyName();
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
        if (controls.pressed(Controls.Action.LEFT)) { index = (index + 2) % 3; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.RIGHT)) { index = (index + 1) % 3; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.confirm()) {
            app.sound(Audio.Sfx.MENU_SELECT);
            popup = true;
            popupCard = index;
            popupIndex = 0;
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            app.showMainMenu();
        }
    }

    private void updatePopup(Controls controls) {
        String[] items = popupItems();
        int n = items.length;
        if (controls.pressed(Controls.Action.UP)) { popupIndex = (popupIndex + n - 1) % n; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { popupIndex = (popupIndex + 1) % n; app.sound(Audio.Sfx.MENU_MOVE); }
        String item = items[popupIndex];
        boolean toggle = item.startsWith("Độ khó") && (controls.pressed(Controls.Action.LEFT) || controls.pressed(Controls.Action.RIGHT));
        if (controls.confirm() || toggle) {
            app.sound(Audio.Sfx.MENU_SELECT);
            if (item.startsWith("Vào thi")) {
                if (popupCard == 2) {
                    app.showLoadout(app::enterLevel3);
                } else if (popupCard == 1) {
                    app.showLoadout(app::enterLevel2);
                } else {
                    if (!app.save.tutorialDone) app.startTutorial(true);
                    else app.showLoadout(app::enterLevel1);
                }
            } else if (item.equals("Hướng dẫn")) {
                app.startTutorial(false);
            } else if (item.startsWith("Độ khó")) {
                app.save.easy = !app.save.easy;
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

    @Override
    public void render(Graphics2D g) {
        Ui.notebook(g, clock);
        Ui.big(g, "CHỌN MÔN THI", Screen.WIDTH / 2.0, 46, 1.4, Ui.RED);
        String pick = "Độ khó: " + app.save.difficultyName();
        double pickX = Math.min(820, Screen.WIDTH - 12 - g.getFontMetrics(Fonts.f24).stringWidth(pick) / 2.0);
        Fonts.outlined(g, pick, Fonts.f24, pickX, 34, 0x2A2D33, Ui.PAPER);

        for (int i = 0; i < 3; i++) drawCard(g, i, 120 + i * 250, 120, 220, 290);
        if (popup) drawPopup(g);
        else Ui.subtitle(g, Controls.text("{LEFT}{RIGHT} chọn môn · {JUMP} mở tùy chọn"), clock);
    }

    private void drawCard(Graphics2D g, int i, int x, int y, int w, int h) {
        boolean on = index == i && !popup;
        int lift = on ? (int) (Math.sin(clock * 5) * 3) - 6 : 0;
        y += lift;
        int levelId = i + 1;
        Ui.card(g, x, y, w, h, 0xFFFDF5, on);
        Fonts.outlined(g, "MÀN " + (i + 1), Fonts.f24, x + w / 2.0, y + 24, Ui.RED, Ui.PAPER);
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

    private String[] difficultyNote() {
        if (app.save.easy) return new String[]{"Thường: boss đủ phase nhưng ra đòn chậm hơn 15%,", "nhận thêm 20% sát thương. Lồng ngoặc của TV thấp hơn."};
        return new String[]{"Khó: boss và mini-boss ra đòn ở tốc độ gốc."};
    }

    private void drawPopup(Graphics2D g) {
        Ui.dim(g, 0.45f);
        Ui.board(g, 240, 100, 480, 370);
        Fonts.outlined(g, "Màn " + (popupCard + 1) + " · " + App.levelName(popupCard + 1), Fonts.f24, Screen.WIDTH / 2.0, 128, Ui.GOLD, Ui.INK);
        String[] items = popupItems();
        Ui.menu(g, items, popupIndex, Screen.WIDTH / 2, 180, items.length > 5 ? 36 : 40, clock);
        // What the highlighted difficulty means, at the bottom of the board.
        boolean onDifficulty = items[popupIndex].startsWith("Độ khó");
        if (onDifficulty) {
            g.setColor(new Color(0x2A4634));
            g.fillRect(256, 384, 448, 2);
            String[] lines = difficultyNote();
            for (int i = 0; i < lines.length; i++) {
                Fonts.outlined(g, lines[i], Fonts.f12, Screen.WIDTH / 2.0, 404 + i * 20, Ui.CHALK, Ui.INK);
            }
        }
    }
}
