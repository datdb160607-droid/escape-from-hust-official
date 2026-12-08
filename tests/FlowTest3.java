import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

// Màn 3 through the menus
public class FlowTest3 {
    static App app;
    static GamePanel panel;
    static String out;

    public static void main(String[] a) throws Exception {
        out = a[0];
        Path save = Path.of("save.json"), backup = Path.of(out, "save.backup3.json");
        boolean hadSave = Files.exists(save);
        if (hadSave) Files.move(save, backup, StandardCopyOption.REPLACE_EXISTING);
        try {
            SwingUtilities.invokeAndWait(() -> {
                panel = new GamePanel();
                Save s = Save.load();
                s.musicVolume = 0;
                s.sfxVolume = 0;
                s.tutorialDone = true;
                app = new App(new GameAssets(), panel, s, new Audio());
            });
            SwingUtilities.invokeAndWait(FlowTest3::run);
        } finally {
            Files.deleteIfExists(save);
            if (hadSave) Files.move(backup, save, StandardCopyOption.REPLACE_EXISTING);
        }
        System.exit(0);
    }

    static void run() {
        try {
            app.showLevelSelect();
            tick(20);
            key(KeyEvent.VK_RIGHT); key(KeyEvent.VK_RIGHT); tick(5); shot("m3-1-cards");
            key(KeyEvent.VK_SPACE); tick(10); shot("m3-2-popup");
            check("Khó selected by default", app.save.difficultyName().equals("Khó"));
            key(KeyEvent.VK_DOWN);
            key(KeyEvent.VK_RIGHT);
            check("Right switches to Thường", app.save.difficultyName().equals("Thường") && Save.load().easy);
            key(KeyEvent.VK_LEFT);
            check("Left switches back to Khó", app.save.difficultyName().equals("Khó") && !Save.load().easy);
            key(KeyEvent.VK_ENTER);
            check("Enter switches to Thường", app.save.easy);
            key(KeyEvent.VK_RIGHT);
            check("Right cycles directly back to Khó", !app.save.easy);
            key(KeyEvent.VK_UP);
            key(KeyEvent.VK_SPACE); tick(20);
            check("Màn 3 card opens the loadout", panel.screen() instanceof LoadoutScreen);
            for (int i = 0; i < 3; i++) key(KeyEvent.VK_DOWN);
            key(KeyEvent.VK_SPACE); tick(20);
            check("Màn 3 opens with its comic", panel.screen() instanceof ComicScreen);
            for (int p = 1; p <= 3; p++) { tick(110); shot("m3-comic-" + p); key(KeyEvent.VK_SPACE); }
            tick(30);
            check("Màn 3 started", panel.screen() instanceof LevelScreen);
            check("Học bá locked before", !app.save.unlocked(Passive.HOC_BA));
            app.showResults(1, new LevelHooks.Result(200, 3, 3, 3, 6, 0, false, 5, 5));
            app.showResults(2, new LevelHooks.Result(200, 3, 3, 3, 6, 1, false, 5, 5));
            app.showResults(3, new LevelHooks.Result(220, 3, 3, 3, 6, 0, false, 5, 5));
            tick(60 * 5); shot("m3-results");
            check("Học bá unlocked after 3 normal clears", app.save.unlocked(Passive.HOC_BA));
            check("Quan hệ still locked (a death in Màn 2)", !app.save.unlocked(Passive.QUAN_HE));
            key(KeyEvent.VK_SPACE); tick(5);
            check("Màn 3 results lead to graduation", panel.screen() instanceof GraduationScreen);
            tick(60 * 3); shot("m3-grad-1");
            tick(60 * 3); shot("m3-grad-2");
            tick(60 * 2); shot("m3-grad-3");
            key(KeyEvent.VK_SPACE); tick(5);
            check("graduation returns to the menu", panel.screen() instanceof MainMenuScreen);
            app.showResults(2, new LevelHooks.Result(200, 3, 3, 3, 6, 0, false, 5, 5));
            check("Quan hệ unlocked after a perfect Màn 2", app.save.unlocked(Passive.QUAN_HE));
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
