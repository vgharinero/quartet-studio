package vgh.quartet.studio.ui;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.fxmisc.richtext.CodeArea;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Run with -Dui=true on a desktop or Xvfb. No compiler is launched. */
@EnabledIfSystemProperty(named = "ui", matches = "true")
class WorkspaceUiTest {
    @BeforeAll static void startToolkit() {
        Platform.startup(() -> Platform.setImplicitExit(false));
    }

    @AfterAll static void stopToolkit() { Platform.exit(); }

    private static void onFxThread(Callable<Void> action) throws Exception {
        var task = new FutureTask<>(action);
        Platform.runLater(task);
        task.get(20, TimeUnit.SECONDS);
    }

    @Test void markerDoesNotMoveSelectionAndClearsAfterLinesShift() throws Exception {
        onFxThread(() -> {
            var editor = new CodeArea();
            var marker = new ExecutionMarker(editor);
            editor.replaceText("first\nsecond\nthird");
            editor.selectRange(1, 4);
            marker.show(2);
            assertEquals("irs", editor.getSelectedText());
            assertTrue(editor.getParagraph(1).getParagraphStyle().contains("executing"));
            editor.insertText(0, "new\n");
            marker.invalidate();
            assertTrue(editor.getParagraphs().stream().noneMatch(p -> p.getParagraphStyle().contains("executing")));
            assertFalse(marker.marks(1));
            return null;
        });
    }

    @Test void worksheetPreservesFileCoordinatesAcrossEdits() throws Exception {
        onFxThread(() -> {
            var document = new WorksheetEditor();
            String source = "ID = [a-z]+\n  ---  \nabc\n";
            document.load(source, true);
            assertEquals(source, document.text());
            document.rules.appendText("\nNUM = [0-9]+");
            assertEquals(3, document.linesBefore(document.input));
            assertEquals(document.text().indexOf("abc"), document.offset(document.input));
            document.select(0, 2);
            assertEquals("ID", document.rules.getSelectedText());
            int start = document.offset(document.input);
            document.select(start, start + 3);
            assertEquals("abc", document.input.getSelectedText());
            document.load("missing divider", true);
            assertEquals("missing divider", document.text());
            assertEquals(0, document.offset(document.input));
            document.load(source, false);
            assertEquals(source, document.input.getText());
            assertFalse(document.rules.isUndoAvailable());
            return null;
        });
    }

    @Test void launcherAndMenusFollowTheActiveDocument() throws Exception {
        onFxThread(() -> {
            var loader = new FXMLLoader(getClass().getResource("MainView.fxml"));
            Parent root = loader.load();
            var window = new Stage();
            try {
                window.setScene(new Scene(root, 960, 540));
                window.show();
                var nodes = loader.getNamespace();
                var menus = (MenuBar) nodes.get("menuBar");
                var commands = new java.util.HashMap<String, MenuItem>();
                menus.getMenus().forEach(menu -> menu.getItems().forEach(item -> commands.put(item.getId(), item)));
                assertTrue(commands.get("closeProject").isDisable());
                ((Button) nodes.get("lexer")).fire();
                assertFalse(commands.get("tests").isDisable());
                assertTrue(commands.get("lastRun").isDisable());
                assertTrue(commands.get("step").isDisable());
                var editor = (CodeArea) root.lookup("#editor");
                assertTrue(editor.getText().contains("score2 = score + 1"));
                assertFalse(editor.getText().contains("---"));
                assertTrue(((Label) nodes.get("filename")).getText().endsWith(".calc"));
                assertFalse(((Button) nodes.get("scan")).isVisible());
                var stage = (ChoiceBox<?>) nodes.get("calcStage");
                assertTrue(stage.isVisible());
                stage.getSelectionModel().selectLast();
                assertEquals("codegen", stage.getValue());
                assertTrue(editor.getText().contains("score2 = score + 1"));
                commands.get("find").fire();
                ((TextField) nodes.get("query")).setText("score");
                ((Button) nodes.get("following")).fire();
                assertEquals("score", editor.getSelectedText());
                commands.get("closeProject").fire();
                assertTrue(root.lookup("#start").isVisible());
                assertFalse(((Button) nodes.get("back")).isVisible());
                assertTrue(editor.getText().isEmpty());
                assertFalse(editor.isUndoAvailable());
                assertTrue(commands.get("compile").isDisable());
                ((Button) nodes.get("regex")).fire();
                assertEquals("score = 42\nscore2 = 0xFF\n", editor.getText());
                assertFalse(stage.isVisible());
                var rules = (CodeArea) root.lookup("#regexRules");
                assertTrue(rules.getText().startsWith("WORD = "));
                assertFalse(rules.getText().contains("---"));
                assertTrue(((Label) nodes.get("filename")).getText().endsWith(".mini"));
                assertTrue(commands.get("step").isDisable());
            } finally {
                window.close();
            }
            return null;
        });
    }
}
