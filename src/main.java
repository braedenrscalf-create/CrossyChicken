import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Chicken Crossing");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);

            GamePanel panel = new GamePanel();
            panel.setLayout(null);
            JButton hardModeButton = new JButton("Enable Hard Mode");
            hardModeButton.setBounds(10, panel.getPreferredSize().height - 46, 170, 34);
            hardModeButton.setBackground(Color.RED);
            hardModeButton.setForeground(Color.WHITE);
            hardModeButton.setOpaque(true);
            hardModeButton.setContentAreaFilled(true);
            hardModeButton.setBorderPainted(false);
            hardModeButton.setFocusPainted(false);
            hardModeButton.addActionListener(e -> {
                panel.enableHardMode();
                hardModeButton.setText("Hard Mode Enabled");
                hardModeButton.setEnabled(false);
            });
            panel.add(hardModeButton);
            frame.add(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            panel.requestFocusInWindow();
            panel.startGameThread();
        });
    }
}