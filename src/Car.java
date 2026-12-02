import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

public class Car {
    private int x, y;
    private final int width = 70;
    private final int height = 30;
    private final int speed;
    private final int screenWidth;
    private final Color color;

    public Car(int startX, int startY, int speed, int screenWidth, Color color) {
        this.x = (speed > 0) ? startX : screenWidth - width;
        this.y = startY + 5; // centre the car in the 40px tile
        this.speed = speed;
        this.screenWidth = screenWidth;
        this.color = color;
    }

    public void update() {
        x += speed;
        if (speed > 0 && x > screenWidth) {
            x = -width;
        } else if (speed < 0 && x + width < 0) {
            x = screenWidth;
        }
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, width, height);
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
