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
    String runId
) {
    public record TokenRecord(String type, String value, int line, int col_start, int col_end) {}
    public record TablesRecord(List<SymbolRecord> symbols, List<RecordRecord> records, List<FunctionRecord> functions) {}
    public record SymbolRecord(String name, String type, String scope) {}
    public record RecordRecord(String name, List<FieldRecord> fields) {}
    public record FieldRecord(String name, String type) {}
    public record FunctionRecord(String name, String returnType, List<String> params) {}
    public record ErrorRecord(String phase, int line, int col, String message) {}
    
    public boolean hasErrors() {
        return errors != null && !errors.isEmpty();
    }
}
