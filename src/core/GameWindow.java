import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.KeyStroke;

final class GameWindow extends JFrame {
    private static final long serialVersionUID = 1L;
    private final GamePanel panel;
    private boolean borderless;
    private Rectangle windowedBounds;

    GameWindow(GamePanel panel) {
        super("Escape from HUST");
        this.panel = panel;
        setContentPane(panel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(480, 300));
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent event) {
                panel.clearInput();
            }

            @Override
            public void windowGainedFocus(WindowEvent event) {
                panel.requestFocusInWindow();
            }
        });
        bindViewKey(KeyEvent.VK_F11, this::toggleFullScreen);
        setIconImages(icons());
    }

    // The game's icon for the title bar and taskbar, drawn like the exe's (tools/MakeIcon.java):
    // the hero's head on a HUST-red rounded square.
    private static java.util.List<java.awt.Image> icons() {
        java.util.List<java.awt.Image> out = new java.util.ArrayList<>();
        java.awt.image.BufferedImage sheet = GameAssets.load("hero/hust-p1.png");
        if (sheet == null) return out;
        java.awt.image.BufferedImage head = sheet.getSubimage(4 * 64 + 8, 128 + 40, 48, 48);
        for (int s : new int[]{16, 24, 32, 48, 64, 128, 256}) {
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(s, s, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = img.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new java.awt.Color(0x14161C));
            g.fillRoundRect(0, 0, s, s, s / 4, s / 4);
            g.setColor(new java.awt.Color(0xCD1628));
            int b = Math.max(1, s / 32);
            g.fillRoundRect(b, b, s - 2 * b, s - 2 * b, s / 4, s / 4);
            g.setColor(new java.awt.Color(0xF3C309));
            g.fillRect(b, s - s / 6, s - 2 * b, s / 16);
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(head, s / 16, s / 16, s - s / 8, s - s / 8, null);
            g.dispose();
            out.add(img);
        }
        return out;
    }

    void showGame(boolean fullScreen) {
        if (fullScreen) {
            showFullScreen();
        } else {
            showWindowed();
        }
        panel.start();
    }

    boolean isFullScreen() {
        return borderless;
    }

    void toggleFullScreen() {
        if (!borderless) {
            showFullScreen();
        } else {
            showWindowed();
        }
        panel.requestFocusInWindow();
    }

    private void showFullScreen() {
        Rectangle displayBounds = getGraphicsConfiguration().getBounds();
        if (isDisplayable()) {
            windowedBounds = getBounds();
            dispose();
        }
        panel.clearInput();
        borderless = true;
        setUndecorated(true);
        setBounds(displayBounds);
        setVisible(true);
    }

    private void showWindowed() {
        if (borderless) {
            dispose();
            borderless = false;
        }
        panel.clearInput();
        setUndecorated(false);
        pack();
        if (windowedBounds == null) {
            setLocationRelativeTo(null);
        } else {
            setBounds(windowedBounds);
        }
        setVisible(true);
    }

    private void bindViewKey(int code, Runnable action) {
        // A release toggles once even if the operating system repeats a held key.
        KeyStroke key = KeyStroke.getKeyStroke(code, 0, true);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, key);
        getRootPane().getActionMap().put(key, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }
}
