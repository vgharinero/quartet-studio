package vgh.quartet.studio.ui.teacher;

import javax.swing.*;
import java.awt.*;
import vgh.quartet.studio.ui.Theme;
import vgh.quartet.studio.ui.Widgets;

/**
 * Placeholder for the teacher-only testing/grading panel.
 */
public class TestingPanel extends JPanel {
    public TestingPanel() {
        setBackground(Theme.BG);
        setLayout(new BorderLayout());
        
        JLabel l = new JLabel("Teacher Testing & Grading Workbench", SwingConstants.CENTER);
        l.setFont(Theme.MONO_LG);
        l.setForeground(Theme.SUBTEXT);
        
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.BG);
        p.add(l);
        
        add(Widgets.sectionLabel("Testing (Teacher Edition)", Theme.ACCENT_RED), BorderLayout.NORTH);
        add(p, BorderLayout.CENTER);
    }
}
