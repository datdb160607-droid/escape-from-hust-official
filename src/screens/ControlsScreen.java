import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

// Shows every action with its key; Z on a row waits for a new key
final class ControlsScreen implements Screen {
    private static final Controls.Action[] ACTIONS = {
        Controls.Action.LEFT, Controls.Action.RIGHT, Controls.Action.UP, Controls.Action.DOWN, Controls.Action.JUMP,
        Controls.Action.SHOOT, Controls.Action.DASH, Controls.Action.LOCK, Controls.Action.SPECIAL, Controls.Action.SWAP,
        Controls.Action.AIM_HIGH};
    private static final String[] NAMES = {
        "Sang trái", "Sang phải", "Ngắm lên", "Cúi / ngắm xuống", "Nhảy · nhảy đôi · parry",
        "Bắn", "Lướt", "Đứng khóa hướng", "Chiêu đặc biệt", "Đổi vũ khí", "Ngắm thẳng lên"};

    private final App app;
    private final Screen back;
    private int index;
    private boolean waiting;
    private double clock;

    ControlsScreen(App app, Screen back) {
        this.app = app;
        this.back = back;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        int rows = ACTIONS.length + 2;
        if (waiting) {
            int key = controls.anyPressedKey();
            if (key == KeyEvent.VK_ESCAPE) {
                waiting = false;
            } else if (key >= 0 && key != KeyEvent.VK_F11) {
                controls.rebind(ACTIONS[index], key);
                waiting = false;
                app.sound(Audio.Sfx.MENU_SELECT);
                app.saveSettingsAndKeys();
                controls.clear();
            }
            return;
        }
        if (controls.pressed(Controls.Action.UP)) { index = (index + rows - 1) % rows; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { index = (index + 1) % rows; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.CONFIRM) || controls.pressed(Controls.Action.JUMP)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            if (index < ACTIONS.length) {
                waiting = true;
                controls.clear();
            } else if (index == ACTIONS.length) {
                controls.restoreDefaults();
                app.saveSettingsAndKeys();
            } else {
                app.go(back);
            }
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            app.go(back);
        }
    }

    @Override
    public void render(Graphics2D g) {
        Ui.notebook(g, clock);
        Ui.big(g, "ĐỔI PHÍM", Screen.WIDTH / 2.0, 50, 1.3, Ui.RED);
        Ui.board(g, 180, 86, 600, 420);
        Controls c = app.controls();
        for (int i = 0; i < ACTIONS.length + 2; i++) {
            int y = 116 + i * 30;
            boolean on = i == index;
            if (on) {
                g.setColor(new Color(255, 255, 255, 30));
                g.fillRect(196, y - 18, 568, 30);
                Ui.pointer(g, 206, y - 3, Ui.GOLD);
            }
            if (i < ACTIONS.length) {
                Fonts.outlined(g, NAMES[i], Fonts.f24, 380, y - 4, on ? Ui.GOLD : Ui.CHALK, Ui.INK);
                if (on && waiting) {
                    Fonts.outlined(g, (int) (clock * 3) % 2 == 0 ? "Nhấn phím mới..." : "", Fonts.f24, 630, y - 4, 0xFFFFFF, Ui.INK);
                } else {
                    Ui.keycap(g, Ui.keyName(c.keyFor(ACTIONS[i])), 590, y - 16);
                }
            } else {
                String label = i == ACTIONS.length ? "Khôi phục mặc định" : "Quay lại";
                Fonts.outlined(g, label, Fonts.f24, 480, y - 4, on ? Ui.GOLD : Ui.CHALK, Ui.INK);
            }
        }
        Fonts.outlined(g, "Esc luôn là Tạm dừng · F11 bật/tắt toàn màn hình", Fonts.f12,
            Screen.WIDTH / 2.0, Screen.HEIGHT - 18, 0x2A2D33, Ui.PAPER);
    }
}
