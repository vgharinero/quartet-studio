# Check a compiler integration

**English** · [Español](README.es.md) · [File protocol](../../docs/plugin-guide.md) · [JSON Schemas v1](v1/)

Use [the standalone validator](../../scripts/validate.py) to check the project definition or one saved run. It reads files locally. It never imports the compiler, launches it or executes student instructions. Only this tool needs `jsonschema`. The SDK has no runtime dependencies.

From the repository root, install the validator in a Python 3.10+ environment and check a manifest and its saved test definitions.

```sh
python -m pip install -r scripts/requirements.txt
python scripts/validate.py --project compilers/first-lexer
```

To generate a fresh example, the **first** command below runs the trusted Calc compiler and needs PLY and the [SDK](../../sdk/python/). The **second** command validates the saved files. For student submissions, use just the second command with the appropriate paths.

```sh
python compilers/first-lexer/main.py compilers/first-lexer/example.calc --stage codegen --out calc-run
python scripts/validate.py calc-run --project compilers/first-lexer --source compilers/first-lexer/example.calc
```

- Use a fresh output folder for each run. For an existing Studio run, use its history directory and `source.calc` snapshot. You can omit `--project` to check only the reports, or `--source` if you have no matching snapshot.
- For a full compiler's lexer-only run, pass `--token`. A successful run must supply `tokens.json` even if it is an empty array.
- Exit **0** means the files are valid, including reports that describe errors in the student's program. Exit **1** identifies a malformed file or inconsistency. Exit **2** means incorrect command usage.
- Checks cover JSON structure, required files, source spans, token ordering, table widths, instruction names, field counts, labels and source maps. Studio checks operand kinds and runtime behavior. Passing validation says nothing about whether the compiler implemented the intended language correctly.

For an example without PLY, use the [JavaScript lexer](../../compilers/words-js/). Run `python scripts/test_protocol.py -v` to test the validator and generate reports from the repository examples. Those tests execute the example compilers.
