package vgh.quartet.studio.ui;

import javafx.css.PseudoClass;
import javafx.scene.control.*;
import javafx.scene.input.KeyCombination;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.*;

/** Menu bar and project picker share the same commands and availability. */
final class StudioMenus {
    private final Map<String, MenuItem> commands = new LinkedHashMap<>();
    private static final PseudoClass COMPACT = PseudoClass.getPseudoClass("compact");
    private final MenuBar bar;
    private final List<Menu> sections = new ArrayList<>();
    private final Menu mainMenu = new Menu("", new FontIcon("fas-bars"));

    StudioMenus(MenuBar bar) { this.bar = bar; }

    Menu add(String key) {
        var menu = new Menu();
        menu.setId(key);
        sections.add(menu);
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

    /** Reuse the same commands, keyboard shortcuts and check states at both widths. */
    void compact(boolean compact) {
        if (bar.isUseSystemMenuBar() || compact == bar.getMenus().contains(mainMenu)) return;
        bar.getMenus().forEach(Menu::hide);
        bar.getMenus().clear();
        if (compact) {
            mainMenu.getItems().setAll(sections);
            bar.getMenus().add(mainMenu);
        } else {
            mainMenu.getItems().clear();
            bar.getMenus().setAll(sections);
        }
        bar.pseudoClassStateChanged(COMPACT, compact);
    }

    void localize(ResourceBundle labels) {
        mainMenu.setText(labels.getString("mainMenu"));
        for (Menu menu : sections) menu.setText(labels.getString(menu.getId()));
        commands.forEach((key, item) -> {
            if (!item.textProperty().isBound()) item.setText(labels.getString(key));
        });
    }

    void enable(boolean enabled, String... keys) {
        for (String key : keys) commands.get(key).setDisable(!enabled);
    }
}
