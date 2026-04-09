package vgh.quartet.studio.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.runtime.ExecutionContext;
import vgh.quartet.studio.runtime.value.RefValue;
import vgh.quartet.studio.runtime.value.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class InterpreterController {

    @FXML private Button runBtn, pauseBtn, stepBtn, resetBtn;
    @FXML private Slider speedSlider;
    @FXML private ListView<Quad> codeList;
    @FXML private TextArea terminalArea;
    @FXML private Label statusLbl;

    @FXML private TableView<MemoryRow> userVarTable;
    @FXML private TableColumn<MemoryRow, String> userVarNameCol;
    @FXML private TableColumn<MemoryRow, String> userVarValCol;
    @FXML private TableColumn<MemoryRow, String> userVarTypeCol;

    @FXML private TableView<MemoryRow> tempVarTable;
    @FXML private TableColumn<MemoryRow, String> tempVarNameCol;
    @FXML private TableColumn<MemoryRow, String> tempVarValCol;
    @FXML private TableColumn<MemoryRow, String> tempVarTypeCol;

    private ExecutionContext ctx;
    private List<Quad> program = new ArrayList<>();
    private Timeline timeline;
    private int stepCount = 0;

    @FXML
    public void initialize() {
        setupTable(userVarTable, userVarNameCol, userVarValCol, userVarTypeCol);
        setupTable(tempVarTable, tempVarNameCol, tempVarValCol, tempVarTypeCol);

        timeline = new Timeline(new KeyFrame(Duration.millis(500), e -> handleStep()));
        timeline.setCycleCount(Timeline.INDEFINITE);

        speedSlider.valueProperty().addListener((obs, oldV, newV) -> {
            timeline.stop();
            timeline.getKeyFrames().setAll(new KeyFrame(Duration.millis(newV.doubleValue()), e -> handleStep()));
        });
        
        // Custom cell renderer for the code list to highlight current PC
        codeList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Quad item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText((getIndex() + 1) + "  " + item.toString());
                    if (ctx != null && getIndex() == ctx.getPc()) {
                        setStyle("-fx-background-color: -fx-accent-blue; -fx-text-fill: #11111b;");
                    } else {
                        setStyle("");
                    }
                }
            }
        });
    }

    private void setupTable(TableView<MemoryRow> table, TableColumn<MemoryRow, String> nameCol, TableColumn<MemoryRow, String> valCol, TableColumn<MemoryRow, String> typeCol) {
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        valCol.setCellValueFactory(new PropertyValueFactory<>("value"));
        typeCol.setCellValueFactory(new PropertyValueFactory<>("type"));
    }

    public void loadProgram(List<Quad> newProgram) {
        timeline.stop();
        this.program = newProgram;
        this.ctx = new ExecutionContext(newProgram);
        this.stepCount = 0;
        
        ctx.setOut(s -> Platform.runLater(() -> terminalArea.append(s)));
        
        codeList.setItems(FXCollections.observableArrayList(newProgram));
        terminalArea.clear();
        refresh();
    }

    @FXML private void handleRun() { timeline.play(); refreshControls(); }
    @FXML private void handlePause() { timeline.stop(); refreshControls(); }
    @FXML private void handleReset() { loadProgram(program); }

    @FXML
    private void handleStep() {
        if (ctx == null || !ctx.hasNext()) {
            timeline.stop();
            refreshControls();
            return;
        }

        try {
            ctx.current().execute(ctx);
            ctx.advance();
            stepCount++;
            refresh();
        } catch (Exception ex) {
            timeline.stop();
            statusLbl.setText("Error: " + ex.getMessage());
            refreshControls();
        }
    }

    private void refresh() {
        if (ctx == null) return;
        
        codeList.getSelectionModel().select(ctx.getPc());
        codeList.scrollTo(ctx.getPc());
        codeList.refresh();

        ObservableList<MemoryRow> users = FXCollections.observableArrayList();
        ObservableList<MemoryRow> temps = FXCollections.observableArrayList();

        for (Map.Entry<RefValue, Value> e : ctx.getMemory().entrySet()) {
            MemoryRow row = new MemoryRow(e.getKey().toString(), e.getValue().toString(), "");
            if (e.getKey().kind() == RefValue.Kind.TEMP) temps.add(row);
            else users.add(row);
        }

        userVarTable.setItems(users);
        tempVarTable.setItems(temps);
        
        statusLbl.setText(String.format("PC: %d | Steps: %d", ctx.getPc(), stepCount));
        refreshControls();
    }

    private void refreshControls() {
        boolean running = timeline.getStatus() == Timeline.Status.RUNNING;
        boolean hasNext = ctx != null && ctx.hasNext();
        runBtn.setDisable(running || !hasNext);
        pauseBtn.setDisable(!running);
        stepBtn.setDisable(running || !hasNext);
    }

    public static class MemoryRow {
        private final String name, value, type;
        public MemoryRow(String name, String value, String type) {
            this.name = name; this.value = value; this.type = type;
        }
        public String getName() { return name; }
        public String getValue() { return value; }
        public String getType() { return type; }
    }
}
