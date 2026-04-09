package vgh.quartet.studio.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

import static vgh.quartet.studio.ui.Theme.*;

/** Factory helpers shared by all UI classes. */
public final class Widgets {

    private Widgets() {}

    // ── Button ────────────────────────────────────────────────────────────────

    public static JButton makeButton(String text) {
        return makeButton(text, BORDER_CLR, BTN_FG);
    }

    public static JButton makeButton(String text, Color borderColor, Color textColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

                // Background — clip to rounded shape so corners are never square
                Color bg = !isEnabled()              ? BG
                         : getModel().isPressed()    ? BTN_PRESSED
                         : getModel().isRollover()   ? BTN_HOVER
                         :                            BTN_BG;
                // Use 1px inset so anti-aliased corners don't touch the clip boundary
                Shape shape = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 7, 7);
                g2.setColor(bg);
                g2.fill(shape);

                // Text — manual draw, NO super call, so no LAF shadow or color override
                g2.setFont(getFont());
                g2.setColor(isEnabled() ? textColor : BTN_FG_DIS);
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth()  - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), tx, ty);

                g2.dispose();
            }

            @Override
            protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Same 1px inset as the fill — border aligns exactly with background edge
                g2.setColor(isEnabled() ? borderColor : BG_SURFACE);
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 7, 7));
                g2.dispose();
            }
        };
        btn.setUI(new BasicButtonUI());
        btn.setFont(MONO);
        btn.setForeground(textColor);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setBorder(new EmptyBorder(6, 16, 6, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ── Panels ────────────────────────────────────────────────────────────────
    public static JPanel darkPanel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(BG);
        return p;
    }

    // ── Custom menu system ────────────────────────────────────────────────────
    // Full custom painting — Metal LAF is intentionally bypassed for every element.

    /** Creates a themed JMenuBar (custom-painted dark strip). */
    public static JMenuBar makeMenuBar() {
        JMenuBar bar = new JMenuBar() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(BG_SURFACE);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            @Override protected void paintBorder(Graphics g) {
                g.setColor(BORDER_CLR);
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        bar.setBorder(new EmptyBorder(0, 4, 0, 4));
        bar.setOpaque(false);
        return bar;
    }

    /**
     * Creates a themed JMenu (header visible in the bar).
     * Attach items via {@link #addMenuItem} or {@link #addMenuSeparator}.
     */
    public static JMenu makeMenu(String title) {
        JMenu menu = new JMenu(title) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                // highlight when popup is open
                if (isSelected()) {
                    g2.setColor(BTN_HOVER);
                    g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 5, 5);
                }
                g2.setFont(MONO);
                g2.setColor(isSelected() ? TEXT : SUBTEXT);
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth()  - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
            @Override protected void paintBorder(Graphics g) {} // suppress Metal border
        };
        menu.setOpaque(false);
        menu.setBorder(new EmptyBorder(4, 8, 4, 8));
        menu.setFont(MONO);

        // Style the popup (dropdown container)
        JPopupMenu popup = menu.getPopupMenu();
        popup.setBackground(BG);
        popup.setBorder(BorderFactory.createLineBorder(BORDER_CLR, 1));
        popup.setOpaque(true);
        // Override popup painting to ensure solid dark background
        popup.setUI(new javax.swing.plaf.basic.BasicPopupMenuUI() {
            @Override public void paint(Graphics g, JComponent c) {
                g.setColor(BG);
                g.fillRect(0, 0, c.getWidth(), c.getHeight());
                super.paint(g, c);
            }
        });

        return menu;
    }

    /** Adds a custom-painted menu item with optional keyboard accelerator. */
    public static JMenuItem addMenuItem(JMenu menu, String label, KeyStroke accel, Runnable action) {
        JMenuItem item = new JMenuItem(label) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

                boolean armed = getModel().isArmed();
                // Background
                if (armed) {
                    g2.setColor(BTN_HOVER);
                    g2.fillRect(4, 1, getWidth() - 8, getHeight() - 2);
                } else {
                    g2.setColor(BG);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
                // Label
                g2.setFont(MONO);
                g2.setColor(isEnabled() ? (armed ? TEXT : SUBTEXT) : OVERLAY);
                FontMetrics fm = g2.getFontMetrics();
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(label, 14, ty);

                // Accelerator text (right-aligned, dimmer)
                if (accel != null) {
                    String accText = accelText(accel);
                    g2.setFont(MONO_SM);
                    g2.setColor(OVERLAY);
                    FontMetrics sfm = g2.getFontMetrics();
                    g2.drawString(accText, getWidth() - sfm.stringWidth(accText) - 14,
                            (getHeight() + sfm.getAscent() - sfm.getDescent()) / 2);
                }
                g2.dispose();
            }
            @Override protected void paintBorder(Graphics g) {} // suppress Metal box
        };
        item.setFont(MONO);
        item.setOpaque(false);
        item.setBorder(new EmptyBorder(6, 0, 6, accel != null ? 80 : 14));
        item.setPreferredSize(new Dimension(item.getPreferredSize().width + (accel != null ? 60 : 0), 30));
        if (accel != null) item.setAccelerator(accel);
        item.addActionListener(e -> action.run());
        menu.add(item);
        return item;
    }

    /** Adds a themed separator to a menu. */
    public static void addMenuSeparator(JMenu menu) {
        JSeparator sep = new JSeparator() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(BORDER_CLR);
                g.fillRect(0, getHeight() / 2, getWidth(), 1);
            }
        };
        sep.setPreferredSize(new Dimension(0, 9));
        sep.setOpaque(false);
        menu.add(sep);
    }

    /** Human-readable accelerator text (Ctrl+O, F5, Shift+F5, etc.). */
    private static String accelText(KeyStroke ks) {
        StringBuilder sb = new StringBuilder();
        int mod = ks.getModifiers();
        if ((mod & java.awt.event.InputEvent.CTRL_DOWN_MASK)  != 0) sb.append("Ctrl+");
        if ((mod & java.awt.event.InputEvent.SHIFT_DOWN_MASK) != 0) sb.append("Shift+");
        if ((mod & java.awt.event.InputEvent.META_DOWN_MASK)  != 0) sb.append("Cmd+");
        sb.append(java.awt.event.KeyEvent.getKeyText(ks.getKeyCode()));
        return sb.toString();
    }

    // ── Scrollbars ────────────────────────────────────────────────────────────
    public static void styleScrollBar(JScrollPane sp) {
        // NOTE: intentionally does NOT touch sp.setBorder — callers own their border
        for (JScrollBar bar : new JScrollBar[]{
                sp.getVerticalScrollBar(), sp.getHorizontalScrollBar()}) {
            bar.setBackground(BG_SURFACE);
            bar.setUI(new BasicScrollBarUI() {
                @Override protected void configureScrollBarColors() {
                    thumbColor            = BORDER_CLR;
                    trackColor            = BG_SURFACE;
                    thumbHighlightColor   = BTN_HOVER;
                    thumbDarkShadowColor  = BG_SURFACE;
                    thumbLightShadowColor = BG_SURFACE;
                }
                @Override protected JButton createDecreaseButton(int o) { return zeroBtn(); }
                @Override protected JButton createIncreaseButton(int o) { return zeroBtn(); }
                private JButton zeroBtn() {
                    JButton b = new JButton();
                    b.setPreferredSize(new Dimension(0, 0));
                    return b;
                }
            });
        }
    }

    // ── Slider ────────────────────────────────────────────────────────────────
    public static JSlider makeSlider(int min, int max, int value) {
        JSlider slider = new JSlider(min, max, value);
        // opaque = true + explicit background = the parent fills the dirty region before we paint,
        // which eliminates the ghost artifact when the thumb moves
        slider.setOpaque(true);
        slider.setBackground(BG_SURFACE);
        slider.setFocusable(false);
        slider.setPaintTicks(false);
        slider.setPaintLabels(false);
        // Do NOT set setPaintTrack(false) — that silences our paintTrack override

        boolean[] dragging = {false};
        slider.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e)  { dragging[0] = true;  slider.repaint(); }
            @Override public void mouseReleased(java.awt.event.MouseEvent e) { dragging[0] = false; slider.repaint(); }
        });

        slider.setUI(new javax.swing.plaf.basic.BasicSliderUI(slider) {
            @Override
            public void paintTrack(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int cy = trackRect.y + trackRect.height / 2;
                int h  = 4;
                // Background track
                g2.setColor(BORDER_CLR);
                g2.fillRoundRect(trackRect.x, cy - h / 2, trackRect.width, h, h, h);
                // Filled portion left of thumb
                int filled = thumbRect.x + thumbRect.width / 2 - trackRect.x;
                g2.setColor(OVERLAY);
                g2.fillRoundRect(trackRect.x, cy - h / 2, filled, h, h, h);
                g2.dispose();
            }

            @Override
            public void paintThumb(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Erase the entire thumb rect with the slider's own bg first — kills artifacts
                g2.setColor(BG_SURFACE);
                g2.fillRect(thumbRect.x, thumbRect.y, thumbRect.width, thumbRect.height);

                // Draw pill thumb
                int x = thumbRect.x + 1;
                int y = thumbRect.y + 3;
                int w = thumbRect.width - 2;
                int h = thumbRect.height - 6;
                g2.setColor(dragging[0] ? TEXT : SUBTEXT);
                g2.fillRoundRect(x, y, w, h, 6, 6);
                g2.setColor(dragging[0] ? OVERLAY : BORDER_CLR);
                g2.drawRoundRect(x, y, w - 1, h - 1, 6, 6);
                g2.dispose();
            }

            @Override public void paintTicks(Graphics g)  {}
            @Override public void paintFocus(Graphics g)  {}
            @Override public void paintLabels(Graphics g) {}
        });

        return slider;
    }

    // ── Section label ─────────────────────────────────────────────────────────
    public static JLabel sectionLabel(String text) {
        return sectionLabel(text, null);
    }

    public static JLabel sectionLabel(String text, Color accentColor) {
        JLabel lbl = new JLabel("   " + text.toUpperCase());
        lbl.setFont(MONO_SM);
        lbl.setForeground(OVERLAY);
        lbl.setBackground(BG_SURFACE);
        lbl.setOpaque(true);

        var bottomBorder = BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CLR);
        var leftBar      = BorderFactory.createMatteBorder(0, 3, 0, 0,
                accentColor != null ? accentColor : BG_SURFACE);
        var padding      = new EmptyBorder(7, 4, 7, 4);

        lbl.setBorder(BorderFactory.createCompoundBorder(
                bottomBorder,
                BorderFactory.createCompoundBorder(leftBar, padding)));
        return lbl;
    }

    // ── Split pane ────────────────────────────────────────────────────────────
    public static JSplitPane darkSplitPane(int orientation, Component top, Component bottom) {
        JSplitPane split = new JSplitPane(orientation, top, bottom);

        split.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(Graphics g) {
                        // Draw a centered 1px accent line on a dark background
                        g.setColor(BG);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        int mid = getHeight() / 2;
                        g.setColor(BORDER_CLR);
                        g.fillRect(0, mid - 1, getWidth(), 2);
                    }
                };
            }
        });

        // MUST be after setUI — BasicSplitPaneUI.installUI reinstalls the border
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setBackground(BG);
        split.setDividerSize(8);
        split.setContinuousLayout(true);

        return split;
    }
}
