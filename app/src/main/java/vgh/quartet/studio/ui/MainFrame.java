package vgh.quartet.studio.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import vgh.quartet.studio.ui.teacher.TestingPanel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static vgh.quartet.studio.ui.Theme.*;

/**
 * The main container for Quartet Studio.
 * Features a vertical sidebar navigation and a card-layout main content area.
 */
public class MainFrame extends JFrame {

    private final JPanel sidebar;
    private final JPanel contentArea;
    private final CardLayout cardLayout;
    private final List<NavButton> navButtons = new ArrayList<>();

    public MainFrame() {
        setTitle("Quartet Studio");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);

        // Sidebar setup
        sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(BG_SURFACE);
        sidebar.setPreferredSize(new Dimension(70, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_CLR));

        // Content area setup
        cardLayout = new CardLayout();
        contentArea = new JPanel(cardLayout);
        contentArea.setBackground(BG);

        StudioContext context = new StudioContext();
        CompilerManagerPanel compilerManager = new CompilerManagerPanel(context);
        CodeEditorPanel editor = new CodeEditorPanel(context);
        InterpreterVisualizer interpreter = new InterpreterVisualizer(new ArrayList<>());

        HistoryPanel history = new HistoryPanel(context);

        addNavButton("🏠", "DASHBOARD", createDummyPanel("Welcome to Quartet Studio Dashboard"));
        addNavButton("🔧", "COMPILER", compilerManager);
        addNavButton("</>", "EDITOR", editor);
        addNavButton("▶", "INTERPRETER", interpreter);
        addNavButton("🕐", "HISTORY", history);

        // Bottom space in sidebar
        sidebar.add(Box.createVerticalGlue());
        
        // Teacher button
        if (Boolean.getBoolean("quartet.teacher")) {
            addNavButton("🧪", "TESTING", new TestingPanel());
        }

        setLayout(new BorderLayout());
        add(sidebar, BorderLayout.WEST);
        add(contentArea, BorderLayout.CENTER);

        // Select first tab by default
        if (!navButtons.isEmpty()) {
            navButtons.get(0).doClick();
        }
    }

    private void addNavButton(String icon, String name, JPanel panel) {
        contentArea.add(panel, name);
        NavButton btn = new NavButton(icon, name);
        btn.addActionListener(e -> {
            cardLayout.show(contentArea, name);
            updateSelection(btn);
        });
        sidebar.add(btn);
        navButtons.add(btn);
    }

    private void updateSelection(NavButton selected) {
        for (NavButton btn : navButtons) {
            btn.setSelected(btn == selected);
        }
    }

    private JPanel createDummyPanel(String text) {
        JPanel p = Widgets.darkPanel(new BorderLayout());
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(MONO_LG);
        l.setForeground(SUBTEXT);
        p.add(l, BorderLayout.CENTER);
        return p;
    }

    /** Custom sidebar button with a vertical pill-style indicator. */
    private static class NavButton extends JButton {
        private boolean selected = false;
        private final String icon;

        public NavButton(String icon, String tooltip) {
            this.icon = icon;
            setToolTipText(tooltip);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setPreferredSize(new Dimension(70, 70));
            setMaximumSize(new Dimension(70, 70));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        public void setSelected(boolean s) {
            this.selected = s;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

            if (selected) {
                // Active highlight
                g2.setColor(HL_ACTIVE_BG);
                g2.fillRoundRect(8, 8, getWidth() - 16, getHeight() - 16, 12, 12);
                
                // Left indicator bar
                g2.setColor(HL_ACTIVE_BAR);
                g2.fillRoundRect(2, 20, 4, getHeight() - 40, 2, 2);
            } else if (getModel().isRollover()) {
                g2.setColor(BTN_HOVER);
                g2.fillRoundRect(12, 12, getWidth() - 24, getHeight() - 24, 12, 12);
            }

            g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24)); // Fallback icon font
            g2.setColor(selected ? TEXT : OVERLAY);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (getWidth() - fm.stringWidth(icon)) / 2;
            int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(icon, tx, ty);

            g2.dispose();
        }
    }
}
