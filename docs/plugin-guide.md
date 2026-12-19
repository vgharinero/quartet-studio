# Connect a compiler

[English](plugin-guide.md) · [Español](plugin-guide.es.md) · [Home](../README.md)

Studio accepts UTF-8 files. The compiler can be written in any language. With **Import results**, select one output file to read its folder’s results without running code. **Open project** lets you run one trusted compiler against the current editor contents.

## Set up a first lab

1. Copy [First lexer](../compilers/first-lexer/) into a course project. In your Python environment, run `python -m pip install ply==3.11 ./sdk/python` from the repository root. Select that interpreter in Studio. The packaged examples already include the SDK.
2. Give students [lexer.py](../compilers/first-lexer/lexer.py) to edit in their IDE. Keep the [adapter](../compilers/first-lexer/main.py) unchanged for the first exercise. It consumes PLY tokens, records their original spans and reports errors through `Analysis`.
3. Open your copy of `compiler.json` in Studio. Try `score2 = 007`. Change `t_ID` to `r"[a-zA-Z_]+"` in the IDE, save and press **F7** in Studio. The identifier now splits into `score` and `2`. **Project → Run tests** shows which expectation changed.
4. Add reports as the course progresses. Students supply grammar reductions, tree nodes and semantic actions explicitly. Studio cannot infer them from Python source. Choose the files each assignment must produce with `requiredOutputs`.

For other toolchains, provide a local executable that accepts the same arguments and writes the files below. You can also collect reports for review without running student code. Treat local compiler projects as trusted programs with full user permissions.

## Follow one language through the course

The packaged Calc stage picker passes `--stage lexer`, `parser`, `semantics` or `codegen` to [main.py](../compilers/first-lexer/main.py). For a local copy, change `default="lexer"` in the argument parser to the stage you want to teach. Adjust the lexer tests as you add new expectations. [Check a saved run](../shared/protocol/README.md) without running the compiler, or use the [JavaScript example](../compilers/words-js/) to teach the file protocol independently of PLY.

## Project folder

Place `compiler.json` beside your entry point. Only `name` and `language` are required. The default entry point is `main.py`. The optional keyword list is a fallback for recognized tokens.

```json
{
  "name": "My language",
  "language": "Calc",
  "protocolVersion": 1,
  "entry": "main.py",
  "guide": {
    "en": "Compile score2. Which rule matched the digit?",
    "es": "Compila score2. ¿Qué regla reconoció el dígito?"
  },
  "requiredOutputs": ["tokens.json"],
  "tokenStyles": {"ID": "identifier", "NUM": "number"},
  "extensions": ["calc", "clc"],
  "keywords": ["let", "print"]
}
```

Use the optional `guide` field for a short exercise. Press **F1** or click the book beside the filename to read it in **Help → Exercise guide**. It uses the interface language and falls back to English. **Project files** shows current files on disk. **Last run** shows the working directory, argument list, exit status, saved source and output files from the last compile, even if the compiler reported an error.

Choose **Open compiler.json…** and select that file inside your project. The optional `extensions` list filters the Open source and Save as dialogs. The first extension determines the name of the copy sent to the compiler (`source.calc`) and the sample Studio opens when present (`example.calc`). If omitted, Studio uses the lowercase `language` with special characters replaced by underscores.

Studio runs the entry point from the project directory with three arguments. The first is the absolute path to a source file, followed by `--out` and an absolute output directory. For example, to run the parser lab manually from the repository root, use a fresh output directory.

```sh
python3 compilers/prefix/main.py compilers/prefix/example.prefix --out output
```

For Python, Studio checks **Settings → Compiler**, then `QUARTET_PYTHON`, then the compiler folder's `.venv`, then `python3` on Unix or `python` on Windows. Set `QUARTET_PYTHON` to an executable path without flags. Other entry points must be directly executable inside the project. Studio does not invoke a shell. Compilation has a configurable timeout of 10 seconds by default.

## Output files

Write only the files your lab needs. Compiler stdout and stderr appear in the compiler log. Exit with zero on success. A nonzero exit, reported errors or malformed instructions block execution. Use one fresh directory per run to avoid combining results.

