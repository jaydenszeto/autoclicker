package autoclicker;

import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

public class AutoClicker {

    // -- Color palette --
    private static final Color BG_GLASS = new Color(20, 20, 30, 200);
    private static final Color BORDER_COLOR = new Color(255, 255, 255, 40);
    private static final Color TEXT_PRIMARY = new Color(230, 230, 240);
    private static final Color TEXT_SECONDARY = new Color(140, 140, 160);
    private static final Color ACCENT_ARMED = new Color(0, 230, 180);
    private static final Color ACCENT_OFF = new Color(200, 60, 80);
    private static final Color ACCENT_ACTIVE = new Color(0, 200, 255);
    private static final Color KEY_BG = new Color(255, 255, 255, 20);
    private static final Color KEY_BORDER = new Color(255, 255, 255, 60);
    private static final Color CLOSE_HOVER = new Color(200, 60, 80);
    private static final int CORNER_RADIUS = 18;

    private ClickEngine engine;
    private JLabel armedLabel;
    private JLabel leftStatusLabel;
    private JLabel rightStatusLabel;
    private JLabel leftCpsInfoLabel;
    private JLabel rightCpsInfoLabel;

    public static void main(String[] args) {
        System.out.println("=== AutoClicker ===");
        System.out.println(getPermissionInstructions());
        System.out.println();

        SwingUtilities.invokeLater(() -> new AutoClicker().createGUI());
    }

