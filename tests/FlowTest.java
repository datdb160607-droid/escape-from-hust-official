import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

// Drives the real screens
public class FlowTest {
    static App app;
    static GamePanel panel;
    static String out;

    public static void main(String[] a) throws Exception {
        out = a[0];
        Path save = Path.of("save.json"), backup = Path.of(out, "save.backup.json");
        boolean hadSave = Files.exists(save);
        if (hadSave) Files.move(save, backup, StandardCopyOption.REPLACE_EXISTING);
        try {
            SwingUtilities.invokeAndWait(() -> {
                panel = new GamePanel();
                Save s = Save.load();
                s.musicVolume = 0;
                s.sfxVolume = 0;
                app = new App(new GameAssets(), panel, s, new Audio());
            });
            SwingUtilities.invokeAndWait(FlowTest::run);
        } finally {
            Files.deleteIfExists(save);
            if (hadSave) Files.move(backup, save, StandardCopyOption.REPLACE_EXISTING);
        }
        System.exit(0);
    }

    static void run() {
        try {
            app.showTitle();
            tick(60); shot("ui-1-title");
            key(KeyEvent.VK_SPACE); tick(30); shot("ui-2-menu");
            key(KeyEvent.VK_SPACE); tick(30);
            check("Chơi leads to level select", panel.screen() instanceof LevelSelectScreen);
            shot("ui-6-levels");
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_SPACE); tick(20); shot("ui-8-card-popup");
            key(KeyEvent.VK_SPACE); tick(40);
            check("first 'Vào thi' runs the tutorial", panel.screen() instanceof LevelScreen);
            key(KeyEvent.VK_ESCAPE); tick(10); shot("ui-9-pause");
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_DOWN); key(KeyEvent.VK_SPACE); tick(10); shot("ui-10-pause-keys");
            key(KeyEvent.VK_SPACE); tick(5);
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_SPACE); tick(20);
            check("pause → Về menu goes to the cards", panel.screen() instanceof LevelSelectScreen);

            // Open equipment before earning any points.
            app.save.tutorialDone = true;
            key(KeyEvent.VK_SPACE); tick(10); key(KeyEvent.VK_SPACE); tick(30); shot("ui-15-loadout");
            check("loadout screen shown", panel.screen() instanceof LoadoutScreen);
            key(KeyEvent.VK_LEFT);
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_RIGHT); tick(5); shot("ui-16-loadout-integral");
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_RIGHT);
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_SPACE); tick(30);
            check("Màn 1 opens with its comic", panel.screen() instanceof ComicScreen);
            key(KeyEvent.VK_ESCAPE); tick(30);
            check("level 1 started", panel.screen() instanceof LevelScreen);
            LevelScreen level = (LevelScreen) panel.screen();
            Loadout selected = new Loadout(Weapon.PI, Weapon.INTEGRAL, Passive.MOT_DEM);
            check("both weapons and the passive are available with zero points",
                app.save.coinsTaken(1).isEmpty() && level.hero().loadout().equals(selected));
            check("loadout persists", Save.load().loadout.equals(selected));
            tick(60); shot("ui-17-level");
            for (int i = 0; i < 3; i++) { level.hero().hurt(true); tick(100); }
            tick(1); level.hero().hurt(true); tick(50); shot("ui-18-death-progress");

            app.save.coinsTaken(1).add(0); app.save.coinsTaken(1).add(2); app.save.coinsTaken(1).add(4);
            app.showResults(1, new LevelHooks.Result(214, 2, 3, 3, 4, 1, false, 3, 5));
            tick(60 * 5); shot("ui-11-results");
            check("grade and collected points saved",
                Save.load().bestGrade.containsKey(1) && Save.load().coinsTaken(1).size() == 3);

            app.showSettings(new MainMenuScreen(app)); tick(20); shot("ui-19-settings");
            app.showControls(new MainMenuScreen(app)); tick(20); shot("ui-20-controls");
            Path save = Path.of("save.json");
            String json = Files.readString(save).replace("\"PI\", \"INTEGRAL\"", "\"SIGMA\", \"PLUS\"");
            Files.writeString(save, json.replaceFirst("\\{", "{\"weapons\":[\"PLUS\",\"SIGMA\"],"));
            Save legacy = Save.load();
            check("legacy Sigma is replaced and the surviving weapon keeps its slot",
                legacy.loadout.equals(new Loadout(Weapon.TIMES, Weapon.PLUS, Passive.MOT_DEM)));
            check("legacy migration preserves grades and collected points",
                legacy.bestGrade.containsKey(1) && legacy.coinsTaken(1).size() == 3);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void key(int code) {
        panel.controls().keyPressed(code);
        tick(1);
        panel.controls().keyReleased(code);
        tick(1);
    }

    static void tick(int n) {
        for (int i = 0; i < n; i++) {
            panel.screen().update(1 / 60.0, panel.controls());
            panel.controls().endTick();
        }
    }

    static void shot(String name) throws Exception {
        ImageIO.write(panel.snapshot(), "png", new File(out, name + ".png"));
    }

    static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
    }
}
