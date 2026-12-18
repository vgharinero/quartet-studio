package vgh.quartet.studio.ui;

import javafx.scene.control.*;
import javafx.scene.input.KeyCombination;

import java.util.*;

/** Menu bar and project picker share the same commands and availability. */
final class StudioMenus {
    private final Map<String, MenuItem> commands = new LinkedHashMap<>();
    private final MenuBar bar;

    StudioMenus(MenuBar bar) { this.bar = bar; }

    Menu add(String key) {
        var menu = new Menu();
        menu.setId(key);
        bar.getMenus().add(menu);
        return menu;
    }

    MenuItem action(Menu parent, String key, String shortcut, Runnable run) {
        var item = new MenuItem();
        item.setId(key);
        if (shortcut != null) item.setAccelerator(KeyCombination.keyCombination(shortcut));
        item.setOnAction(event -> { if (!item.isDisable()) run.run(); });
        commands.put(key, item);
        parent.getItems().add(item);
        return item;
    }

    void tool(Menu parent, Button button, String shortcut) {
        MenuItem item = action(parent, button.getId(), shortcut, button::fire);
        item.textProperty().bind(button.textProperty());
        Tooltip hint = new Tooltip();
        hint.textProperty().bind(button.textProperty().concat("  ·  " + item.getAccelerator().getDisplayText()));
        button.setTooltip(hint);
        button.accessibleTextProperty().bind(button.textProperty());
        item.disableProperty().bind(button.disabledProperty().or(button.visibleProperty().not()));
    }

    CheckMenuItem option(Menu menu, String key, boolean initial, java.util.function.Consumer<Boolean> apply) {
        var item = new CheckMenuItem();
        item.setId(key);
        commands.put(key, item);
        menu.getItems().add(item);
        item.setSelected(initial);
        item.selectedProperty().addListener((o, old, value) -> apply.accept(value));
        return item;
    }

    void projectPicker(MenuButton picker, String... keys) {
        for (String key : keys) {
            if (key.isEmpty()) {
                picker.getItems().add(new SeparatorMenuItem());
                continue;
            }
            MenuItem original = commands.get(key);
            var copy = new MenuItem();
            copy.textProperty().bind(original.textProperty());
            copy.disableProperty().bind(original.disableProperty());
            copy.setOnAction(e -> original.fire());
            picker.getItems().add(copy);
        }
    }

    void localize(ResourceBundle labels) {
        for (Menu menu : bar.getMenus()) menu.setText(labels.getString(menu.getId()));
        commands.forEach((key, item) -> {
            if (!item.textProperty().isBound()) item.setText(labels.getString(key));
        });
    }

    void enable(boolean enabled, String... keys) {
        for (String key : keys) commands.get(key).setDisable(!enabled);
    }
}
