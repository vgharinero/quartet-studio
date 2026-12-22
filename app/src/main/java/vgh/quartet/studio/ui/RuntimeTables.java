package vgh.quartet.studio.ui;

import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.css.PseudoClass;
import javafx.scene.control.*;
import org.kordamp.ikonli.javafx.FontIcon;
import vgh.quartet.studio.ir.Quad;
import vgh.quartet.studio.runtime.value.EmptyValue;
import vgh.quartet.studio.runtime.value.RefValue;
import vgh.quartet.studio.runtime.value.Value;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Function;

/** Keep instruction indices stable for the debugger and source mapping. */
final class RuntimeTables {
    private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");
    private static final PseudoClass TEMP = PseudoClass.getPseudoClass("temporary");
    private static final PseudoClass UNUSED = PseudoClass.getPseudoClass("unused");
    private final IntegerProperty instruction = new SimpleIntegerProperty(-1);
    private final TableView<Quad> program;
    private final TableView<MemoryEntry> memory;

    record MemoryEntry(RefValue name, Value previous, Value value) {
        boolean changed() { return !Objects.equals(previous, value); }

        String display() {
            return changed() && previous != null ? previous + " → " + value : String.valueOf(value);
        }

        static List<MemoryEntry> snapshot(Map<RefValue, Value> before, Map<RefValue, Value> after) {
            return after.entrySet().stream()
                    .map(e -> new MemoryEntry(e.getKey(), before.get(e.getKey()), e.getValue()))
                    .sorted(Comparator.comparing(e -> e.name().toString())).toList();
        }
    }

    RuntimeTables(TableView<Quad> program, TableView<MemoryEntry> memory) {
        this.program = program;
        this.memory = memory;
        program.setId("program");
        program.setRowFactory(table -> new TableRow<>() {
            private final BooleanBinding active =
                    indexProperty().isEqualTo(instruction).and(emptyProperty().not());
            {
                active.addListener((o, old, selected) -> pseudoClassStateChanged(CURRENT, selected));
            }
        });
        var index = column(program, "sequence", 48, 48, Function.identity());
        index.getStyleClass().add("sequence");
        index.setResizable(false);
        index.setCellFactory(c -> new TableCell<>() {
            private final FontIcon pointer = new FontIcon("fas-caret-right");
            {
                getStyleClass().add("instruction-index");
                setContentDisplay(ContentDisplay.RIGHT);
            }
            @Override protected void updateItem(Quad item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : Integer.toString(getIndex() + 1));
                setGraphic(empty ? null : pointer);
            }
        });
        column(program, "instruction", 84, 108, Quad::instruction).getStyleClass().add("opcode");
        column(program, "arg1", 60, 100, Quad::arg1);
        column(program, "arg2", 60, 100, Quad::arg2);
        column(program, "destination", 80, 100, Quad::output);
        memory.setRowFactory(table -> new TableRow<>() {
            @Override protected void updateItem(MemoryEntry item, boolean empty) {
                super.updateItem(item, empty);
                pseudoClassStateChanged(CURRENT, !empty && item != null && item.changed());
            }
        });
        column(memory, "name", 64, 108, MemoryEntry::name);
        column(memory, "value", 84, 140, MemoryEntry::display).getStyleClass().add("memory-value");
        fit(program);
        fit(memory);
    }

    private static void fit(TableView<?> table) {
        table.widthProperty().addListener(o -> resize(table));
    }

    private static void resize(TableView<?> table) {
        double minimum = table.getColumns().stream().mapToDouble(TableColumn::getMinWidth).sum() + 16;
        table.setColumnResizePolicy(table.getWidth() < minimum ? TableView.UNCONSTRAINED_RESIZE_POLICY
                : TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private static <T, V> TableColumn<T, V> column(TableView<T> table, String key, int min, int pref,
                                                   Function<T, V> getter) {
        TableColumn<T, V> col = new TableColumn<>();
        col.setId(key);
        col.setSortable(false);
        col.setReorderable(false);
        col.setMinWidth(min);
        col.setPrefWidth(pref);
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(getter.apply(c.getValue())));
        col.setCellFactory(c -> new CodeCell<>() {
            @Override protected String display(V value) {
                return value.toString().replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
            }

            @Override protected void updateItem(V value, boolean empty) {
                super.updateItem(value, empty);
                pseudoClassStateChanged(TEMP, !empty && value instanceof RefValue ref && ref.kind() == RefValue.Kind.TEMP);
                pseudoClassStateChanged(UNUSED, !empty && value instanceof EmptyValue);
            }
        });
        table.getColumns().add(col);
        return col;
    }

    void localize(ResourceBundle labels) {
        for (var table : List.of(program, memory)) {
            for (var col : table.getColumns()) {
                col.setText("sequence".equals(col.getId()) ? "#" : labels.getString(col.getId()));
            }
        }
        program.setAccessibleText(labels.getString("ir"));
        memory.setAccessibleText(labels.getString("memoryTitle"));
        var empty = new Label(labels.getString("noValues"));
        empty.getStyleClass().add("runtime-empty");
        memory.setPlaceholder(empty);
    }

    void showProgram(List<Quad> quads) {
        var index = program.getColumns().getFirst();
        int digits = Integer.toString(quads.size()).length();
        int width = 48 + 8 * Math.max(0, digits - 3);
        index.setMaxWidth(width);
        index.setMinWidth(width);
        index.setPrefWidth(width);
        resize(program);
        program.getItems().setAll(quads);
    }

    void mark(int index) { instruction.set(index); }
}
