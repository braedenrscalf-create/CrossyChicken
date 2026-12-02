import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

public class CollectibleKey {
    private final int x, y;
    private final int size = 24;

    // x, y are the top-left corner of a 40px tile
    public CollectibleKey(int tileX, int tileY) {
        this.x = tileX + 8;
        this.y = tileY + 8;
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, size, size);
    }

    public void draw(Graphics2D g2) {
        g2.setColor(Color.YELLOW);
        g2.fillOval(x, y, 14, 14);          // key head
        g2.fillRect(x + 12, y + 5, 12, 4);  // shaft
        g2.fillRect(x + 18, y + 9, 3, 5);   // teeth
        g2.setColor(new Color(30, 144, 255));
        g2.fillOval(x + 4, y + 4, 6, 6);    // hole
    }
}