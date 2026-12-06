import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Transparency;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.awt.image.VolatileImage;
import javax.swing.JPanel;
import javax.swing.Timer;

// Runs the fixed-step game loop and shows the current screen
@SuppressWarnings("serial")      // a Swing panel that is never serialized
final class GamePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    static final int BUFFER_SCALE = 2;
    private static final double STEP = 1.0 / 60.0;

    private final Controls controls = new Controls();
    private final BufferedImage buffer;
    private VolatileImage gpuBuffer;
    private final Timer timer;
    private Screen screen;
    private long lastTick;
    private double backlog;
    private double fps;
    private long lastFrame;
    private double renderMillis;

    GamePanel() {
        setPreferredSize(new Dimension(Screen.WIDTH, Screen.HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false); // Tab swaps weapons
        GraphicsConfiguration config = GraphicsEnvironment.getLocalGraphicsEnvironment()
            .getDefaultScreenDevice().getDefaultConfiguration();
        buffer = config.createCompatibleImage(Screen.WIDTH * BUFFER_SCALE, Screen.HEIGHT * BUFFER_SCALE,
            Transparency.OPAQUE);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                controls.keyPressed(event.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent event) {
                controls.keyReleased(event.getKeyCode());
            }
        });
        timer = new Timer(4, event -> tick());
        timer.setCoalesce(true);
    }

    void setScreen(Screen next) {
        screen = next;
    }

    Controls controls() {
        return controls;
    }

    Screen screen() {
        return screen;
    }

    void start() {
        lastTick = System.nanoTime();
        requestFocusInWindow();
        timer.start();
    }

    void clearInput() {
        controls.clear();
    }

    private void tick() {
        long now = System.nanoTime();
        double elapsed = Math.min(0.25, (now - lastTick) / 1e9);
        lastTick = now;
        backlog += elapsed;
        if (backlog < STEP) {
            return;
        }
        int steps = 0;
        while (backlog >= STEP && steps < 5) {
            if (screen != null) {
                screen.update(STEP, controls);
            }
            fade = Math.max(0, fade - STEP);
            controls.endTick();
            backlog -= STEP;
            steps++;
        }
        if (steps == 5) {
            backlog = 0;
        }
        double sinceFrame = (now - lastFrame) / 1e9;
        lastFrame = now;
        fps = fps * 0.9 + 0.1 / Math.max(sinceFrame, 1e-3);
        long r0 = System.nanoTime();
        renderBuffer();
        renderMillis = renderMillis * 0.9 + 0.1 * (System.nanoTime() - r0) / 1e6;
        repaint();
    }

    double fps() {
        return fps;
    }

    double renderMillis() {
        return renderMillis;
    }

    private void renderBuffer() {
        GraphicsConfiguration config = getGraphicsConfiguration();
        if (config == null) {
            draw(buffer.createGraphics());
            return;
        }
        // Render on the GPU when possible; fall back if the surface is lost.
        do {
            if (gpuBuffer == null || gpuBuffer.validate(config) == VolatileImage.IMAGE_INCOMPATIBLE) {
                gpuBuffer = config.createCompatibleVolatileImage(buffer.getWidth(), buffer.getHeight());
            }
            draw(gpuBuffer.createGraphics());
        } while (gpuBuffer.contentsLost());
    }

    private void draw(Graphics2D canvas) {
        canvas.scale(BUFFER_SCALE, BUFFER_SCALE);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        canvas.setColor(Color.BLACK);
        canvas.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
        if (screen != null) {
            screen.render(canvas);
        }
        if (paperFilter) drawPaperFilter(canvas);
        if (fade > 0) {
            canvas.setColor(new Color(0, 0, 0, (int) Math.min(255, fade / FADE_SECONDS * 255)));
            canvas.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
        }
        canvas.dispose();
    }

    private static final double FADE_SECONDS = 0.35;
    private double fade;
    private boolean paperFilter;
    private BufferedImage paperOverlay;
    private final java.util.Random grain = new java.util.Random();

    void fadeIn() {
        fade = FADE_SECONDS;
    }

    void setPaperFilter(boolean on) {
        paperFilter = on;
    }

    private void drawPaperFilter(Graphics2D g) {
        if (paperOverlay == null) {
            paperOverlay = new BufferedImage(Screen.WIDTH, Screen.HEIGHT, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < Screen.HEIGHT; y++)
                for (int x = 0; x < Screen.WIDTH; x++) {
                    double dx = (x - Screen.WIDTH / 2.0) / (Screen.WIDTH / 2.0), dy = (y - Screen.HEIGHT / 2.0) / (Screen.HEIGHT / 2.0);
                    double v = Math.max(0, dx * dx * 0.6 + dy * dy * 0.8 - 0.45);
                    int a = (int) Math.min(90, v * 120);
                    int colour = 0x2A1E10, alpha = a;
                    if (x % 24 == 0 || y % 24 == 0) {
                        colour = 0x3C6EA8;
                        alpha = Math.max(a, 11);
                    }
                    paperOverlay.setRGB(x, y, (alpha << 24) | colour);
                }
        }
        g.drawImage(paperOverlay, 0, 0, null);
        g.setColor(new Color(60, 40, 20, 40));
        for (int i = 0; i < 70; i++) g.fillRect(grain.nextInt(Screen.WIDTH), grain.nextInt(Screen.HEIGHT), 2, 2);
    }

    BufferedImage snapshot() {
        double savedFade = fade;
        fade = 0;                    // screenshots show the screen itself, not the fade-in
        draw(buffer.createGraphics());
        fade = savedFade;
        BufferedImage copy = new BufferedImage(buffer.getWidth(), buffer.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(buffer, 0, 0, null);
        g.dispose();
        return copy;
    }

    private Rectangle viewport() {
        double scale = Math.min(getWidth() / (double) Screen.WIDTH, getHeight() / (double) Screen.HEIGHT);
        int width = (int) Math.round(Screen.WIDTH * scale);
        int height = (int) Math.round(Screen.HEIGHT * scale);
        return new Rectangle((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D display = (Graphics2D) graphics;
        Rectangle view = viewport();
        double deviceScale = display.getTransform().getScaleY();
        boolean shrinking = view.height * deviceScale < buffer.getHeight();
        display.setRenderingHint(RenderingHints.KEY_INTERPOLATION, shrinking
            ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        display.drawImage(gpuBuffer != null ? gpuBuffer : buffer, view.x, view.y, view.width, view.height, null);
    }
}
