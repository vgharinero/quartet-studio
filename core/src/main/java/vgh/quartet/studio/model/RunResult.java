package vgh.quartet.studio.model;

import java.util.List;
import vgh.quartet.studio.ir.Quad;

/** The result of a single compilation run. */
public record RunResult(
    String sourceCode,
    List<TokenRecord> tokens,
    TablesRecord tables,
    List<Quad> quads,
    List<ErrorRecord> errors,
    String rawOutput,
    String runId,
    List<String> reductions,
    SyntaxNode tree,
    List<Integer> sourceLines,
    List<Integer> statements,
    boolean tokensProvided
) {
    public record SyntaxNode(String label, List<SyntaxNode> children, Integer line, Integer col_start, Integer col_end) {
        public SyntaxNode(String label, List<SyntaxNode> children) { this(label, children, null, null, null); }
        @Override public String toString() { return label; }
    }
    public record TokenRecord(String type, String value, int line, int col_start, int col_end, String style, String rule) {
        public TokenRecord(String type, String value, int line, int start, int end) {
            this(type, value, line, start, end, null, null);
        }
    }
    public record TablesRecord(List<SymbolRecord> symbols, List<RecordRecord> records, List<FunctionRecord> functions,
                               List<CustomTable> custom) {}
    public record CustomTable(String name, List<String> columns, List<List<String>> rows) {}
    public record SymbolRecord(String name, String type, String scope, String value) {}
    public record RecordRecord(String name, List<FieldRecord> fields) {}
    public record FieldRecord(String name, String type) {}
    public record FunctionRecord(String name, String returnType, List<String> params) {}
    public record ErrorRecord(String phase, int line, int col, String message, Integer col_end) {
        public ErrorRecord(String phase, int line, int col, String message) {
            this(phase, line, col, message, null);
        }
    }
    
    public boolean hasErrors() {
        return errors != null && !errors.isEmpty();
    }
}
