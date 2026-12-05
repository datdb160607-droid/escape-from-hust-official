import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

// Before every level: two weapons and one passive from what you own
final class LoadoutScreen implements Screen {
    private final App app;
    private final Runnable start;
    private Weapon first, second;
    private Passive passive;
    private int row;            // 0 weapon 1, 1 weapon 2, 2 passive, 3 start
    private double clock;

    LoadoutScreen(App app, Runnable start) {
        this.app = app;
        this.start = start;
        Loadout l = app.save.loadout;
        first = app.save.ownsWeapon(l.first()) ? l.first() : Weapon.PLUS;
        second = app.save.ownsWeapon(l.second()) && l.second() != first ? l.second() : Weapon.TIMES;
        passive = app.save.ownsPassive(l.passive()) ? l.passive() : Passive.NONE;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        if (controls.pressed(Controls.Action.UP)) { row = (row + 3) % 4; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { row = (row + 1) % 4; app.sound(Audio.Sfx.MENU_MOVE); }
        int dir = controls.pressed(Controls.Action.RIGHT) ? 1 : controls.pressed(Controls.Action.LEFT) ? -1 : 0;
        if (dir != 0 && row < 3) {
            app.sound(Audio.Sfx.MENU_MOVE);
            if (row == 0) first = cycle(first, second, dir);
            else if (row == 1) second = cycle(second, first, dir);
            else passive = cyclePassive(dir);
        }
        if (controls.confirm()) {
            if (row < 3) {
                row = 3;
                app.sound(Audio.Sfx.MENU_MOVE);
            } else {
                app.sound(Audio.Sfx.MENU_SELECT);
                app.save.loadout = new Loadout(first, second, passive);
                if (app.shopGuide == 4) {
                    app.shopGuide = 0;
                    app.save.shopTutorialDone = true;
                    app.save.shopTutorialPending = false;
                }
                app.save.write();
                start.run();
            }
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            app.showLevelSelect();
        }
    }

    private Weapon cycle(Weapon current, Weapon other, int dir) {
        List<Weapon> owned = app.save.ownedWeapons();
        int i = owned.indexOf(current);
        for (int k = 0; k < owned.size(); k++) {
            i = Math.floorMod(i + dir, owned.size());
            if (owned.get(i) != other) return owned.get(i);
        }
        return current;
    }

    private Passive cyclePassive(int dir) {
        List<Passive> owned = app.save.ownedPassives();
        int i = owned.indexOf(passive);
        return owned.get(Math.floorMod(i + dir, owned.size()));
    }

    @Override
    public void render(Graphics2D g) {
        Ui.notebook(g, clock);
        Ui.big(g, "CHỌN TRANG BỊ", Screen.WIDTH / 2.0, 52, 1.4, Ui.RED);
        Ui.board(g, 130, 100, 700, 280);
        String[] labels = {"Vũ khí 1", "Vũ khí 2", "Nội tại"};
        for (int i = 0; i < 3; i++) {
            int y = 150 + i * 80;
            boolean on = row == i;
            if (on) {
                g.setColor(new Color(255, 255, 255, 30));
                g.fillRect(146, y - 30, 668, 64);
                Ui.pointer(g, 160, y, Ui.GOLD);
            }
            Fonts.outlined(g, labels[i], Fonts.f24, 250, y - 2, on ? Ui.GOLD : Ui.CHALK, Ui.INK);
            g.setColor(new Color(0x2A2E36));
            g.fillRect(360, y - 26, 52, 52);
            if (i < 2) {
                Weapon w = i == 0 ? first : second;
                Glyphs.draw(g, w.glyph, 386, y, 5, w.core, w.glow);
                Fonts.outlined(g, "<  " + w.displayName + "  >", Fonts.f24, 560, y - 12, Ui.CHALK, Ui.INK);
                Fonts.outlined(g, "Chiêu: " + w.specialName, Fonts.f12, 560, y + 14, 0xB9C2B4, Ui.INK);
            } else {
                Fonts.outlined(g, passive.icon(), passive.icon().length() > 2 ? Fonts.f12 : Fonts.f24, 386, y - 2,
                    passive.secret() ? 0xFF4A4A : Ui.GOLD, Ui.INK);
                Fonts.outlined(g, "<  " + passive.displayName + "  >", Fonts.f24, 560, y - 12, Ui.CHALK, Ui.INK);
                Fonts.outlined(g, passive.description, Fonts.f12, 560, y + 14, passive.secret() ? 0xFF4A4A : 0xB9C2B4, Ui.INK);
            }
        }
        boolean on = row == 3;
        int bx = Screen.WIDTH / 2 - 110, by = 400;
        Ui.card(g, bx, by, 220, 46, on ? CampusArt.HUST_RED : 0x9E0F1E, on);
        Fonts.outlined(g, "VÀO THI!", Fonts.f24, Screen.WIDTH / 2.0, by + 20, 0xFFFFFF, Ui.INK);
        if (app.shopGuide == 4) Ui.subtitle(g, Controls.text("{UP}{DOWN} chọn ô · {LEFT} {RIGHT} đổi món · {JUMP} để bắt đầu"), clock);
        else Fonts.outlined(g, Controls.text("{SWAP} đổi qua lại 2 vũ khí trong trận"), Fonts.f12, Screen.WIDTH / 2.0, Screen.HEIGHT - 16, 0x2A2D33, Ui.PAPER);
    }
}
