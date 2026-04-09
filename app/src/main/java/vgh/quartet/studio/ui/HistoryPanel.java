package vgh.quartet.studio.ui;

import vgh.quartet.studio.model.CompilerMetadata;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static vgh.quartet.studio.ui.Theme.*;

/**
 * UI panel for browsing recent compilation runs.
 */
public class HistoryPanel extends JPanel {

    private final StudioContext context;
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> historyList;

    public HistoryPanel(StudioContext context) {
        this.context = context;
        setBackground(BG);
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_SURFACE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CLR));
        header.add(Widgets.sectionLabel("Run History"), BorderLayout.NORTH);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        toolbar.setBackground(BG_SURFACE);
        JButton refreshBtn = Widgets.makeButton("Refresh");
        refreshBtn.addActionListener(e -> refreshHistory());
        toolbar.add(refreshBtn);
        header.add(toolbar, BorderLayout.CENTER);

        historyList = new JList<>(listModel);
        historyList.setBackground(BG);
        historyList.setForeground(TEXT);
        historyList.setFont(MONO);
        historyList.setSelectionBackground(BTN_HOVER);
        historyList.setSelectionForeground(TEXT);
        historyList.setFixedCellHeight(40);
        historyList.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane sp = new JScrollPane(historyList);
        sp.setBorder(null);
        Widgets.styleScrollBar(sp);

        add(header, BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);

        context.addCompilerListener(meta -> refreshHistory());
        refreshHistory();
    }

    private void refreshHistory() {
        listModel.clear();
        CompilerMetadata active = context.getActiveCompiler();
        if (active == null) return;

        Path historyPath = Path.of(System.getProperty("user.home"), ".quartet-studio", "history", active.name());
        if (!Files.exists(historyPath)) return;

        try (Stream<Path> paths = Files.list(historyPath)) {
            paths.filter(Files::isDirectory)
                 .sorted((a, b) -> b.getFileName().toString().compareTo(a.getFileName().toString()))
                 .map(p -> p.getFileName().toString())
                 .forEach(listModel::addElement);
        } catch (IOException ignored) {}
    }
}
