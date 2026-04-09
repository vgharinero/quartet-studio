package vgh.quartet.studio.model;

import java.io.File;

/** Represents a loaded compiler plugin. */
public record CompilerMetadata(
    String name,
    String language,
    String version,
    String author,
    String entryPoint,
    File rootDir
) {
    public File getAbsoluteEntryPoint() {
        return new File(rootDir, entryPoint);
    }

    @Override
    public String toString() {
        return name + " (" + language + " " + version + ")";
    }
}
