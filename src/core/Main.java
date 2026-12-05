import java.util.List;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        List<String> options = List.of(args);
        System.setProperty("sun.java2d.d3d", "true");
        SwingUtilities.invokeLater(() -> {
            GameAssets assets = new GameAssets();
            GamePanel panel = new GamePanel();
            Save save = Save.load();
            App app = new App(assets, panel, save, new Audio());
            GameWindow window = new GameWindow(panel);
            app.window = window;

            // Developer shortcuts: --level1, --boss, --easy, --windowed.
            boolean toBoss = options.contains("--boss");
            if (options.contains("--level2") || options.contains("--level3")) {
                if (options.contains("--level3")) app.startLevel3(); else app.startLevel2();
                window.showGame(!options.contains("--windowed") && save.fullScreen);
                return;
            }
            if (options.contains("--easy")) save.easy = true;
            if (options.contains("--talent")) save.talent = true;
            if (options.contains("--level1") || toBoss) {
                app.startLevel1();
                if (toBoss && panel.screen() instanceof LevelScreen level) level.teleport(Level1.ARENA_LEFT - 100);
            } else {
                app.showTitle();
            }
            boolean fullScreen = !options.contains("--windowed") && save.fullScreen;
            window.showGame(fullScreen);
        });
    }
}
