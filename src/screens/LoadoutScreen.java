import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

// Before every level: two weapons and one available passive
final class LoadoutScreen implements Screen {
    private static final List<Weapon> WEAPONS = List.of(Weapon.values());
    private final App app;
    private final Runnable start;
    private final List<Passive> passives;
    private Weapon first, second;
    private Passive passive;
    private int row;            // 0 weapon 1, 1 weapon 2, 2 passive, 3 start
    private double clock;

    LoadoutScreen(App app, Runnable start) {
        this.app = app;
        this.start = start;
        passives = app.save.availablePassives();
        Loadout l = app.save.loadout;
        first = l.first();
        second = l.second();
        passive = passives.contains(l.passive()) ? l.passive() : Passive.NONE;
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
                app.save.write();
                start.run();
            }
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            app.showLevelSelect();
        }
    }

    private Weapon cycle(Weapon current, Weapon other, int dir) {
        int i = Math.floorMod(WEAPONS.indexOf(current) + dir, WEAPONS.size());
        if (WEAPONS.get(i) == other) i = Math.floorMod(i + dir, WEAPONS.size());
        return WEAPONS.get(i);
    }

    private Passive cyclePassive(int dir) {
        return passives.get(Math.floorMod(passives.indexOf(passive) + dir, passives.size()));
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
                Fonts.outlined(g, w.shotDescription + " · Chiêu: " + w.specialName, Fonts.f12, 560, y + 14, 0xB9C2B4, Ui.INK);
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
        Ui.subtitle(g, Controls.text("{UP}{DOWN} chọn ô · {LEFT}{RIGHT} đổi trang bị · {SWAP} đổi vũ khí trong trận"), clock);
    }
}
