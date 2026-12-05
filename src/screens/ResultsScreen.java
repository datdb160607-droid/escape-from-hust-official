import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.Locale;

// "Bảng điểm" after a level
final class ResultsScreen implements Screen {
    private final App app;
    private final LevelHooks.Result r;
    private final double grade;
    private final boolean firstClear;
    private double clock;

    private final int levelId;
    private final String unlockNote;

    ResultsScreen(App app, int levelId, LevelHooks.Result result, double grade, boolean firstClear, String unlockNote) {
        this.app = app;
        this.unlockNote = unlockNote;
        this.levelId = levelId;
        this.r = result;
        this.grade = grade;
        this.firstClear = firstClear;
        app.sound(Audio.Sfx.VICTORY);
    }

    static double grade(LevelHooks.Result r) {
        double time = r.seconds() <= 240 ? 2 : r.seconds() <= 360 ? 1.5 : r.seconds() <= 480 ? 1 : 0.5;
        double hearts = 2.5 * r.health() / Math.max(1, r.maxHealth());
        double parry = 2.0 * Math.min(3, r.parries()) / 3.0;
        double cards = 1.5 * Math.min(6, r.cardsUsed()) / 6.0;
        double difficulty = r.easy() ? 0.5 : 2;
        return Math.round((time + hearts + parry + cards + difficulty) * 2) / 2.0;
    }

    static String format(double grade) {
        String n = grade == Math.floor(grade) ? String.valueOf((int) grade) : String.format(Locale.ROOT, "%.1f", grade).replace('.', ',');
        return n + " - " + label(grade);
    }

    static String label(double grade) {
        if (grade >= 9) return "Xuất sắc";
        if (grade >= 8) return "Giỏi";
        if (grade >= 6.5) return "Khá";
        if (grade >= 5) return "Trung bình";
        return "Yếu";
    }

    private String[][] rows() {
        int s = (int) Math.round(r.seconds());
        return new String[][]{
            {"Thời gian", String.format("%d:%02d", s / 60, s % 60)},
            {"Tim còn lại", r.health() + " / " + r.maxHealth()},
            {"Parry", r.parries() + " / 3"},
            {"Thẻ Định lý đã dùng", r.cardsUsed() + " / 6"},
            {"Độ khó", r.easy() ? "Thường" : app.save.talentOn() ? "Lớp tài năng" : "Khó"},
            {"Điểm cộng", r.coinsTaken() + " / " + r.coinsTotal()},
        };
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        if (clock > 1.0 && controls.confirm()) {
            if (clock < 4.2) {
                clock = 4.2;            // skip the tally
            } else {
                app.sound(Audio.Sfx.MENU_SELECT);
                if (levelId == App.LEVEL_3) app.showGraduation();
                else app.showLevelSelect();
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        Ui.notebook(g, clock);
        Ui.big(g, "QUA MÔN!", Screen.WIDTH / 2.0, 54, 1.8, Ui.RED);
        Fonts.outlined(g, "Màn " + levelId + " · " + App.levelName(levelId), Fonts.f24, Screen.WIDTH / 2.0, 104, 0x2A2D33, Ui.PAPER);
        Ui.board(g, 120, 130, 460, 300);
        String[][] rows = rows();
        for (int i = 0; i < rows.length; i++) {
            if (clock < 0.6 + i * 0.45) break;
            int y = 166 + i * 44;
            Fonts.outlined(g, rows[i][0], Fonts.f24, 250, y, Ui.CHALK, Ui.INK);
            Fonts.outlined(g, rows[i][1], Fonts.f24, 480, y, Ui.GOLD, Ui.INK);
        }
        if (clock > 3.4) drawStamp(g, 760, 270, Math.min(1, (clock - 3.4) / 0.25));
        if (firstClear && clock > 3.9) {
            Fonts.outlined(g, "+" + App.FIRST_CLEAR_BONUS + " Điểm cộng thưởng lần đầu qua môn!", Fonts.f24,
                Screen.WIDTH / 2.0, 462, CampusArt.HUST_RED, Ui.PAPER);
        }
        if (unlockNote != null && clock > 4.0) {
            Fonts.outlined(g, unlockNote, Fonts.f24, Screen.WIDTH / 2.0, 488, Ui.GOLD, Ui.INK);
        }
        if (clock > 4.2 && (int) (clock * 2) % 2 == 0) {
            Fonts.outlined(g, Controls.text("Nhấn {JUMP} để tiếp tục"), Fonts.f24, Screen.WIDTH / 2.0, 518, 0x2A2D33, Ui.PAPER);
        }
    }

    private void drawStamp(Graphics2D g, int cx, int cy, double t) {
        Graphics2D s = (Graphics2D) g.create();
        s.translate(cx, cy);
        s.rotate(-0.18);
        double scale = 1 + (1 - t) * 1.5;
        s.scale(scale, scale);
        Stroke old = s.getStroke();
        s.setStroke(new BasicStroke(6));
        s.setColor(new Color(205, 22, 40, (int) (230 * t)));
        s.drawOval(-120, -100, 240, 200);
        s.setStroke(new BasicStroke(3));
        s.drawOval(-108, -88, 216, 176);
        s.setStroke(old);
        String number = grade == Math.floor(grade) ? String.valueOf((int) grade)
            : String.format(Locale.ROOT, "%.1f", grade).replace('.', ',');
        s.scale(2.2, 2.2);
        Fonts.outlined(s, number, Fonts.f36, 0, -10, CampusArt.HUST_RED, Ui.PAPER);
        s.scale(1 / 2.2, 1 / 2.2);
        Fonts.outlined(s, label(grade).toUpperCase(), Fonts.f24, 0, 52, CampusArt.HUST_RED, Ui.PAPER);
        s.dispose();
    }
}
