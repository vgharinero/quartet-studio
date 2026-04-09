package vgh.quartet.studio.ui;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static vgh.quartet.studio.ui.Theme.*;

/** Reusable dark-themed error dialog — fully themed, no system title bar. */
public final class ErrorDialog {

    private ErrorDialog() {}

    public static void show(Component parent, String title, String message) {
        JDialog dialog = new JDialog((Frame) null, title, true);
        dialog.setUndecorated(true); // remove OS title bar entirely
        dialog.setSize(560, 340);
        dialog.setLocationRelativeTo(parent);
        dialog.setResizable(false);
        dialog.getRootPane().setBorder(BorderFactory.createLineBorder(ACCENT_RED.darker(), 1));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        dialog.setContentPane(root);

        // ── Custom title bar (drag-to-move) ───────────────────────────────────
        JPanel titleBar = new JPanel(new BorderLayout());
        titleBar.setBackground(ACCENT_RED_BG);
        titleBar.setBorder(new EmptyBorder(10, 16, 10, 16));

        // Left: icon + title text
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(MONO_BOLD);
        titleLbl.setForeground(ACCENT_RED);

        // Right: close [X] button
        JLabel closeX = new JLabel("  ×  ");
        closeX.setFont(new Font("Consolas", Font.BOLD, 16));
        closeX.setForeground(OVERLAY);
        closeX.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeX.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { dialog.dispose(); }
            @Override public void mouseEntered(MouseEvent e) { closeX.setForeground(ACCENT_RED); }
            @Override public void mouseExited(MouseEvent e)  { closeX.setForeground(OVERLAY); }
        });

        titleBar.add(titleLbl, BorderLayout.CENTER);
        titleBar.add(closeX,   BorderLayout.EAST);

        // Drag-to-move support
        Point[] dragOrigin = {null};
        titleBar.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { dragOrigin[0] = e.getPoint(); }
        });
        titleBar.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (dragOrigin[0] == null) return;
                Point loc = dialog.getLocation();
                dialog.setLocation(
                        loc.x + e.getX() - dragOrigin[0].x,
                        loc.y + e.getY() - dragOrigin[0].y);
            }
        });

        // Bottom border under title bar
        titleBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ACCENT_RED.darker()),
                new EmptyBorder(10, 16, 10, 16)));

        // ── Body: scrollable message ──────────────────────────────────────────
        String safeMessage = (message == null || message.isBlank())
                ? "No additional details available."
                : message;

        JTextArea area = new JTextArea(safeMessage);
        area.setFont(MONO_SM);
        area.setEditable(false);
        area.setBackground(BG);
        area.setForeground(SUBTEXT);
        area.setCaretColor(BG); // hide caret
        area.setBorder(new EmptyBorder(14, 18, 14, 18));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(null);
        scroll.setBackground(BG);
        scroll.getViewport().setBackground(BG);
        Widgets.styleScrollBar(scroll);

        // ── Footer ────────────────────────────────────────────────────────────
        JButton closeBtn = Widgets.makeButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        footer.setBackground(BG_SURFACE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_CLR));
        footer.add(closeBtn);

        root.add(titleBar, BorderLayout.NORTH);
        root.add(scroll,   BorderLayout.CENTER);
        root.add(footer,   BorderLayout.SOUTH);

        dialog.setVisible(true);
    }
}
