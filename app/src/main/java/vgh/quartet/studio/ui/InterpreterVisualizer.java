package vgh.quartet.studio.ui;

import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vgh.quartet.studio.Main;
import vgh.quartet.studio.instruction.Instruction;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.runtime.ExecutionContext;
import vgh.quartet.studio.runtime.value.*;

import static vgh.quartet.studio.ui.Theme.*;

public class InterpreterVisualizer extends JPanel {

    // ── State ────────────────────────────────────────────────────────────────
    private List<Quad>       program; // mutable — supports reloading
    private ExecutionContext  ctx;
    private int  errorPc   = -1;
    private int  stepCount = 0;

    // ── Widgets ──────────────────────────────────────────────────────────────
    private JList<Quad>       codeList;
    private DefaultTableModel userModel, tempModel;
    private JButton           runBtn, pauseBtn, stepBtn, restartBtn;
    private JSlider           speedSlider;
    private JLabel            statusLabel;
    private Timer             executionTimer;
    private JTextArea         terminalArea;

    // ─────────────────────────────────────────────────────────────────────────
    public InterpreterVisualizer(List<Quad> program) {
        this.program = program;
        this.ctx     = new ExecutionContext(program);

        setBackground(BG);
        setLayout(new BorderLayout());

        executionTimer = new Timer(500, e -> stepExecution());

        terminalArea = new JTextArea();
        terminalArea.setBackground(BG);
        terminalArea.setForeground(TEXT);
        terminalArea.setFont(MONO);
        terminalArea.setEditable(false);
        terminalArea.setMargin(new java.awt.Insets(10, 10, 10, 10));
        ctx.setOut((s) -> SwingUtilities.invokeLater(() -> terminalArea.append(s)));

        JScrollPane termScroll = new JScrollPane(terminalArea);
        termScroll.setBorder(null);
        Widgets.styleScrollBar(termScroll);
        
        JPanel termPanel = new JPanel(new BorderLayout());
        termPanel.setBackground(BG);
        termPanel.add(Widgets.sectionLabel("Output Console"), BorderLayout.NORTH);
        termPanel.add(termScroll, BorderLayout.CENTER);

        JSplitPane centerSplit = Widgets.darkSplitPane(JSplitPane.VERTICAL_SPLIT, buildCodePanel(), termPanel);
        centerSplit.setDividerLocation(420);
        centerSplit.setResizeWeight(0.7);

        add(centerSplit,         BorderLayout.CENTER);
        add(buildMemoryPanel(),  BorderLayout.EAST);
        add(buildControlPanel(), BorderLayout.SOUTH);

        refresh();
    }

    /** Reload the debugger with a new program without closing the window. */
    public void loadProgram(List<Quad> newProgram) {
        executionTimer.stop();
        this.program  = newProgram;
        this.ctx      = new ExecutionContext(newProgram);
        ctx.setOut((s) -> SwingUtilities.invokeLater(() -> terminalArea.append(s)));
        terminalArea.setText("");
        this.errorPc  = -1;
        this.stepCount = 0;
        codeList.setListData(newProgram.toArray(new Quad[0]));
        refresh();
    }

    // ── Menu bar ──────────────────────────────────────────────────────────────
    private JMenuBar buildMenuBar() {
        int ctrl  = InputEvent.CTRL_DOWN_MASK;
        int shift = InputEvent.SHIFT_DOWN_MASK;

        // ── File ──────────────────────────────────────────────────────────────
        JMenu fileMenu = Widgets.makeMenu("File");
        Widgets.addMenuItem(fileMenu, "Open file…",
                KeyStroke.getKeyStroke(KeyEvent.VK_O, ctrl),
                () -> {
                    Window parent = SwingUtilities.getWindowAncestor(this);
                    List<Quad> q = Main.openFilePicker((Frame)parent); 
                    if (q != null) loadProgram(q); 
                });
        Widgets.addMenuItem(fileMenu, "Load example…",
                KeyStroke.getKeyStroke(KeyEvent.VK_O, ctrl | shift),
                () -> {
                    Window parent = SwingUtilities.getWindowAncestor(this);
                    List<Quad> q = Main.openPicker((Frame)parent);
                    if (q != null) loadProgram(q); 
                });
        Widgets.addMenuSeparator(fileMenu);
        Widgets.addMenuItem(fileMenu, "Exit", null, () -> System.exit(0));

        // ── Debug ─────────────────────────────────────────────────────────────
        JMenu debugMenu = Widgets.makeMenu("Debug");
        Widgets.addMenuItem(debugMenu, "Run",
                KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0),
                () -> { executionTimer.start();  refreshControls(); });
        Widgets.addMenuItem(debugMenu, "Pause",
                KeyStroke.getKeyStroke(KeyEvent.VK_F5, shift),
                () -> { executionTimer.stop();   refreshControls(); });
        Widgets.addMenuItem(debugMenu, "Step",
                KeyStroke.getKeyStroke(KeyEvent.VK_F10, 0),
                this::stepExecution);
        Widgets.addMenuSeparator(debugMenu);
        Widgets.addMenuItem(debugMenu, "Restart",
                KeyStroke.getKeyStroke(KeyEvent.VK_F5, ctrl | shift), () -> {
                    executionTimer.stop();
                    ctx = new ExecutionContext(program);
                    ctx.setOut((s) -> SwingUtilities.invokeLater(() -> terminalArea.append(s)));
                    terminalArea.setText("");
                    errorPc = -1; stepCount = 0;
                    refresh();
                });

