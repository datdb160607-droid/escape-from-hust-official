import java.awt.Color;
import java.awt.Graphics2D;

// The canteen: a talking vending machine selling weapons
final class ShopScreen implements Screen {
    // One thing for sale: a weapon or a passive
    private record Item(Weapon weapon, Passive passive, int price, String name, String[] lines) {}

    private static final Item[] ITEMS = items();

    private static Item[] items() {
        java.util.List<Item> list = new java.util.ArrayList<>();
        list.add(new Item(Weapon.INTEGRAL, null, 4, "Tích phân",
            new String[]{"Bắn: đạn tự tìm mục tiêu.", "Chiêu: Miền tích phân bám theo quái."}));
        list.add(new Item(Weapon.PI, null, 4, "Số Pi",
            new String[]{"Bắn: bay ra rồi quay về, xuyên qua.", "Chiêu: Vòng tròn π quay quanh người, chặn đạn."}));
        list.add(new Item(Weapon.SIGMA, null, 4, "Tổng Σ",
            new String[]{"Bắn: giữ càng lâu càng thêm số hạng (1 → 4 viên).", "Chiêu: quạt 6 viên; cường hóa: mưa Σ từ trên trời."}));
        for (Passive p : Passive.values()) {
            if (p == Passive.NONE) continue;
            String second = p.unlock != null ? "Cách mở: " + p.unlock + "." : "Nội tại · đeo 1 cái mỗi màn.";
            list.add(new Item(null, p, p.price, p.displayName, new String[]{p.description, second}));
        }
        return list.toArray(new Item[0]);
    }
    private final App app;
    private final Screen back;
    private int index;
    private double clock;
    private String speech = "Chào bạn! Mua gì nào?";
    private double happy;

    ShopScreen(App app, Screen back) {
        this.app = app;
        this.back = back;
    }

