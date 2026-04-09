package vgh.quartet.studio.ui;

import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.RTextScrollPane;
import vgh.quartet.studio.model.CompilerMetadata;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.utils.RunEngine;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;

import static vgh.quartet.studio.ui.Theme.*;

/**
 * The main workspace: a code editor on the left and output panels on the right.
 */
public class CodeEditorPanel extends JPanel {

    private final StudioContext context;
    private final RunEngine engine = new RunEngine();
    
    private final RSyntaxTextArea editor;
    private final JTabbedPane outputTabs;
    
    // Tables for output
    private final DefaultTableModel tokenModel;
    private final DefaultTableModel symbolModel;
    private final DefaultTableModel recordModel;
    private final DefaultTableModel functionModel;
    private final JTextArea quartetArea;
    private final JTextArea errorArea;

    public CodeEditorPanel(StudioContext context) {
        this.context = context;
        setBackground(BG);
        setLayout(new BorderLayout());

        // Top Toolbar
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(BG_SURFACE);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CLR));
        
        JPanel leftTool = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        leftTool.setBackground(BG_SURFACE);
        JButton runBtn = Widgets.makeButton("Compile & Run", C_INSTR_ASSIGN, C_INSTR_ASSIGN);
        runBtn.addActionListener(e -> runCompilation());
        leftTool.add(runBtn);
        
        toolbar.add(leftTool, BorderLayout.WEST);
        add(toolbar, BorderLayout.NORTH);

        // Editor
        editor = new RSyntaxTextArea();
        editor.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_PYTHON); // Default to Python for compiler editing
        editor.setTheme(new org.fife.ui.rsyntaxtextarea.Theme(editor)); // Default dark-ish
        editor.setBackground(BG);
        editor.setForeground(TEXT);
        editor.setCaretColor(TEXT);
        editor.setCurrentLineHighlightColor(HL_ACTIVE_BG);
        editor.setFont(MONO);
        
        RTextScrollPane editorScroll = new RTextScrollPane(editor);
        editorScroll.setBorder(null);
        Widgets.styleScrollBar(editorScroll);

        // Output Tabs
        outputTabs = new JTabbedPane();
        outputTabs.setBackground(BG_SURFACE);
        outputTabs.setForeground(SUBTEXT);
        outputTabs.setFont(MONO_SM);
        
        tokenModel = new DefaultTableModel(new Object[]{"Line", "Type", "Value"}, 0);
        symbolModel = new DefaultTableModel(new Object[]{"Name", "Type", "Scope"}, 0);
        recordModel = new DefaultTableModel(new Object[]{"Record", "Fields"}, 0);
        functionModel = new DefaultTableModel(new Object[]{"Function", "Return", "Params"}, 0);
        
        outputTabs.addTab("Tokens", createTablePanel(tokenModel));
        outputTabs.addTab("Symbols", createTablePanel(symbolModel));
        outputTabs.addTab("Records", createTablePanel(recordModel));
        outputTabs.addTab("Functions", createTablePanel(functionModel));
        
        quartetArea = new JTextArea();
        setupTextOutput(quartetArea);
        outputTabs.addTab("Quartets", createScrollPanel(quartetArea));
        
        errorArea = new JTextArea();
        setupTextOutput(errorArea);
        errorArea.setForeground(ACCENT_RED);
        outputTabs.addTab("Errors", createScrollPanel(errorArea));

        JSplitPane split = Widgets.darkSplitPane(JSplitPane.HORIZONTAL_SPLIT, editorScroll, outputTabs);
        split.setDividerLocation(600);
        add(split, BorderLayout.CENTER);
    }

    private void setupTextOutput(JTextArea area) {
        area.setBackground(BG);
        area.setForeground(TEXT);
        area.setFont(MONO);
        area.setEditable(false);
        area.setMargin(new Insets(10, 10, 10, 10));
    }

    private JPanel createTablePanel(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setBackground(BG);
        table.setForeground(TEXT);
        table.setFont(MONO_SM);
        table.setRowHeight(24);
        table.getTableHeader().setBackground(BG_SURFACE);
        table.getTableHeader().setForeground(OVERLAY);
        table.setGridColor(BORDER_CLR);
        
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(null);
        Widgets.styleScrollBar(sp);
        
        JPanel p = new JPanel(new BorderLayout());
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private JScrollPane createScrollPanel(JComponent comp) {
        JScrollPane sp = new JScrollPane(comp);
        sp.setBorder(null);
        Widgets.styleScrollBar(sp);
        return sp;
    }

    private void runCompilation() {
        CompilerMetadata active = context.getActiveCompiler();
        if (active == null) {
            ErrorDialog.show(this, "No compiler selected", "Please go to Compiler Manager and select an active compiler.");
            return;
        }

        String source = editor.getText();
        try {
            RunResult result = engine.run(active, source);
            updateUI(result);
        } catch (Exception ex) {
            ErrorDialog.show(this, "Run failed", ex.getMessage());
        }
    }

    private void updateUI(RunResult res) {
        tokenModel.setRowCount(0);
        if (res.tokens() != null) {
            for (var t : res.tokens()) tokenModel.addRow(new Object[]{t.line(), t.type(), t.value()});
        }

        symbolModel.setRowCount(0);
        recordModel.setRowCount(0);
        functionModel.setRowCount(0);
        if (res.tables() != null) {
            if (res.tables().symbols() != null) {
                for (var s : res.tables().symbols()) symbolModel.addRow(new Object[]{s.name(), s.type(), s.scope()});
            }
            if (res.tables().records() != null) {
                for (var r : res.tables().records()) recordModel.addRow(new Object[]{r.name(), r.fields()});
            }
            if (res.tables().functions() != null) {
                for (var f : res.tables().functions()) functionModel.addRow(new Object[]{f.name(), f.returnType(), f.params()});
            }
        }

        StringBuilder qText = new StringBuilder();
        for (var q : res.quads()) qText.append(q.toString()).append("\n");
        quartetArea.setText(qText.toString());

        StringBuilder errText = new StringBuilder();
        if (res.errors() != null) {
            for (var e : res.errors()) errText.append(String.format("[%s] Line %d: %s\n", e.phase(), e.line(), e.message()));
        }
        errorArea.setText(errText.toString());
        
        if (res.hasErrors()) {
            outputTabs.setSelectedComponent(outputTabs.getComponentAt(5)); // Show error tab
        } else {
            outputTabs.setSelectedIndex(0);
        }
    }
}
