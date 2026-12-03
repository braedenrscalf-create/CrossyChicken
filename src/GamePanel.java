import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.*;

public class GamePanel extends JPanel implements Runnable {
    private final int TILE_SIZE = 40;
    private final int MAX_SCREEN_COL = 23;
    private final int MAX_SCREEN_ROW = 17;
    private final int SCREEN_WIDTH = MAX_SCREEN_COL * TILE_SIZE; // 920
    private final int SCREEN_HEIGHT = MAX_SCREEN_ROW * TILE_SIZE; // 680

    private Thread gameThread;
    private final int FPS = 60;

    // Tile Map: 0 = Grass, 1 = Road, 2 = Water, 3 = Wall
    private final int[][] tileMap = {
        {3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3},
        {3, 3, 2, 3, 3, 2, 3, 3, 3, 3, 2, 3, 3, 3, 2, 3, 3, 2, 3, 3, 3, 2, 3},
        {3, 3, 0, 3, 3, 0, 3, 3, 3, 3, 0, 3, 3, 3, 0, 3, 3, 0, 3, 3, 3, 0, 3},
        {3, 3, 0, 3, 3, 0, 3, 3, 3, 3, 0, 3, 3, 3, 0, 3, 3, 0, 3, 3, 3, 0, 3},
        {3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
        {3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
        {3, 0, 0, 3, 3, 0, 0, 0, 3, 0, 0, 0, 3, 0, 0, 0, 0, 0, 0, 3, 0, 0, 3},
        {3, 0, 0, 3, 3, 0, 0, 0, 3, 0, 0, 0, 3, 0, 0, 0, 0, 0, 0, 3, 0, 0, 3},
        {3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
        {3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
        {3, 0, 0, 3, 0, 0, 0, 0, 3, 0, 0, 0, 3, 0, 0, 0, 0, 0, 0, 3, 0, 0, 3},
        {3, 0, 0, 3, 0, 0, 0, 0, 3, 0, 0, 0, 3, 0, 0, 0, 0, 0, 0, 3, 0, 0, 3},
        {3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
        {3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3},
        {3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3},
        {3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3},
        {3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3}
    };

    private int spawnX, spawnY;
    private final Color chickenColor;
    private Chicken chicken;
    private final List<Car> cars = new ArrayList<>();
    // CopyOnWriteArrayList: the game thread removes keys while the Swing thread paints them
    private final List<CollectibleKey> keys = new CopyOnWriteArrayList<>();
    private int collectedKeys = 0;

    private volatile long startTime;
    private volatile boolean hardMode = false;
    private static final int NORMAL_TIME_LIMIT_SECONDS = 60;
    private static final int HARD_TIME_LIMIT_SECONDS = 30;
    private static final int HARD_CAR_SPEED = 5;
    private static final long ROAD_SPAWN_STAGGER_MILLIS = 1000;
    private static final long PLAYER_MOVE_DELAY_MILLIS = 150;
    // How long the "YOU WIN!" / "TIME'S UP!" message stays up before the game resets
    private static final long END_SCREEN_MILLIS = 2000;
    private volatile boolean gameOver = false;
    private volatile boolean hasWon = false;
    private volatile long timeLeft = NORMAL_TIME_LIMIT_SECONDS;
    private volatile long endTime;
    private long lastPlayerMoveTime;

    // Pause state variables
    private volatile boolean isPaused = false;
    private volatile long pauseStartTime = 0;
    private int pauseMenuSelection = 0; // 0 = Resume, 1 = Quit to Title
    private final String[] pauseOptions = {"Resume", "Quit to Title"};

    // Called (on the Swing thread) after the win/lose message has been shown
    private Runnable onReturnToTitle;

    public GamePanel() {
        this(new Color(255, 204, 0));
    }

    public GamePanel(Color chickenColor) {
        this.chickenColor = chickenColor;
        this.setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        this.setBackground(Color.BLACK);
        this.setFocusable(true);

        spawnX = (tileMap[0].length / 2) * TILE_SIZE;
        spawnY = (tileMap.length - 2) * TILE_SIZE;

        initGame();

        this.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (gameOver || hasWon) return;
                int code = e.getKeyCode();

                // Toggle pause with ESC or P
                if (code == KeyEvent.VK_ESCAPE || code == KeyEvent.VK_P) {
                    togglePause();
                    return;
                }
                // Handle pause menu navigation
                if (isPaused) {
                    if (code == KeyEvent.VK_W || code == KeyEvent.VK_UP) {
                        pauseMenuSelection = (pauseMenuSelection - 1 + pauseOptions.length) % pauseOptions.length;
                    } else if (code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN) {
                        pauseMenuSelection = (pauseMenuSelection + 1) % pauseOptions.length;
                    } else if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
                        if (pauseMenuSelection == 0) {
                            togglePause(); // Resume
                        } else if (pauseMenuSelection == 1) {
                            quitToTitle(); // Quit to Title
                        }
                    }
                    repaint();
                    return;
                }
                
                int dx;
                int dy;
                switch (code) {
                    case KeyEvent.VK_W:
                    case KeyEvent.VK_UP:
                        dx = 0;
                        dy = -1;
                        break;
                    case KeyEvent.VK_S:
                    case KeyEvent.VK_DOWN:
                        dx = 0;
                        dy = 1;
                        break;
                    case KeyEvent.VK_A:
                    case KeyEvent.VK_LEFT:
                        dx = -1;
                        dy = 0;
                        break;
                    case KeyEvent.VK_D:
                    case KeyEvent.VK_RIGHT:
                        dx = 1;
                        dy = 0;
                        break;
                    default:
                        return;
                }

                long now = System.currentTimeMillis();
                if (now - lastPlayerMoveTime < PLAYER_MOVE_DELAY_MILLIS) return;
                lastPlayerMoveTime = now;
                chicken.move(dx, dy, tileMap, TILE_SIZE);
            }
        });
    }

    private void togglePause() {
        if (!isPaused) {
            isPaused = true;
            pauseStartTime = System.currentTimeMillis();
            pauseMenuSelection = 0;
        } else {
            // Shift startTime forward by the duration spent paused so the timer freezes accurately
            long pausedDuration = System.currentTimeMillis() - pauseStartTime;
            startTime += pausedDuration;
            isPaused = false;
        }
        repaint();
    }
    
    private void quitToTitle() {
        gameThread = null;
        if (onReturnToTitle != null) {
            onReturnToTitle.run();
        }
    }

    public void setOnReturnToTitle(Runnable onReturnToTitle) {
        this.onReturnToTitle = onReturnToTitle;
    }

    private void initGame() {
        chicken = new Chicken(spawnX, spawnY, chickenColor);

        // Populate cars dynamically based on road rows (value 1)
        int roadIndex = 0;
        for (int row = 0; row < tileMap.length; row++) {
            if (tileMap[row][1] == 1) {
                int yPos = row * TILE_SIZE;
                int speed = (row % 2 == 0) ? 3 : -3;
                Color col = (row % 2 == 0) ? Color.BLUE : Color.RED;
                long spawnDelay = roadIndex * ROAD_SPAWN_STAGGER_MILLIS;
                cars.add(new Car(0, yPos, speed, SCREEN_WIDTH, col, spawnDelay));
                roadIndex++;
            }
        }

        // Find all water tile coordinates to spawn keys
        List<Point> waterPositions = new ArrayList<>();
        for (int row = 0; row < tileMap.length; row++) {
            for (int col = 0; col < tileMap[row].length; col++) {
                if (tileMap[row][col] == 2) {
                    waterPositions.add(new Point(col * TILE_SIZE, row * TILE_SIZE));
                }
            }
        }
        Collections.shuffle(waterPositions);

        // Spawn 6 keys
        for (int i = 0; i < Math.min(6, waterPositions.size()); i++) {
            Point p = waterPositions.get(i);
            keys.add(new CollectibleKey(p.x, p.y));
        }

        startTime = System.currentTimeMillis();
    }

    public void startGameThread() {
        gameThread = new Thread(this);
        gameThread.start();
    }

    public void enableHardMode() {
        startTime = System.currentTimeMillis();
        hardMode = true;
        timeLeft = getTimeLimitSeconds();
        for (Car car : cars) {
            car.setSpeedMagnitude(HARD_CAR_SPEED);
        }
        repaint();
    }

    private int getTimeLimitSeconds() {
        return hardMode ? HARD_TIME_LIMIT_SECONDS : NORMAL_TIME_LIMIT_SECONDS;
    }

    @Override
    public void run() {
        double drawInterval = 1000000000.0 / FPS;
        double delta = 0;
        long lastTime = System.nanoTime();

        while (gameThread != null) {
            long currentTime = System.nanoTime();
            delta += (currentTime - lastTime) / drawInterval;
            lastTime = currentTime;

            if (delta >= 1) {
                if (!gameOver && !hasWon) {
                    if (!isPaused) {
                    update();
                    }
                    update();
                } else if (System.currentTimeMillis() - endTime >= END_SCREEN_MILLIS) {
                    // Win/lose message has been shown long enough: stop the loop and reset
                    // by going back to the title (the next START GAME builds a fresh game)
                    gameThread = null;
                    SwingUtilities.invokeLater(() -> {
                        if (onReturnToTitle != null) onReturnToTitle.run();
                    });
                    return;
                }
                repaint();
                delta--;
            } else {
                try {
                    Thread.sleep(1); // don't spin the CPU at 100%
                } catch (InterruptedException ex) {
                    return;
                }
            }
        }
    }

    public void update() {
        // Time limit
        long secondsElapsed = (System.currentTimeMillis() - startTime) / 1000;
        timeLeft = Math.max(0, getTimeLimitSeconds() - secondsElapsed);
        
        if (timeLeft == 0 && !hasWon) {
            endTime = System.currentTimeMillis(); // set before the flag so run() sees a valid time
            gameOver = true;
            return;
        }

        // Update cars
        for (Car car : cars) {
            car.update();
            if (car.isSpawned() && chicken.getBounds().intersects(car.getBounds())) {
                // Hit car - reset chicken position
                chicken.x = spawnX + 5;
                chicken.y = spawnY + 5;
            }
        }

        // Check key collections
        for (CollectibleKey k : keys) {
            if (chicken.getBounds().intersects(k.getBounds())) {
                keys.remove(k);
                collectedKeys++;
                chicken.x = spawnX + 5;
                chicken.y = spawnY + 5;
                if (collectedKeys >= 6) {
                    endTime = System.currentTimeMillis(); // set before the flag
                    hasWon = true;
                }
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        // Draw Tile Map
        for (int row = 0; row < tileMap.length; row++) {
            for (int col = 0; col < tileMap[row].length; col++) {
                switch (tileMap[row][col]) {
                    case 0: g2.setColor(new Color(46, 139, 87)); break;   // Grass
                    case 1: g2.setColor(new Color(80, 80, 80)); break;    // Road
                    case 2: g2.setColor(new Color(30, 144, 255)); break;  // Water
                    default: g2.setColor(new Color(112, 128, 144)); break;// Wall
                }
                g2.fillRect(col * TILE_SIZE, row * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }

        for (CollectibleKey k : keys) {
            k.draw(g2);
        }
        for (Car car : cars) {
            if (car.isSpawned()) {
                car.draw(g2);
            }
        }
        chicken.draw(g2);

        // UI (Timer & Score)
        g2.setFont(new Font("Arial", Font.BOLD, 24));
        g2.setColor(Color.WHITE);
        g2.drawString("Keys: " + collectedKeys + "/6", 20, 35);
        g2.drawString("Time Left: " + timeLeft, SCREEN_WIDTH - 200, 35);

        // Pause Menu Overlay
        if (isPaused) {
            drawPauseMenu(g2);
        }

        // End Game Messages
        if (hasWon) {
            g2.setFont(new Font("Arial", Font.BOLD, 48));
            g2.setColor(Color.YELLOW);
            g2.drawString("YOU WIN!", SCREEN_WIDTH / 2 - 120, SCREEN_HEIGHT / 2);
        } else if (gameOver) {
            g2.setFont(new Font("Arial", Font.BOLD, 48));
            g2.setColor(Color.RED);
            g2.drawString("TIME'S UP!", SCREEN_WIDTH / 2 - 130, SCREEN_HEIGHT / 2);
        }
        // Note: no g2.dispose() here - Swing owns this Graphics object
    }
}