| File | Contents and example |
| --- | --- |
| `tokens.json` | `[{"type":"ID","value":"x","line":1,"col_start":0,"col_end":1}]` |
| `tree.json` | `{"label":"expr","children":[{"label":"x","line":1,"col_start":0,"col_end":1}]}` |
| `reductions.json` | `["expr → ID"]` in reduction order |
| `tables.json` | `{"symbols":[{"name":"x","type":"int","scope":"global"}]}` |
| `errors.json` | `[{"phase":"syntax","line":1,"col":4,"message":"Expected a value"}]` |
| `quartets.quartets` | [Executable instructions](../shared/quartet-format.md), one per line |
| `lines.json` | `[1,1,2]` maps three instructions to source lines. Zero means unmapped. |
| `statements.json` | Optional. `[1,1,2]` groups two quartets from the first statement and one from the next. Requires `lines.json`. |
| `console.txt` | Compiler log for manual imports. Studio captures this automatically for local projects. |

Each tree node can include all three token coordinates. Lines start at 1 and columns at 0, with an exclusive end. For statement stepping, assign each source statement its own positive ID and write one entry per quartet. Reserve 0 for synthetic control flow. Without this file, **F8** groups by source line. Without either map, students can still use **F10**. Imported results have no source snapshot, so Studio disables editor links.

Lines start at 1, columns at 0, and the end column is exclusive. Count columns in Unicode code points, as in Python. After compiling, select a token to highlight its exact range or a diagnostic to select its reported range. Imported results have no guaranteed connection to the open document. Use `lexical`, `syntax` or `semantic` for localized phase names. The message itself belongs to your compiler.

Tables can also include `"records":[{"name":"Point","fields":[{"name":"x","type":"int"}]}]` and `"functions":[{"name":"abs","returnType":"int","params":["x:int"]}]`.

## Adapting a course

Keep the files required for assessment. A small adapter can write Studio files into the output directory alongside them. You can also open any standalone `.quartets` file directly. Compare the [prefix parser](../compilers/prefix/main.py), [Lava exporter](../compilers/lava/main.py) and [optional Python library](../sdk/python/README.md).

## Version 1 and teaching labs

Omitting `protocolVersion` keeps existing projects working. Studio rejects unsupported versions. List the files a successful compile guarantees in `requiredOutputs`. Omit it for a parser that can succeed silently. An empty `tokens.json` array means the lexer recognized zero tokens. A missing required file indicates an integration failure. A failed analysis may still return tokens and diagnostics. Studio never executes those instructions.

To run the Python examples from source, install `python -m pip install quartet-studio==0.1.1 ply==3.11` in the selected environment. Prefix reports reductions and a syntax tree through `Analysis`. Lava uses `Analysis.quartet` to export its existing instructions and debugger mappings. Omit `--out` to generate Lava’s original coursework files without the SDK.

Set `"supportsLexer": true` only if the compiler accepts an additional `--token` flag and produces `tokens.json` on successful lexer-only runs. The examples in [Prefix](../compilers/prefix/main.py) and [Lava](../compilers/lava/main.py) show this option. [First lexer](../compilers/first-lexer/main.py) defaults to lexical analysis. Its optional `--stage` flag is specific to Calc. The separate [Regex Playground](../playgrounds/regex/main.py) builds PLY string rules from a `.mini` worksheet. It ignores spaces, tabs and line endings. Use single-line matches there.

Return tokens in source order without overlaps. Each token may include a `rule` string for inspection and a `style`. Studio uses the token's style first, then `tokenStyles` by type, then the keyword list and finally a color based on the token type. Supported styles are `keyword`, `identifier`, `number`, `string`, `operator`, `punctuation`, `comment`, `type` and `literal`. The rule text is for display. Only the student's lexer matches the input. Ignored text is uncolored. Include the original token range even when its value changes, as with `0xFF` becoming `255`.

Diagnostics accept an optional exclusive `col_end`. Without one, Studio selects the containing token or a single character. At the end of a line, the gutter marks the location. Use line zero for a diagnostic with no source position. A syntax error with successful recovery can coexist with subsequent errors. For course-specific results, add `"custom": [{"name":"AJSON","columns":["Path","Value"],"rows":[["a.b","5"]]}]` inside `tables.json`. Each symbol can also include a string `value`.

## Test cases

Place [tests.json](../compilers/lava/tests.json) beside the manifest and reopen the project. Each case has a name and source. The default expectation is successful analysis. Optional `errors` lists the expected diagnostic phases in order. Use `tokenTypes` for the token sequence, `reductions` for the exact trace, `lexerOnly` for a lexer-only run and `output` for the interpreter's exact output including line endings. Tests use their saved input, run the trusted compiler afresh, and leave the editor unchanged. The first mismatch shows expected ≠ actual.
