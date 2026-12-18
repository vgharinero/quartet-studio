package vgh.quartet.studio.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;
import vgh.quartet.studio.model.RunResult;
import vgh.quartet.studio.utils.RunEngine;

import java.io.IOException;

public class CodeEditorController {

    @FXML private Button runBtn;
    @FXML private CodeArea codeArea;
    @FXML private TabPane outputTabs;
    
    @FXML private TableView<RunResult.TokenRecord> tokenTable;
    @FXML private TableColumn<RunResult.TokenRecord, Integer> tokenLineCol;
    @FXML private TableColumn<RunResult.TokenRecord, String> tokenTypeCol;
    @FXML private TableColumn<RunResult.TokenRecord, String> tokenValueCol;

    @FXML private TableView<RunResult.SymbolRecord> symbolTable;
    @FXML private TableColumn<RunResult.SymbolRecord, String> symNameCol;
    @FXML private TableColumn<RunResult.SymbolRecord, String> symTypeCol;
    @FXML private TableColumn<RunResult.SymbolRecord, String> symScopeCol;

    @FXML private TextArea quartetArea;
    @FXML private TextArea consoleArea;
    @FXML private ListView<String> errorList;

    private final RunEngine engine = new RunEngine();
    private StudioContext context;

    @FXML
    public void initialize() {
        codeArea.setParagraphGraphicFactory(LineNumberFactory.get(codeArea));
        
        // Setup table columns
        tokenLineCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().line()));
        tokenTypeCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().type()));
        tokenValueCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().value()));

        symNameCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().name()));
        symTypeCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().type()));
        symScopeCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().scope()));

        // Placeholder text
        codeArea.replaceText("# Write your code here\nx = 1\nprint(x)");
    }

    public void setContext(StudioContext context) {
        this.context = context;
    }

    @FXML
    private void handleRun() {
        if (context == null || context.getActiveCompiler() == null) {
            alert("No active compiler", "Please select a compiler in the Compiler Manager first.");
            return;
        }

        try {
            RunResult result = engine.run(context.getActiveCompiler(), codeArea.getText());
            updateUI(result);
        } catch (IOException e) {
            alert("Execution Error", e.getMessage());
        }
    }

    private void updateUI(RunResult res) {
        // Tokens
        tokenTable.getItems().clear();
        if (res.tokens() != null) tokenTable.getItems().setAll(res.tokens());

        // Symbols
        symbolTable.getItems().clear();
        if (res.tables() != null && res.tables().symbols() != null) {
            symbolTable.getItems().setAll(res.tables().symbols());
        }

        // Quartets
        StringBuilder sb = new StringBuilder();
        res.quads().forEach(q -> sb.append(q.toString()).append("\n"));
        quartetArea.setText(sb.toString());

        // Console
        consoleArea.setText(res.rawOutput());

        // Errors
        errorList.getItems().clear();
        if (res.hasErrors()) {
            res.errors().forEach(err -> 
                errorList.getItems().add(String.format("[%s] Line %d: %s", err.phase(), err.line(), err.message()))
            );
            outputTabs.getSelectionModel().select(4); // Select Errors tab
        } else {
            outputTabs.getSelectionModel().select(0);
        }
    }

    @FXML
    private void handleBridge() {
        if (context != null) {
            // Signal navigation to Interpreter
            // context.requestTabSwitch("INTERPRETER");
        }
    }

    private void alert(String title, String content) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(content);
        a.showAndWait();
    }
}
