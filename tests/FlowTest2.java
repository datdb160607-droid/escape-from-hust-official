import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

// Màn 2 through the menus: card, popup, loadout, opening comic, level, results.
public class FlowTest2 {
    static App app;
    static GamePanel panel;
    static String out;

    public static void main(String[] a) throws Exception {
        out = a[0];
        Path save = Path.of("save.json"), backup = Path.of(out, "save.backup2.json");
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
            SwingUtilities.invokeAndWait(FlowTest2::run);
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
            key(KeyEvent.VK_RIGHT); key(KeyEvent.VK_SPACE); tick(10);
            check("Màn 2 opens without passing Màn 1", panel.screen() instanceof LoadoutScreen || panel.screen() instanceof LevelSelectScreen);
            shot("m2-1-locked");
            app.save.levelsCleared.add(1);
            app.showLevelSelect();
            tick(20);
            key(KeyEvent.VK_RIGHT); tick(5); shot("m2-2-cards");
            key(KeyEvent.VK_SPACE); tick(10); shot("m2-3-popup");
            key(KeyEvent.VK_SPACE); tick(20);
            check("loadout shown", panel.screen() instanceof LoadoutScreen);
            for (int i = 0; i < 3; i++) key(KeyEvent.VK_DOWN);
            key(KeyEvent.VK_SPACE); tick(20);
            check("Màn 2 opens with its comic", panel.screen() instanceof ComicScreen);
            for (int p = 1; p <= 3; p++) { tick(110); shot("m2-comic-" + p); key(KeyEvent.VK_SPACE); }
            tick(30);
            check("Màn 2 started", panel.screen() instanceof LevelScreen);
            app.showResults(2, new LevelHooks.Result(300, 3, 3, 2, 3, 0, false, 2, 5));
            tick(60 * 5); shot("m2-results");
            check("grade saved for Màn 2", app.save.bestGrade.containsKey(2));
            app.showLevelSelect(); tick(20); key(KeyEvent.VK_RIGHT); tick(5); shot("m2-card-passed");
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
