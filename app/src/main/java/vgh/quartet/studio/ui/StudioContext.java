package vgh.quartet.studio.ui;

import vgh.quartet.studio.model.CompilerMetadata;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Global state for the Quartet Studio application.
 * Manages active compiler, listeners, and app-wide context.
 */
public class StudioContext {

    private CompilerMetadata activeCompiler;
    private final List<Consumer<CompilerMetadata>> compilerListeners = new ArrayList<>();

    public CompilerMetadata getActiveCompiler() {
        return activeCompiler;
    }

    public void setActiveCompiler(CompilerMetadata activeCompiler) {
        this.activeCompiler = activeCompiler;
        for (Consumer<CompilerMetadata> listener : compilerListeners) {
            listener.accept(activeCompiler);
        }
    }

    public void addCompilerListener(Consumer<CompilerMetadata> listener) {
        compilerListeners.add(listener);
    }
}
