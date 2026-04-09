package vgh.quartet.studio.ui;

import java.awt.*;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static vgh.quartet.studio.ui.Theme.*;

/** Modal dialog for choosing a bundled .quartets example or a file from disk. */
public final class FilePickerDialog {

    private FilePickerDialog() {}

    public record Result(boolean confirmed, Path diskFile, int bundledIndex) {}

    public static Result show(Frame owner, List<String> examples) {
        JDialog dialog = new JDialog(owner, "Lava Interpreter", true);
        dialog.setUndecorated(true);
        dialog.setSize(480, 360);
        dialog.setLocationRelativeTo(owner);
        dialog.setResizable(false);

        JPanel root = Widgets.darkPanel(new BorderLayout());
        root.setBorder(BorderFactory.createLineBorder(BORDER_CLR));
        dialog.setContentPane(root);

        // ── Title bar ─────────────────────────────────────────────────────────
        JPanel titleBar = new JPanel(new BorderLayout());
        titleBar.setBackground(BG_SURFACE);
        titleBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CLR),
                new EmptyBorder(12, 18, 12, 18)));

        JLabel titleLbl    = new JLabel("Load a .quartets file");
        titleLbl.setFont(MONO_LG);
        titleLbl.setForeground(TEXT);

        JLabel subtitleLbl = new JLabel("  Select a bundled example or browse from disk");
        subtitleLbl.setFont(MONO_SM);
        subtitleLbl.setForeground(OVERLAY);

        JPanel titleBox = new JPanel(new BorderLayout(0, 4));
        titleBox.setBackground(BG_SURFACE);
        titleBox.add(titleLbl,    BorderLayout.NORTH);
        titleBox.add(subtitleLbl, BorderLayout.CENTER);
        titleBar.add(titleBox, BorderLayout.CENTER);

        // Drag-to-move
        Point[] dragOrigin = {null};
        titleBar.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) { dragOrigin[0] = e.getPoint(); }
        });
        titleBar.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseDragged(java.awt.event.MouseEvent e) {
                if (dragOrigin[0] == null) return;
                Point loc = dialog.getLocation();
                dialog.setLocation(loc.x + e.getX() - dragOrigin[0].x,
                                   loc.y + e.getY() - dragOrigin[0].y);
            }
        });

        // ── Examples list ─────────────────────────────────────────────────────
        DefaultListModel<String> model = new DefaultListModel<>();
        examples.forEach(model::addElement);

        JList<String> exampleList = new JList<>(model);
        exampleList.setFont(MONO);
        exampleList.setBackground(BG);
        exampleList.setForeground(TEXT);
        exampleList.setSelectionBackground(BTN_HOVER);
        exampleList.setSelectionForeground(C_ARG);
        exampleList.setFixedCellHeight(34);
        exampleList.setSelectedIndex(examples.isEmpty() ? -1 : 0);
        exampleList.setBorder(null);
        exampleList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> l, Object v, int i, boolean sel, boolean foc) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(l, v, i, sel, foc);
                lbl.setFont(MONO);
                lbl.setBackground(sel ? BTN_HOVER : (i % 2 == 0 ? BG : BG_ROW_ALT));
                lbl.setForeground(sel ? C_ARG : TEXT);
                lbl.setBorder(new EmptyBorder(0, 14, 0, 14));
                lbl.setOpaque(true);
                return lbl;
            }
        });

        JScrollPane listScroll = new JScrollPane(exampleList);
        listScroll.setBackground(BG);
        listScroll.getViewport().setBackground(BG);
        listScroll.setBorder(BorderFactory.createLineBorder(BORDER_CLR));
        Widgets.styleScrollBar(listScroll);

        JPanel listPanel = Widgets.darkPanel(new BorderLayout());
        listPanel.add(Widgets.sectionLabel("Bundled Examples"), BorderLayout.NORTH);
        listPanel.add(listScroll, BorderLayout.CENTER);

        // ── Browse row (OS native picker) ─────────────────────────────────────
        final Path[]    chosenFile = {null};
        final boolean[] useDisk    = {false};

        JLabel chosenPath = new JLabel("  No file chosen");
        chosenPath.setFont(MONO_SM);
        chosenPath.setForeground(OVERLAY);

        JButton browseBtn = Widgets.makeButton("Browse…");
        browseBtn.addActionListener(e -> {
            // Use java.awt.FileDialog for the OS native picker
            FileDialog fd = new FileDialog(owner, "Open .quartets file", FileDialog.LOAD);
            fd.setFilenameFilter((dir, name) -> name.endsWith(".quartets"));
            fd.setVisible(true);
            if (fd.getFile() != null) {
                chosenFile[0] = Path.of(fd.getDirectory(), fd.getFile());
                useDisk[0]    = true;
                exampleList.clearSelection();
                chosenPath.setText("  " + chosenFile[0].getFileName());
                chosenPath.setForeground(TEXT);
            }
        });

        JPanel browseRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        browseRow.setBackground(BG);
        browseRow.setBorder(new EmptyBorder(10, 0, 0, 0));
        browseRow.add(browseBtn);
        browseRow.add(chosenPath);

        JPanel center = Widgets.darkPanel(new BorderLayout());
        center.setBorder(new EmptyBorder(16, 20, 8, 20));
        center.add(listPanel,  BorderLayout.CENTER);
        center.add(browseRow,  BorderLayout.SOUTH);

        // ── Footer ────────────────────────────────────────────────────────────
        AtomicBoolean confirmed = new AtomicBoolean(false);
        JButton okBtn     = Widgets.makeButton("Open");
        JButton cancelBtn = Widgets.makeButton("Cancel");
        okBtn    .addActionListener(e -> { confirmed.set(true); dialog.dispose(); });
        cancelBtn.addActionListener(e -> dialog.dispose());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(BG_SURFACE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_CLR));
        footer.add(cancelBtn);
        footer.add(okBtn);

        root.add(titleBar, BorderLayout.NORTH);
        root.add(center,   BorderLayout.CENTER);
        root.add(footer,   BorderLayout.SOUTH);

        dialog.setVisible(true); // blocks

        int selectedIdx = exampleList.getSelectedIndex();
        return new Result(
                confirmed.get(),
                useDisk[0] ? chosenFile[0] : null,
                confirmed.get() && !useDisk[0] ? selectedIdx : -1);
    }
}
