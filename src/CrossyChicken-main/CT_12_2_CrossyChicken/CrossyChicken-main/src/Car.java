import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

public class Car {
    private int x, y;
    private final int width = 70;
    private final int height = 30;
    private volatile int speed;
    private final int screenWidth;
    private final Color color;
    private final long spawnTimeMillis;
    private volatile boolean spawned;

    public Car(int startX, int startY, int speed, int screenWidth, Color color) {
        this(startX, startY, speed, screenWidth, color, 0);
    }

    public Car(int startX, int startY, int speed, int screenWidth, Color color, long spawnDelayMillis) {
        this.spawned = spawnDelayMillis <= 0;
        this.x = spawned
                ? (speed > 0 ? startX : screenWidth - width)
                : (speed > 0 ? -width : screenWidth);
        this.y = startY + 5; // centre the car in the 40px tile
        this.speed = speed;
        this.screenWidth = screenWidth;
        this.color = color;
        this.spawnTimeMillis = System.currentTimeMillis() + Math.max(0, spawnDelayMillis);
    }

    public void update() {
        if (!spawned) {
            if (System.currentTimeMillis() < spawnTimeMillis) {
                return;
            }
            spawned = true;
        }

        x += speed;
        if (speed > 0 && x > screenWidth) {
            x = -width;
        } else if (speed < 0 && x + width < 0) {
            x = screenWidth;
        }
    }

    public void setSpeedMagnitude(int magnitude) {
        speed = speed > 0 ? magnitude : -magnitude;
    }

    public Rectangle getBounds() {
        if (!spawned) {
            return new Rectangle();
        }
        return new Rectangle(x, y, width, height);
    }

    public boolean isSpawned() {
        return spawned;
    }

    public void draw(Graphics2D g2) {
        g2.setColor(color);
        g2.fillRect(x, y, width, height);
        g2.setColor(Color.WHITE);
        // windshield on the front of the car
        int wx = (speed > 0) ? x + width - 20 : x + 8;
        g2.fillRect(wx, y + 5, 12, height - 10);
    }
}
