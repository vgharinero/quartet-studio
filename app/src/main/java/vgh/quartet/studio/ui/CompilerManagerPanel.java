package vgh.quartet.studio.ui;

import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.utils.CompilerRegistry;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.util.List;

import static vgh.quartet.studio.ui.Theme.*;

/**
 * UI panel for managing compilers: loading from folder, creating new ones, and selecting the active one.
 */
public class CompilerManagerPanel extends JPanel {

    private final CompilerRegistry registry = new CompilerRegistry();
    private final DefaultListModel<CompilerMetadata> listModel = new DefaultListModel<>();
    private final JList<CompilerMetadata> compilerList;
    private final StudioContext context;

    public CompilerManagerPanel(StudioContext context) {
        this.context = context;
        setBackground(BG);
        setLayout(new BorderLayout());

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_SURFACE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CLR));
        header.add(Widgets.sectionLabel("Loaded Compilers"), BorderLayout.NORTH);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        toolbar.setBackground(BG_SURFACE);

        JButton loadBtn = Widgets.makeButton("Load Folder");
        loadBtn.addActionListener(e -> loadCompiler());

        JButton createBtn = Widgets.makeButton("Create New");
        createBtn.addActionListener(e -> createCompiler());

        toolbar.add(loadBtn);
        toolbar.add(createBtn);
        header.add(toolbar, BorderLayout.CENTER);

        // List
        compilerList = new JList<>(listModel);
        compilerList.setBackground(BG);
        compilerList.setForeground(TEXT);
        compilerList.setFont(MONO);
        compilerList.setSelectionBackground(BTN_HOVER);
        compilerList.setSelectionForeground(TEXT);
        compilerList.setFixedCellHeight(50);
        compilerList.setBorder(new EmptyBorder(10, 10, 10, 10));

        compilerList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                CompilerMetadata meta = (CompilerMetadata) value;
                JPanel p = new JPanel(new BorderLayout(10, 0));
                p.setBackground(isSelected ? BTN_HOVER : (index % 2 == 0 ? BG : BG_ROW_ALT));
                p.setBorder(new EmptyBorder(8, 12, 8, 12));

                JLabel name = new JLabel(meta.name());
                name.setFont(MONO_BOLD);
                name.setForeground(isSelected ? TEXT : SUBTEXT);

                JLabel detail = new JLabel(meta.language() + " v" + meta.version() + " by " + meta.author());
                detail.setFont(MONO_SM);
                detail.setForeground(OVERLAY);

                p.add(name, BorderLayout.NORTH);
                p.add(detail, BorderLayout.CENTER);

                if (meta.equals(context.getActiveCompiler())) {
                    JLabel activeLabel = new JLabel("ACTIVE");
                    activeLabel.setFont(MONO_SM);
                    activeLabel.setForeground(C_INSTR_ASSIGN);
                    p.add(activeLabel, BorderLayout.EAST);
                }

                return p;
            }
        });

        compilerList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                context.setActiveCompiler(compilerList.getSelectedValue());
                repaint();
            }
        });

        JScrollPane sp = new JScrollPane(compilerList);
        sp.setBorder(null);
        Widgets.styleScrollBar(sp);

        add(header, BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);

        refreshList();
    }

    private void refreshList() {
        listModel.clear();
        List<CompilerMetadata> compilers = registry.listCompilers();
        for (CompilerMetadata m : compilers) {
            listModel.addElement(m);
        }
    }

    private void loadCompiler() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File folder = chooser.getSelectedFile();
            try {
                registry.registerCompiler(folder);
                refreshList();
            } catch (Exception ex) {
                ErrorDialog.show(this, "Failed to load compiler", ex.getMessage());
            }
        }
    }

    private void createCompiler() {
        String name = JOptionPane.showInputDialog(this, "Compiler Name:");
        if (name == null || name.isBlank()) return;

        // In a real impl, this would scaffold a folder.
        // For POC, we'll just show an info dialog.
        JOptionPane.showMessageDialog(this, "Scaffolding " + name + " into registry...");
    }
}