        // ── Help ──────────────────────────────────────────────────────────────
        JMenu helpMenu = Widgets.makeMenu("Help");
        Widgets.addMenuItem(helpMenu, "About Lava Interpreter", null, () ->
                ErrorDialog.show(this, "About",
                        "Quartet Studio\nA visual step-through debugger for the Quartet IR."));

        JMenuBar bar = Widgets.makeMenuBar();
        bar.add(fileMenu);
        bar.add(debugMenu);
        bar.add(helpMenu);
        return bar;
    }

    // ── Code panel ───────────────────────────────────────────────────────────
    private JScrollPane buildCodePanel() {
        codeList = new JList<>(program.toArray(new Quad[0]));
        codeList.setBackground(BG);
        codeList.setForeground(TEXT);
        codeList.setFont(MONO);
        codeList.setSelectionBackground(BG);
        codeList.setSelectionForeground(TEXT);
        codeList.setFixedCellHeight(28);

        codeList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {

                Quad    quad      = (Quad) value;
                int     pc        = ctx.getPc();
                boolean isCurrent = (index == pc);
                boolean isDone    = (index < pc);
                boolean isError   = (index == errorPc);

                JLabel label = new JLabel();
                label.setFont(MONO);
                label.setOpaque(true);

                String lineNo = String.format("<span style='color:%s'>%3d</span>",
                        hex(C_LINENO), index + 1);
                String html = "<html><tt>" + lineNo + "  "
                        + instrHtml(quad.instruction(), isDone) + "  "
                        + argsHtml(quad, isDone) + "</tt></html>";
                label.setText(html);

                if (isError)        label.setBackground(HL_ERROR_BG);
                else if (isCurrent) label.setBackground(HL_ACTIVE_BG);
                else                label.setBackground(index % 2 == 0 ? BG : BG_ROW_ALT);

                Color barColor = isError ? HL_ERROR_BAR : isCurrent ? HL_ACTIVE_BAR
                        : isDone ? HL_DONE_BAR : BG;
                label.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 3, 0, 0, barColor),
                        new EmptyBorder(2, 8, 2, 8)));
                return label;
            }
        });

        JScrollPane sp = new JScrollPane(codeList);
        sp.setBackground(BG);
        sp.getViewport().setBackground(BG);
        sp.setBorder(BorderFactory.createEmptyBorder()); // separator is on the memory panel's left border
        Widgets.styleScrollBar(sp);
        return sp;
    }

    /** HTML-colored instruction name based on category. */
    private String instrHtml(Instruction instr, boolean done) {
        Color c = done ? HL_DONE_FG : switch (instr) {
            case ADD, SUB, MUL, DIV, UPLUS, UMINUS            -> C_INSTR_ARITH;
            case GT, GTE, LT, LTE, EQ, NEQ                    -> C_INSTR_CMP;
            case AND, OR, NOT                                  -> C_INSTR_LOGIC;
            case JUMP, JUMPT, JUMPF, CALL, RET, LABEL,
                 PARAM, GET_PARAM, PRINT                       -> C_INSTR_CTRL;
            case ASSIGN, NEW, GET_FIELD, SET_FIELD             -> C_INSTR_ASSIGN;
            case CHAR_TO_INT, INT_TO_FLOAT                     -> C_INSTR_CAST;
        };
        return String.format("<span style='color:%s'><b>%-14s</b></span>", hex(c), instr.name());
    }

    /** HTML-colored args: inputs amber, arrow dim, output green. */
    private String argsHtml(Quad quad, boolean done) {
        Color argC = done ? HL_DONE_FG : C_ARG;
        Color outC = done ? HL_DONE_FG : C_OUTPUT;
        Color arrC = done ? HL_DONE_FG : C_ARROW;

        boolean hasArg1 = !(quad.arg1()   instanceof EmptyValue);
        boolean hasArg2 = !(quad.arg2()   instanceof EmptyValue);
        boolean hasOut  = !(quad.output() instanceof EmptyValue);

        StringBuilder sb = new StringBuilder();
        if (hasArg1) sb.append(span(quad.arg1().toString(), argC));
        if (hasArg2) { if (hasArg1) sb.append(span(", ", arrC)); sb.append(span(quad.arg2().toString(), argC)); }
        if (hasOut)  { sb.append(span("  ->  ", arrC)); sb.append(span(quad.output().toString(), outC)); }
        return sb.toString();
    }

    private String span(String text, Color c) {
        return String.format("<span style='color:%s'>%s</span>", hex(c), text);
    }

    // ── Memory panel ─────────────────────────────────────────────────────────
    private static final Color ACCENT_USER = new Color(0x40A02B); // green — user vars
    private static final Color ACCENT_TEMP = new Color(0x1E66F5); // blue  — temporals

    private JPanel buildMemoryPanel() {
        userModel = makeTableModel();
        tempModel = makeTableModel();

        JSplitPane split = Widgets.darkSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                memorySection("User Variables", ACCENT_USER, userModel),
                memorySection("Temporals",      ACCENT_TEMP, tempModel));
        split.setResizeWeight(0.5);

        // Outer wrapper — 1px left border is the vertical separator between panels
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);
        panel.setPreferredSize(new Dimension(320, 0));
        panel.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER_CLR));
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private DefaultTableModel makeTableModel() {
        return new DefaultTableModel(new Object[]{"Name", "Value", "Type"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private JPanel memorySection(String title, Color accent, DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setBackground(BG);
        table.setForeground(TEXT);
        table.setFont(MONO);
        table.setRowHeight(26);
        table.setGridColor(BORDER_CLR);
        table.setSelectionBackground(BTN_HOVER);
        table.setSelectionForeground(TEXT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setTableHeader(null);

        // Col 0 — Name: bold amber, left-aligned
        DefaultTableCellRenderer nameRenderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setFont(MONO_BOLD);
                setForeground(C_ARG);
                setBackground(sel ? BTN_HOVER : (row % 2 == 0 ? BG : BG_ROW_ALT));
                setBorder(new EmptyBorder(0, 10, 0, 8));
                setHorizontalAlignment(LEFT);
                return this;
            }
        };

        // Col 1 — Value: white, right-aligned
        DefaultTableCellRenderer valRenderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setFont(MONO);
                setForeground(TEXT);
                setBackground(sel ? BTN_HOVER : (row % 2 == 0 ? BG : BG_ROW_ALT));
                setBorder(new EmptyBorder(0, 4, 0, 4));
                setHorizontalAlignment(RIGHT);
                return this;
            }
        };

        // Col 2 — Type: dim overlay, left-aligned
        DefaultTableCellRenderer typeRenderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setFont(MONO_SM);
                setForeground(OVERLAY);
                setBackground(sel ? BTN_HOVER : (row % 2 == 0 ? BG : BG_ROW_ALT));
                setBorder(new EmptyBorder(0, 4, 0, 10));
                setHorizontalAlignment(LEFT);
                return this;
            }
        };

        table.getColumnModel().getColumn(0).setCellRenderer(nameRenderer);
        table.getColumnModel().getColumn(1).setCellRenderer(valRenderer);
        table.getColumnModel().getColumn(2).setCellRenderer(typeRenderer);
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(2).setPreferredWidth(60);

        JScrollPane sp = new JScrollPane(table);
        sp.setBackground(BG);
        sp.getViewport().setBackground(BG);
        sp.setBorder(null);
        Widgets.styleScrollBar(sp);

        JPanel section = new JPanel(new BorderLayout());
        section.setBackground(BG);
        section.add(Widgets.sectionLabel(title, accent), BorderLayout.NORTH);
        section.add(sp, BorderLayout.CENTER);
        return section;
    }

    // ── Control panel ─────────────────────────────────────────────────────────
    private JPanel buildControlPanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(BG_SURFACE);
        outer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_CLR));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        btnRow.setBackground(BG_SURFACE);

        runBtn     = Widgets.makeButton("Run",     C_INSTR_ASSIGN, C_INSTR_ASSIGN); // green
        pauseBtn   = Widgets.makeButton("Pause",   C_INSTR_CTRL,   C_INSTR_CTRL);   // peach
        stepBtn    = Widgets.makeButton("Step",    C_INSTR_ARITH,  C_INSTR_ARITH);  // blue
        restartBtn = Widgets.makeButton("Restart", BORDER_CLR,     SUBTEXT);         // neutral

        runBtn    .addActionListener(e -> { executionTimer.start();  refreshControls(); });
        pauseBtn  .addActionListener(e -> { executionTimer.stop();   refreshControls(); });
        stepBtn   .addActionListener(e -> stepExecution());
        restartBtn.addActionListener(e -> {
            executionTimer.stop();
            ctx = new ExecutionContext(program);
            errorPc = -1; stepCount = 0;
            refresh();
        });

        speedSlider = Widgets.makeSlider(50, 2000, 500);
        speedSlider.setPreferredSize(new Dimension(180, 28));
        speedSlider.addChangeListener(e -> executionTimer.setDelay(speedSlider.getValue()));

        JLabel fastLbl = new JLabel("Fast");
        fastLbl.setFont(MONO_SM);
        fastLbl.setForeground(OVERLAY);

        JLabel slowLbl = new JLabel("Slow");
        slowLbl.setFont(MONO_SM);
        slowLbl.setForeground(OVERLAY);

        JPanel speedPanel = new JPanel(new BorderLayout(6, 0));
        speedPanel.setBackground(BG_SURFACE);
        speedPanel.setBorder(new EmptyBorder(0, 16, 0, 16));
        speedPanel.add(fastLbl,     BorderLayout.WEST);
        speedPanel.add(speedSlider, BorderLayout.CENTER);
        speedPanel.add(slowLbl,     BorderLayout.EAST);

        btnRow.add(runBtn);
        btnRow.add(pauseBtn);
        btnRow.add(stepBtn);
        btnRow.add(restartBtn);
        btnRow.add(speedPanel);

        statusLabel = new JLabel("  Ready");
        statusLabel.setFont(MONO_SM);
        statusLabel.setForeground(OVERLAY);
        statusLabel.setBackground(CRUST);
        statusLabel.setOpaque(true);
        statusLabel.setBorder(new EmptyBorder(5, 12, 5, 12));

        outer.add(btnRow,      BorderLayout.CENTER);
        outer.add(statusLabel, BorderLayout.SOUTH);
        return outer;
    }

    // ── Execution ────────────────────────────────────────────────────────────
    private void stepExecution() {
        if (!ctx.hasNext()) {
            executionTimer.stop();
            refreshControls();
            return;
        }
        try {
            ctx.current().execute(ctx);
            ctx.advance();
            stepCount++;
            errorPc = -1;
            refresh();
        } catch (Exception ex) {
            executionTimer.stop();
            errorPc = ctx.getPc();
            refresh();
            Window parent = SwingUtilities.getWindowAncestor(this);
            ErrorDialog.show(parent,
                    "Runtime error at line " + (errorPc + 1),
                    ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
        }
    }

    // ── Refresh ──────────────────────────────────────────────────────────────
    private void refresh() {
        int pc = ctx.getPc();
        if (pc < program.size()) {
            codeList.setSelectedIndex(pc);
            codeList.ensureIndexIsVisible(pc);
        } else if (!program.isEmpty()) {
            codeList.clearSelection();
            codeList.ensureIndexIsVisible(program.size() - 1);
        }
        codeList.repaint();

        userModel.setRowCount(0);
        tempModel.setRowCount(0);
        for (Map.Entry<RefValue, Value> e : ctx.getMemory().entrySet()) {
            RefValue ref = e.getKey();
            Object[] row = formatValue(e.getValue());
            if (ref.kind() == RefValue.Kind.TEMP) tempModel.addRow(new Object[]{ref, row[0], row[1]});
            else                                   userModel.addRow(new Object[]{ref, row[0], row[1]});
        }
        refreshControls();
    }

    private void refreshControls() {
        boolean running = executionTimer.isRunning();
        boolean hasNext = ctx.hasNext();
        boolean errored = errorPc >= 0;

        runBtn    .setEnabled(!running && hasNext && !errored);
        pauseBtn  .setEnabled(running);
        stepBtn   .setEnabled(!running && hasNext && !errored);
        restartBtn.setEnabled(true);

        String state = errored ? "Error at line " + (errorPc + 1)
                : running  ? "Running"
                : !hasNext ? "Finished"
                :             "Paused";

        statusLabel.setText(String.format("  PC: %d   |   %s   |   Steps: %d",
                ctx.getPc(), state, stepCount));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    /** Returns [valueString, typeString] for display in separate columns. */
    private Object[] formatValue(Value val) {
        if (val instanceof IntValue   i) return new Object[]{String.valueOf(i.value()),    "int"};
        if (val instanceof FloatValue f) return new Object[]{String.valueOf(f.value()),    "float"};
        if (val instanceof BoolValue  b) return new Object[]{String.valueOf(b.value()),    "bool"};
        if (val instanceof CharValue  c) return new Object[]{"'" + c.value() + "'",        "char"};
        if (val instanceof EmptyValue)   return new Object[]{"-",                          ""};
        if (val instanceof RefValue   r) return new Object[]{r.toString(),                 ""};
        return new Object[]{val.toString(), ""};
    }
}