    private boolean owned(Item item) {
        return item.weapon() != null ? app.save.ownsWeapon(item.weapon()) : app.save.ownsPassive(item.passive());
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        happy = Math.max(0, happy - dt);
        if (controls.pressed(Controls.Action.UP)) { index = (index + ITEMS.length - 1) % ITEMS.length; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { index = (index + 1) % ITEMS.length; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.confirm()) {
            Item item = ITEMS[index];
            if (owned(item)) {
                speech = "Bạn có món này rồi mà!";
                app.sound(Audio.Sfx.MENU_MOVE);
            } else if (item.passive() != null && item.passive().unlock != null) {
                speech = "Món này không bán đâu, phải tự mở!";
                app.sound(Audio.Sfx.MENU_MOVE);
            } else if (app.save.wallet() < item.price()) {
                speech = "Chưa đủ Điểm cộng rồi... cần " + item.price() + ".";
                app.sound(Audio.Sfx.HURT);
            } else {
                app.save.coinsSpent += item.price();
                if (item.weapon() != null) app.save.weapons.add(item.weapon());
                else app.save.passives.add(item.passive());
                app.save.write();
                speech = "Cảm ơn nhé! Nhớ chọn nó trong trang bị.";
                happy = 1.5;
                app.sound(Audio.Sfx.BUY);
            }
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            if (app.shopGuide == 2) {
                app.shopGuide = 3;
                app.showLevelSelect();       // fresh cards screen with Màn 1 selected
            } else {
                app.go(back);
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        // Canteen wall tiles.
        g.setColor(new Color(0xE9E2CF));
        g.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
        g.setColor(new Color(0xD3CAB2));
        for (int y = 0; y < Screen.HEIGHT; y += 40) g.fillRect(0, y, Screen.WIDTH, 2);
        for (int x = 0; x < Screen.WIDTH; x += 40) g.fillRect(x, 0, 2, 380);
        g.setColor(new Color(0x9B6A3F));
        g.fillRect(0, 380, Screen.WIDTH, 160);
        g.setColor(new Color(0x7A512F));
        for (int x = 0; x < Screen.WIDTH; x += 96) g.fillRect(x, 380, 2, 160);
        Ui.big(g, "CĂNG TIN", 250, 46, 1.4, Ui.RED);

        // The machine, large.
        Graphics2D m = (Graphics2D) g.create();
        m.translate(70, 120);
        m.scale(2.4, 2.4);
        LevelSelectScreen.drawVendingMachine(m, 75, 0, false);
        m.dispose();
        // Its face on the little screen (redrawn bigger).
        int fx = 70 + (int) (2.4 * (75 - 60 + 86)), fy = 120 + (int) (2.4 * 34);
        g.setColor(new Color(0x14161C));
        g.fillRect(fx, fy, 62, 48);
        g.setColor(new Color(0x5CFF7A));
        int blink = (int) (clock * 2.3) % 6 == 0 ? 2 : 10;
        g.fillRect(fx + 10, fy + 12, 10, blink);
        g.fillRect(fx + 42, fy + 12, 10, blink);
        if (happy > 0) {
            g.fillRect(fx + 14, fy + 32, 34, 4);
            g.fillRect(fx + 10, fy + 28, 4, 4);
            g.fillRect(fx + 48, fy + 28, 4, 4);
        } else {
            g.fillRect(fx + 18, fy + 34, 26, 4);
        }
        // Speech bubble.
        g.setFont(Fonts.f24);
        int bw = Math.max(260, g.getFontMetrics().stringWidth(speech) + 30);
        g.setColor(new Color(Ui.INK));
        g.fillRect(40, 70, bw + 4, 44);
        g.setColor(Color.WHITE);
        g.fillRect(42, 72, bw, 40);
        g.fillPolygon(new int[]{200, 230, 214}, new int[]{112, 112, 128}, 3);
        Fonts.outlined(g, speech, Fonts.f24, 42 + bw / 2.0, 90, 0x2A2D33, 0xFFFFFF);

        // Wallet and the list.
        Fonts.outlined(g, "Điểm cộng: " + app.save.wallet() + (app.save.devMode ? " (dev)" : ""), Fonts.f24, 760, 46, 0x2A2D33, 0xE9E2CF);
        Ui.board(g, 470, 74, 470, 336);
        for (int i = 0; i < ITEMS.length; i++) {
            Item item = ITEMS[i];
            int y = 102 + i * 31;
            boolean on = i == index;
            if (on) {
                g.setColor(new Color(255, 255, 255, 30));
                g.fillRect(480, y - 15, 450, 30);
                Ui.pointer(g, 488, y, Ui.GOLD);
            }
            icon(g, item, 520, y);
            Fonts.outlined(g, item.name(), Fonts.f24, 690, y - 2, on ? Ui.GOLD : Ui.CHALK, Ui.INK);
            boolean earned = item.passive() != null && item.passive().unlock != null;
            String price = owned(item) ? "Đã có" : earned ? "Khóa" : item.price() + " điểm";
            int colour = owned(item) ? 0x9CFF8A : earned ? 0xFF6A6A : Ui.CHALK;
            Fonts.outlined(g, price, Fonts.f12, 890, y, colour, Ui.INK);
        }
        // Description of the selected item, wrapped to the card.
        Item sel = ITEMS[index];
        Ui.card(g, 470, 418, 470, 96, 0xFFFDF5, false);
        java.util.List<String> lines = new java.util.ArrayList<>(Ui.wrap(g, sel.lines()[0], Fonts.f12, 440));
        int secretLines = sel.passive() != null && sel.passive().secret() ? lines.size() : 0;
        lines.addAll(Ui.wrap(g, sel.lines()[1], Fonts.f12, 440));
        for (int i = 0; i < Math.min(4, lines.size()); i++) {
            Fonts.outlined(g, lines.get(i), Fonts.f12, 705, 436 + i * 20, i < secretLines ? 0xE0202E : 0x2A2D33, 0xFFFDF5);
        }
        if (app.shopGuide == 2) Ui.subtitle(g, Controls.text("{UP}{DOWN} chọn món · {JUMP} mua · Esc quay lại"), clock);
    }

    private void icon(Graphics2D g, Item item, int cx, int cy) {
        g.setColor(new Color(0x2A2E36));
        g.fillRect(cx - 14, cy - 14, 28, 28);
        if (item.weapon() != null) {
            Glyphs.draw(g, item.weapon().glyph, cx, cy, 3, item.weapon().core, item.weapon().glow);
        } else {
            Passive p = item.passive();
            Fonts.outlined(g, p.icon(), Fonts.f12, cx, cy - 1, p.secret() ? 0xFF4A4A : Ui.GOLD, Ui.INK);
        }
    }
}