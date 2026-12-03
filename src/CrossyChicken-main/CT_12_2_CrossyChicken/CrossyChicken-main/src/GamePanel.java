import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 
    // ---- Two-player support ----------------------------------------------
    /** One player: their chicken, spawn point, controls, and personal state. */
    private static class Player {
        final String label;
        final Color labelColor;
        final int spawnX, spawnY;
        final Map<Integer, int[]> controls; // key code -> {dx, dy}
        Chicken chicken;
        int keysCollected = 0;
        long lastMoveTime = 0; // per-player so one player's hop never blocks the other's
 
        Player(String label, Color labelColor, int spawnX, int spawnY, Map<Integer, int[]> controls) {
            this.label = label;
            this.labelColor = labelColor;
            this.spawnX = spawnX;
            this.spawnY = spawnY;
            this.controls = controls;
            this.chicken = new Chicken(spawnX, spawnY);
        }
 
        void respawn() {
            chicken.x = spawnX + 5;
            chicken.y = spawnY + 5;
        }
    }
 
    private static Map<Integer, int[]> controls(int up, int down, int left, int right) {
        Map<Integer, int[]> m = new HashMap<>();
        m.put(up, new int[]{0, -1});
        m.put(down, new int[]{0, 1});
        m.put(left, new int[]{-1, 0});
        m.put(right, new int[]{1, 0});
        return m;
    }
 
    private final List<Player> players = new ArrayList<>();
    // -----------------------------------------------------------------------
 
    private int spawnX, spawnY;
    private final List<Car> cars = new ArrayList<>();
    // CopyOnWriteArrayList: the game thread removes keys while the Swing thread paints them
    private final List<CollectibleKey> keys = new CopyOnWriteArrayList<>();
    private int collectedKeys = 0; // team total across both players
    private static final int KEYS_TO_WIN = 6;
 
    private volatile long startTime;
    private volatile boolean hardMode = false;
    private static final int NORMAL_TIME_LIMIT_SECONDS = 60;
    private static final int HARD_TIME_LIMIT_SECONDS = 30;
    private static final int HARD_CAR_SPEED = 5;
    private static final long ROAD_SPAWN_STAGGER_MILLIS = 1000;
    private static final long PLAYER_MOVE_DELAY_MILLIS = 150;
    private volatile boolean gameOver = false;
    private volatile boolean hasWon = false;
 
    public GamePanel() {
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
                long now = System.currentTimeMillis();
 
                // Check every player so both can hop at the same time
                for (Player p : players) {
                    int[] dir = p.controls.get(code);
                    if (dir == null) continue;
                    if (now - p.lastMoveTime < PLAYER_MOVE_DELAY_MILLIS) continue;
                    p.lastMoveTime = now;
                    p.chicken.move(dir[0], dir[1], tileMap, TILE_SIZE);
                }
            }
        });
    }
 
    private void initGame() {
        // Player 1 (WASD) spawns one tile left of center, Player 2 (arrows) one tile right
        players.add(new Player("P1", Color.YELLOW, spawnX - TILE_SIZE, spawnY,
                controls(KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_A, KeyEvent.VK_D)));
        players.add(new Player("P2", Color.WHITE, spawnX + TILE_SIZE, spawnY,
                controls(KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT)));
 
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
        for (int i = 0; i < Math.min(KEYS_TO_WIN, waterPositions.size()); i++) {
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
                    update();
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
        if (secondsElapsed >= getTimeLimitSeconds() && !hasWon) {
            gameOver = true;
            return;
        }
 
        // Update cars; a hit only resets the player who was hit
        for (Car car : cars) {
            car.update();
            if (!car.isSpawned()) continue;
            for (Player p : players) {
                if (p.chicken.getBounds().intersects(car.getBounds())) {
                    p.respawn();
                }
            }
        }
 
        // Key collection: the first player to touch a key gets it.
        // The break stops both players from claiming the same key in one frame.
        for (CollectibleKey k : keys) {
            for (Player p : players) {
                if (p.chicken.getBounds().intersects(k.getBounds())) {
                    keys.remove(k);
                    p.keysCollected++;
                    collectedKeys++;
                    p.respawn();
                    if (collectedKeys >= KEYS_TO_WIN) {
                        hasWon = true;
                    }
                    break;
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
 
        // Draw both chickens, each with a small P1/P2 tag above it
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        for (Player p : players) {
            p.chicken.draw(g2);
            g2.setColor(Color.BLACK);
            g2.drawString(p.label, (int) p.chicken.x + 11, (int) p.chicken.y - 3);
            g2.setColor(p.labelColor);
            g2.drawString(p.label, (int) p.chicken.x + 10, (int) p.chicken.y - 4);
        }
 
        // UI (Timer & Score)
        long secondsElapsed = (System.currentTimeMillis() - startTime) / 1000;
        long timeLeft = Math.max(0, getTimeLimitSeconds() - secondsElapsed);
 
        g2.setFont(new Font("Arial", Font.BOLD, 20));
        g2.setColor(Color.WHITE);
        g2.drawString("P1: " + players.get(0).keysCollected
                + "   P2: " + players.get(1).keysCollected
                + "   Total: " + collectedKeys + "/" + KEYS_TO_WIN, 20, 35);
        g2.drawString("Time Left: " + timeLeft, SCREEN_WIDTH - 200, 35);
 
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
 
