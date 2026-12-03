import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.ThreadLocalRandom;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Chicken Crossing");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            Color[] selectedSkinColor = {new Color(255, 204, 0)};
            String[] selectedSkinName = {"Yellow"};

            JPanel menu = new JPanel(new GridBagLayout());
            menu.setPreferredSize(new java.awt.Dimension(920, 680));
            menu.setBackground(new Color(36, 102, 67));

            GridBagConstraints layout = new GridBagConstraints();
            layout.gridx = 0;
            layout.insets = new Insets(12, 24, 12, 24);

            JLabel title = new JLabel("CROSSY CHICKEN");
            title.setFont(new Font("Arial", Font.BOLD, 52));
            title.setForeground(Color.WHITE);
            layout.gridy = 0;
            menu.add(title, layout);

            JLabel instructions = new JLabel(
                    "<html><div style='text-align: center;'>Collect all 6 keys and dodge the traffic.<br>"
                            + "Use WASD or the arrow keys to move.</div></html>");
            instructions.setFont(new Font("Arial", Font.PLAIN, 20));
            instructions.setForeground(new Color(225, 242, 226));
            layout.gridy = 1;
            menu.add(instructions, layout);

            JButton startButton = new JButton("START GAME");
            startButton.setFont(new Font("Arial", Font.BOLD, 22));
            startButton.setForeground(Color.WHITE);
            startButton.setBackground(new Color(238, 139, 43));
            startButton.setOpaque(true);
            startButton.setContentAreaFilled(true);
            startButton.setBorderPainted(false);
            startButton.setFocusPainted(false);
            startButton.setPreferredSize(new java.awt.Dimension(220, 58));
            startButton.addActionListener(e -> {
                GamePanel panel = new GamePanel(selectedSkinColor[0]);
                panel.setLayout(null);

                // After winning, go back to the title screen
                panel.setOnReturnToTitle(() -> {
                    frame.setContentPane(menu);
                    frame.pack();
                    frame.setLocationRelativeTo(null);
                    frame.revalidate();
                    frame.repaint();
                });

                JButton hardModeButton = new JButton("Enable Hard Mode");
                hardModeButton.setBounds(10, panel.getPreferredSize().height - 46, 170, 34);
                hardModeButton.setBackground(Color.RED);
                hardModeButton.setForeground(Color.WHITE);
                hardModeButton.setOpaque(true);
                hardModeButton.setContentAreaFilled(true);
                hardModeButton.setBorderPainted(false);
                hardModeButton.setFocusPainted(false);
                hardModeButton.addActionListener(event -> {
                    panel.enableHardMode();
                    hardModeButton.setText("Hard Mode Enabled");
                    hardModeButton.setEnabled(false);
                });
                panel.add(hardModeButton);

                frame.setContentPane(panel);
                frame.pack();
                panel.startGameThread();
                SwingUtilities.invokeLater(panel::requestFocusInWindow);
            });
            layout.gridy = 2;
            layout.insets = new Insets(12, 24, 12, 24);
            JButton changeSkinButton = new JButton("Change Skin");
            changeSkinButton.setFont(new Font("Arial", Font.BOLD, 18));
            changeSkinButton.setForeground(Color.WHITE);
            changeSkinButton.setBackground(new Color(48, 132, 83));
            changeSkinButton.setOpaque(true);
            changeSkinButton.setContentAreaFilled(true);
            changeSkinButton.setBorderPainted(false);
            changeSkinButton.setFocusPainted(false);
            changeSkinButton.setPreferredSize(new java.awt.Dimension(220, 52));
            changeSkinButton.addActionListener(e -> {
                frame.setContentPane(createSkinMenu(
                        frame, menu, selectedSkinColor, selectedSkinName));
                frame.pack();
                frame.setLocationRelativeTo(null);
            });
            menu.add(changeSkinButton, layout);

            layout.gridy = 3;
            layout.insets = new Insets(32, 24, 12, 24);
            menu.add(startButton, layout);

            frame.setContentPane(menu);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private static JPanel createSkinMenu(
            JFrame frame, JPanel mainMenu, Color[] selectedSkinColor, String[] selectedSkinName) {
        JPanel skinMenu = new JPanel(new GridBagLayout());
        skinMenu.setPreferredSize(new java.awt.Dimension(920, 680));
        skinMenu.setBackground(new Color(36, 102, 67));

        GridBagConstraints layout = new GridBagConstraints();
        layout.gridx = 0;
        layout.insets = new Insets(10, 24, 10, 24);

        JLabel title = new JLabel("CHOOSE YOUR CHICKEN");
        title.setFont(new Font("Arial", Font.BOLD, 38));
        title.setForeground(Color.WHITE);
        layout.gridy = 0;
        skinMenu.add(title, layout);

        JLabel currentSkin = new JLabel("Current skin: " + selectedSkinName[0]);
        currentSkin.setFont(new Font("Arial", Font.PLAIN, 20));
        currentSkin.setForeground(new Color(225, 242, 226));
        layout.gridy = 1;
        skinMenu.add(currentSkin, layout);

        String[] skinNames = {"Yellow", "Red", "Green", "Blue", "Pink"};
        Color[] skinColors = {
            new Color(255, 204, 0),
            Color.RED,
            new Color(144, 238, 144),
            Color.BLUE,
            new Color(255, 105, 180)
        };
        for (int i = 0; i < skinNames.length; i++) {
            final int skinIndex = i;
            JButton skinButton = new JButton(skinNames[i]);
            skinButton.setFont(new Font("Arial", Font.BOLD, 18));
            skinButton.setForeground(Color.WHITE);
            skinButton.setBackground(skinColors[i]);
            skinButton.setOpaque(true);
            skinButton.setContentAreaFilled(true);
            skinButton.setBorderPainted(false);
            skinButton.setFocusPainted(false);
            skinButton.setPreferredSize(new java.awt.Dimension(220, 48));
            skinButton.addActionListener(e -> {
                selectedSkinColor[0] = skinColors[skinIndex];
                selectedSkinName[0] = skinNames[skinIndex];
                currentSkin.setText("Current skin: " + selectedSkinName[0]);
            });
            layout.gridy = i + 2;
            skinMenu.add(skinButton, layout);
        }

        // Random skin button: picks a different skin than the current one
        JButton randomButton = new JButton("Random Skin");
        randomButton.setFont(new Font("Arial", Font.BOLD, 18));
        randomButton.setForeground(Color.WHITE);
        randomButton.setBackground(new Color(238, 139, 43));
        randomButton.setOpaque(true);
        randomButton.setContentAreaFilled(true);
        randomButton.setBorderPainted(false);
        randomButton.setFocusPainted(false);
        randomButton.setPreferredSize(new java.awt.Dimension(220, 48));
        randomButton.addActionListener(e -> {
            int current = -1;
            for (int i = 0; i < skinNames.length; i++) {
                if (skinNames[i].equals(selectedSkinName[0])) {
                    current = i;
                    break;
                }
            }

            int pick;
            do {
                pick = ThreadLocalRandom.current().nextInt(skinNames.length);
            } while (pick == current && skinNames.length > 1);

            selectedSkinColor[0] = skinColors[pick];
            selectedSkinName[0] = skinNames[pick];
            currentSkin.setText("Current skin: " + selectedSkinName[0]);
        });
        layout.gridy = skinNames.length + 2;
        layout.insets = new Insets(10, 24, 10, 24);
        skinMenu.add(randomButton, layout);

        JButton returnButton = new JButton("RETURN");
        returnButton.setFont(new Font("Arial", Font.BOLD, 16));
        returnButton.setForeground(Color.WHITE);
        returnButton.setBackground(new Color(48, 132, 83));
        returnButton.setOpaque(true);
        returnButton.setContentAreaFilled(true);
        returnButton.setBorderPainted(false);
        returnButton.setFocusPainted(false);
        returnButton.setPreferredSize(new java.awt.Dimension(220, 48));
        returnButton.addActionListener(e -> {
            frame.setContentPane(mainMenu);
            frame.pack();
            frame.setLocationRelativeTo(null);
        });
        layout.gridy = skinNames.length + 3;
        layout.insets = new Insets(24, 24, 10, 24);
        skinMenu.add(returnButton, layout);

        return skinMenu;
    }

}