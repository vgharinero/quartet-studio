package vgh.quartet.studio.ui;

import javafx.stage.FileChooser;
import vgh.quartet.studio.model.CompilerMetadata;

import java.io.File;
import java.util.List;
import java.util.ResourceBundle;

final class ProjectFiles {
    private ProjectFiles() {}

    static FileChooser manifest(ResourceBundle labels) {
        var chooser = new FileChooser();
        chooser.setTitle(labels.getString("chooseManifest"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("compiler.json", "compiler.json"));
        return chooser;
    }

    static FileChooser source(ResourceBundle labels, CompilerMetadata compiler, boolean quartetsFirst) {
        var chooser = new FileChooser();
        var ir = new FileChooser.ExtensionFilter(labels.getString("ir") + " (*.quartets)", "*.quartets");
        if (compiler != null) {
            List<String> patterns = compiler.extensions().stream().map(ext -> "*." + ext).toList();
            String caption = compiler.language() + " (" + String.join(", ", patterns) + ")";
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(caption, patterns));
        }
        chooser.getExtensionFilters().addAll(ir, new FileChooser.ExtensionFilter(labels.getString("allFiles"), "*"));
        chooser.setSelectedExtensionFilter(quartetsFirst ? ir : chooser.getExtensionFilters().getFirst());
        return chooser;
    }

    static void startIn(FileChooser chooser, File directory) {
        if (directory != null && directory.isDirectory()) chooser.setInitialDirectory(directory);
    }
}