    private void createGUI() {
        FlatDarkLaf.setup();

        // FlatLaf overrides for glass context
        UIManager.put("Spinner.background", new Color(30, 30, 45));
        UIManager.put("Spinner.foreground", TEXT_PRIMARY);
        UIManager.put("Spinner.buttonBackground", new Color(40, 40, 55));
        UIManager.put("Spinner.buttonArrowColor", TEXT_SECONDARY);
        UIManager.put("Component.arc", 8);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", new Color(0, 200, 255, 80));

        try {
            engine = new ClickEngine();
            engine.start();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Failed to initialize: " + e.getMessage() + "\n\n" +
                            getPermissionInstructions(),
                    "AutoClicker", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }

        JFrame frame = new JFrame("AutoClicker");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setUndecorated(true);
        frame.setBackground(new Color(0, 0, 0, 0));
        frame.setAlwaysOnTop(true);

        GlassPanel panel = new GlassPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));

        // -- Drag handling --
        Point[] dragOffset = { null };
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragOffset[0] = e.getPoint();
            }
        });
        panel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragOffset[0] != null) {
                    Point loc = frame.getLocation();
                    frame.setLocation(
                            loc.x + e.getX() - dragOffset[0].x,
                            loc.y + e.getY() - dragOffset[0].y);
                }
            }
        });

        // -- Title bar row with close button --
        JPanel titleBar = new JPanel(new BorderLayout());
        titleBar.setOpaque(false);

        JLabel titleLabel = new JLabel("AutoClicker");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 15f));
        titleLabel.setForeground(TEXT_PRIMARY);

        // Hide button
        JLabel hideBtn = new JLabel("\u2014");
        hideBtn.setFont(hideBtn.getFont().deriveFont(Font.PLAIN, 14f));
        hideBtn.setForeground(TEXT_SECONDARY);
        hideBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        hideBtn.setToolTipText("Hide (F7 to show)");
        hideBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hideBtn.setForeground(TEXT_PRIMARY);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hideBtn.setForeground(TEXT_SECONDARY);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                frame.setVisible(false);
            }
        });

        // Close button
        JLabel closeBtn = new JLabel("\u00D7");
        closeBtn.setFont(closeBtn.getFont().deriveFont(Font.PLAIN, 18f));
        closeBtn.setForeground(TEXT_SECONDARY);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                closeBtn.setForeground(CLOSE_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                closeBtn.setForeground(TEXT_SECONDARY);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                engine.stop();
                frame.dispose();
                System.exit(0);
            }
        });

        JPanel titleBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        titleBtns.setOpaque(false);
        titleBtns.add(hideBtn);
        titleBtns.add(closeBtn);

        titleBar.add(titleLabel, BorderLayout.WEST);
        titleBar.add(titleBtns, BorderLayout.EAST);
        titleBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        // -- Armed status row --
        JPanel armedRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        armedRow.setOpaque(false);
        JLabel f6Key = createKeyLabel("F6");
        JLabel toArmLabel = new JLabel("to arm");
        toArmLabel.setForeground(TEXT_SECONDARY);
        armedLabel = new JLabel("OFF");
        armedLabel.setFont(armedLabel.getFont().deriveFont(Font.BOLD, 13f));
        armedLabel.setForeground(ACCENT_OFF);
        armedRow.add(f6Key);
        armedRow.add(toArmLabel);
        armedRow.add(Box.createHorizontalStrut(12));
        armedRow.add(armedLabel);

        // -- Separator --
        JSeparator sep = new JSeparator() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(BORDER_COLOR);
                g2.fillRect(0, 0, getWidth(), 1);
                g2.dispose();
            }
        };
        sep.setOpaque(false);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setPreferredSize(new Dimension(0, 1));

        // -- Left click row --
        leftStatusLabel = new JLabel("");
        leftStatusLabel.setFont(leftStatusLabel.getFont().deriveFont(Font.BOLD, 12f));
        leftCpsInfoLabel = new JLabel();
        JPanel leftRow = createClickRow("Q", "Left Click", leftCpsInfoLabel, leftStatusLabel);

        JPanel leftCpsPanel = createCpsControls(
                engine.getLeftMinCPS(), engine.getLeftMaxCPS(),
                (min, max) -> {
                    engine.setLeftCPS(min, max);
                    updateCpsLabels();
                });

        // -- Right click row --
        rightStatusLabel = new JLabel("");
        rightStatusLabel.setFont(rightStatusLabel.getFont().deriveFont(Font.BOLD, 12f));
        rightCpsInfoLabel = new JLabel();
        JPanel rightRow = createClickRow("E", "Right Click", rightCpsInfoLabel, rightStatusLabel);

        JPanel rightCpsPanel = createCpsControls(
                engine.getRightMinCPS(), engine.getRightMaxCPS(),
                (min, max) -> {
                    engine.setRightCPS(min, max);
                    updateCpsLabels();
                });

        engine.setStatusCallback(() -> SwingUtilities.invokeLater(this::updateStatus));
        engine.setToggleVisibilityCallback(() -> SwingUtilities.invokeLater(() ->
                frame.setVisible(!frame.isVisible())));
        updateCpsLabels();

        panel.add(titleBar);
        panel.add(Box.createVerticalStrut(10));
        panel.add(armedRow);
        panel.add(Box.createVerticalStrut(8));
        panel.add(sep);
        panel.add(Box.createVerticalStrut(8));
        panel.add(leftRow);
        panel.add(leftCpsPanel);
        panel.add(Box.createVerticalStrut(6));
        panel.add(rightRow);
        panel.add(rightCpsPanel);

        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                engine.stop();
            }
        });
    }

    private JLabel createKeyLabel(String key) {
        JLabel label = new JLabel(key) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(KEY_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(KEY_BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        label.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        label.setBorder(BorderFactory.createEmptyBorder(3, 7, 3, 7));
        label.setForeground(TEXT_PRIMARY);
        label.setOpaque(false);
        return label;
    }

    private JPanel createClickRow(String key, String label, JLabel cpsInfoLabel, JLabel statusLabel) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));

        JPanel mainLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        mainLine.setOpaque(false);
        JLabel holdLabel = new JLabel("Hold");
        holdLabel.setForeground(TEXT_SECONDARY);
        mainLine.add(holdLabel);
        mainLine.add(createKeyLabel(key));
        JLabel nameLabel = new JLabel(label);
        nameLabel.setForeground(TEXT_PRIMARY);
        mainLine.add(nameLabel);
        mainLine.add(Box.createHorizontalStrut(4));
        mainLine.add(statusLabel);

        cpsInfoLabel.setFont(cpsInfoLabel.getFont().deriveFont(10f));
        cpsInfoLabel.setForeground(TEXT_SECONDARY);

        row.add(mainLine);
        row.add(cpsInfoLabel);

        return row;
    }

    private JPanel createCpsControls(int initialMin, int initialMax, CpsChangeListener listener) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        row.setOpaque(false);

        row.add(Box.createHorizontalStrut(20));
        JLabel minLabel = new JLabel("Min:");
        minLabel.setForeground(TEXT_SECONDARY);
        row.add(minLabel);
        JSpinner minSpinner = new JSpinner(new SpinnerNumberModel(initialMin, 1, 100, 1));
        minSpinner.setPreferredSize(new Dimension(55, 24));
        row.add(minSpinner);

        row.add(Box.createHorizontalStrut(8));
        JLabel maxLabel = new JLabel("Max:");
        maxLabel.setForeground(TEXT_SECONDARY);
        row.add(maxLabel);
        JSpinner maxSpinner = new JSpinner(new SpinnerNumberModel(initialMax, 1, 100, 1));
        maxSpinner.setPreferredSize(new Dimension(55, 24));
        row.add(maxSpinner);

        JLabel cpsLabel = new JLabel("CPS");
        cpsLabel.setForeground(TEXT_SECONDARY);
        row.add(cpsLabel);

        minSpinner.addChangeListener(e -> {
            int minVal = (int) minSpinner.getValue();
            int maxVal = (int) maxSpinner.getValue();
            if (minVal > maxVal) {
                maxSpinner.setValue(minVal);
                maxVal = minVal;
            }
            listener.onCpsChanged(minVal, maxVal);
        });

        maxSpinner.addChangeListener(e -> {
            int minVal = (int) minSpinner.getValue();
            int maxVal = (int) maxSpinner.getValue();
            if (maxVal < minVal) {
                minSpinner.setValue(maxVal);
                minVal = maxVal;
            }
            listener.onCpsChanged(minVal, maxVal);
        });

        return row;
    }

    private void updateCpsLabels() {
        leftCpsInfoLabel.setText("       " + engine.getLeftMinCPS() + "-" + engine.getLeftMaxCPS() + " CPS");
        rightCpsInfoLabel.setText("       " + engine.getRightMinCPS() + "-" + engine.getRightMaxCPS() + " CPS");
    }

    private void updateStatus() {
        if (engine.isArmed()) {
            armedLabel.setText("ARMED");
            armedLabel.setForeground(ACCENT_ARMED);
        } else {
            armedLabel.setText("OFF");
            armedLabel.setForeground(ACCENT_OFF);
        }

        leftStatusLabel.setText(engine.isLeftAutoClicking() ? "clicking" : "");
        leftStatusLabel.setForeground(ACCENT_ACTIVE);
        rightStatusLabel.setText(engine.isRightAutoClicking() ? "clicking" : "");
        rightStatusLabel.setForeground(ACCENT_ACTIVE);
    }

    private static String getPermissionInstructions() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("mac")) {
            return "Grant Accessibility permissions in\n" +
                    "System Settings > Privacy & Security > Accessibility";
        } else if (os.contains("linux")) {
            return "You may need to run as root or add your user to the 'input' group\n" +
                    "for global hotkeys to work.";
        } else {
            return "If hotkeys don't work, try running as Administrator.";
        }
    }

    @FunctionalInterface
    private interface CpsChangeListener {
        void onCpsChanged(int minCPS, int maxCPS);
    }

    /**
     * Custom panel with glassmorphic background.
     */
    private static class GlassPanel extends JPanel {
        GlassPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D roundRect = new RoundRectangle2D.Double(
                    0, 0, w, h, CORNER_RADIUS, CORNER_RADIUS);

            // Glass background
            g2.setClip(roundRect);
            g2.setColor(BG_GLASS);
            g2.fill(roundRect);

            // Top gradient highlight (glass reflection)
            GradientPaint highlight = new GradientPaint(
                    0, 0, new Color(255, 255, 255, 25),
                    0, 40, new Color(255, 255, 255, 0));
            g2.setPaint(highlight);
            g2.fillRect(0, 0, w, 40);

            // Border
            g2.setClip(null);
            g2.setColor(BORDER_COLOR);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Double(
                    0.75, 0.75, w - 1.5, h - 1.5, CORNER_RADIUS, CORNER_RADIUS));

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
