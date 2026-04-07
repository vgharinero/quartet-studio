package vgh.lava;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.Map;
import vgh.lava.ir.Quad;
import vgh.lava.runtime.ExecutionContext;
import vgh.lava.runtime.value.*;

public class InterpreterVisualizer extends JFrame {

    private final List<Quad> program;
    private ExecutionContext ctx;
    
    private JList<Quad> codeList;
    
    private DefaultTableModel userVarsTableModel;
    private JTable userVarsTable;
    
    private DefaultTableModel tempVarsTableModel;
    private JTable tempVarsTable;
    
    private JButton runButton;
    private JButton pauseButton;
    private JButton stepButton;
    private JButton restartButton;
    
    private JSlider speedSlider;
    
    private Timer executionTimer;

    public InterpreterVisualizer(List<Quad> program) {
        super("Lava Interpreter Visualizer");
        this.program = program;
        this.ctx = new ExecutionContext(program);
        
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLayout(new BorderLayout());
        
        setupCodePanel();
        setupMemoryPanel();
        
        executionTimer = new Timer(500, e -> stepExecution());

        setupControlsPanel();
        
        setLocationRelativeTo(null);
        updateUIState();
    }
    
    private void setupCodePanel() {
        codeList = new JList<>(program.toArray(new Quad[0]));
        codeList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (index == ctx.getPc()) {
                    c.setBackground(Color.YELLOW);
                    c.setForeground(Color.BLACK);
                } else {
                    c.setBackground(list.getBackground());
                    c.setForeground(list.getForeground());
                }
                return c;
            }
        });
        
        JScrollPane scrollPane = new JScrollPane(codeList);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Instructions (Quads)"));
        add(scrollPane, BorderLayout.CENTER);
    }
    
    private void setupMemoryPanel() {
        userVarsTableModel = new DefaultTableModel(new Object[]{"Variable", "Value"}, 0);
        userVarsTable = new JTable(userVarsTableModel);
        JScrollPane userScrollPane = new JScrollPane(userVarsTable);
        userScrollPane.setBorder(BorderFactory.createTitledBorder("User Variables"));
        
        tempVarsTableModel = new DefaultTableModel(new Object[]{"Temporal", "Value"}, 0);
        tempVarsTable = new JTable(tempVarsTableModel);
        JScrollPane tempScrollPane = new JScrollPane(tempVarsTable);
        tempScrollPane.setBorder(BorderFactory.createTitledBorder("Temporals"));
        
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, userScrollPane, tempScrollPane);
        splitPane.setResizeWeight(0.5);
        
        JPanel container = new JPanel(new BorderLayout());
        container.setPreferredSize(new Dimension(350, 0));
        container.add(splitPane, BorderLayout.CENTER);
        
        add(container, BorderLayout.EAST);
    }
    
    private void setupControlsPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        
        runButton = new JButton("Run");
        pauseButton = new JButton("Pause");
        stepButton = new JButton("Step");
        restartButton = new JButton("Restart");
        
        speedSlider = new JSlider(JSlider.HORIZONTAL, 50, 2000, 500);
        speedSlider.setMajorTickSpacing(500);
        speedSlider.setMinorTickSpacing(100);
        speedSlider.setPaintTicks(true);
        speedSlider.setPaintLabels(true);
        speedSlider.addChangeListener(e -> {
            executionTimer.setDelay(speedSlider.getValue());
        });
        
        runButton.addActionListener(e -> {
            executionTimer.start();
            updateControlsState();
        });
        pauseButton.addActionListener(e -> {
            executionTimer.stop();
            updateControlsState();
        });
        stepButton.addActionListener(e -> {
            stepExecution();
        });
        restartButton.addActionListener(e -> {
            executionTimer.stop();
            ctx = new ExecutionContext(program);
            updateUIState();
            updateControlsState();
        });
        
        panel.add(runButton);
        panel.add(pauseButton);
        panel.add(stepButton);
        panel.add(restartButton);
        
        JPanel speedPanel = new JPanel(new BorderLayout());
        speedPanel.setBorder(BorderFactory.createTitledBorder("Speed (ms)"));
        speedPanel.add(speedSlider, BorderLayout.CENTER);
        
        panel.add(speedPanel);
        
        add(panel, BorderLayout.SOUTH);
        updateControlsState();
    }
    
    private void stepExecution() {
        if (ctx.hasNext()) {
            var quad = ctx.current();
            try {
                quad.execute(ctx);
                ctx.advance();
                updateUIState();
            } catch (Exception ex) {
                executionTimer.stop();
                JOptionPane.showMessageDialog(this, "Execution Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                updateControlsState();
            }
        } else {
            executionTimer.stop();
            updateControlsState();
        }
    }
    
    private void updateUIState() {
        // Update Code View selection
        int pc = ctx.getPc();
        if (pc < program.size()) {
            codeList.setSelectedIndex(pc);
            codeList.ensureIndexIsVisible(pc);
        } else if (program.size() > 0) {
            codeList.clearSelection();
            codeList.ensureIndexIsVisible(program.size() - 1);
        }
        codeList.repaint();
        
        // Update Memory Tables
        userVarsTableModel.setRowCount(0);
        tempVarsTableModel.setRowCount(0);
        
        for (Map.Entry<RefValue, Value> entry : ctx.getMemory().entrySet()) {
            RefValue ref = entry.getKey();
            String formattedValue = formatValue(entry.getValue());
            
            if (ref.kind() == RefValue.Kind.TEMP) {
                tempVarsTableModel.addRow(new Object[]{ref.value(), formattedValue});
            } else {
                userVarsTableModel.addRow(new Object[]{ref.value(), formattedValue});
            }
        }
        
        updateControlsState();
    }
    
    private String formatValue(Value val) {
        if (val instanceof IntValue i) return "INT (" + i.value() + ")";
        if (val instanceof FloatValue f) return "FLOAT (" + f.value() + ")";
        if (val instanceof BoolValue b) return "BOOL (" + b.value() + ")";
        if (val instanceof CharValue c) return "CHAR ('" + c.value() + "')";
        if (val instanceof EmptyValue) return "EMPTY";
        if (val instanceof RefValue r) return "REF (" + r.value() + ")";
        return val.toString();
    }
    
    private void updateControlsState() {
        boolean running = executionTimer.isRunning();
        boolean hasNext = ctx.hasNext();
        
        runButton.setEnabled(!running && hasNext);
        pauseButton.setEnabled(running);
        stepButton.setEnabled(!running && hasNext);
    }
}
