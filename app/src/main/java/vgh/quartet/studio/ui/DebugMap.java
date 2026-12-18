package vgh.quartet.studio.ui;

import java.util.BitSet;
import java.util.List;
import vgh.quartet.studio.model.RunResult;

/** One entry per quartet. Zero marks synthetic control flow between source statements. */
final class DebugMap {
    private final List<Integer> lines;
    private final List<Integer> statements;
    private final BitSet executable = new BitSet();

    DebugMap(List<Integer> lines, List<Integer> statements) {
        this.lines = lines;
        this.statements = statements;
        for (int pc = 0; pc < lines.size(); pc++) {
            if (line(pc) > 0 && group(pc) > 0) executable.set(line(pc));
        }
    }

    List<Integer> lines() { return lines; }
    boolean hasStatements() { return !statements.isEmpty(); }

    static final DebugMap EMPTY = new DebugMap(List.of(), List.of());

    static DebugMap of(RunResult result) {
        return result.sourceCode() == null || result.quads().isEmpty() ? EMPTY
                : new DebugMap(result.sourceLines(), result.statements());
    }

    int line(int pc) { return pc < 0 || pc >= lines.size() ? 0 : lines.get(pc); }

    int group(int pc) {
        if (pc < 0 || pc >= lines.size()) return 0;
        return statements.isEmpty() ? line(pc) : statements.get(pc);
    }

    boolean mapped() { return !executable.isEmpty(); }

    boolean executable(int line) { return line > 0 && executable.get(line); }

    boolean entersLine(int previous, int pc) {
        return line(pc) != 0 && group(pc) != 0
                && (pc != previous + 1 || line(previous) != line(pc) || group(previous) == 0);
    }

    boolean sameStep(int initialGroup, int previous, int next) {
        if (next <= previous || next >= lines.size()) return false;
        return group(next) == 0 || group(next) == initialGroup;
    }
}
