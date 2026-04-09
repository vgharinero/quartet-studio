# Quartet Studio — Compiler Plugin Guide

This document defines the contract between Quartet Studio and any compiler implementation. Quartet Studio is language-agnostic; it supports any compiler that follows this filesystem and subprocess-based agreement.

---

## Directory Structure

A compiler is a folder containing an entry point script (e.g. `main.py`) and a metadata file.

```
my-compiler/
├── compiler.json    ← Metadata file (Required)
├── main.py          ← Entry point (Default)
├── lexer.py
├── parser.py
└── ...
```

### compiler.json

The studio reads this file to discover and load the compiler.

```json
{
  "name": "Lava 2025",
  "language": "Lava",
  "version": "1.0.0",
  "author": "Your Name",
  "entry": "main.py"
}
```

---

## Subprocess Interface

The studio invokes the compiler via a subprocess:

```bash
python <entry_point> <source_file> --out <output_dir>
```

- `<source_file>`: Path to the source code file to be compiled.
- `<output_dir>`: Path to a temporary folder where the compiler **must** write its output files.

---

## Output Contract (The JSON Spec)

The compiler must write the following files to the `<output_dir>`. All JSON files are optional; the studio will gracefully omit panels for missing files.

### 1. `tokens.json`
Array of token objects for the Lexical view.

```json
[
  {
    "type": "INT",
    "value": "int",
    "line": 1,
    "col_start": 0,
    "col_end": 3
  },
  ...
]
```

### 2. `tables.json`
A dictionary containing the symbol tables and type definitions.

```json
{
  "symbols": [
    { "name": "counter", "type": "int", "scope": "0" },
    ...
  ],
  "records": [
    { "name": "Point", "fields": [ { "name": "x", "type": "int" }, { "name": "y", "type": "int" } ] }
  ],
  "functions": [
    { "name": "main", "returnType": "void", "params": [] }
  ]
}
```

### 3. `quartets.quartets`
The generated intermediate code in CSV format. Each line represents one Quad.

```csv
ASSIGN,5,_,counter
LT,counter,10,@T1
...
```

### 4. `errors.json`
A list of compilation errors. If this file is present and not empty, the studio will highlight the errors in the editor.

```json
[
  {
    "phase": "Syntactic",
    "line": 4,
    "col": 12,
    "message": "Unexpected ';' after while condition"
  }
]
```

---

## Recommended Template (Python + PLY)

If you are using Python and PLY, your `main.py` should look like this:

```python
import sys
import os
import json
import argparse

def compile(source_path, out_dir):
    with open(source_path, 'r') as f:
        code = f.read()
    
    # 1. Run Lexer -> tokens.json
    # 2. Run Parser -> tables.json
    # 3. Generate Code -> quartets.quartets
    # 4. Catch errors -> errors.json

    # Example: Writing blank files to fulfill the contract
    os.makedirs(out_dir, exist_ok=True)
    with open(os.path.join(out_dir, 'tokens.json'), 'w') as f:
        json.dump([], f)
    with open(os.path.join(out_dir, 'tables.json'), 'w') as f:
        json.dump({"symbols": [], "records": [], "functions": []}, f)
    with open(os.path.join(out_dir, 'quartets.quartets'), 'w') as f:
        f.write("")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("source")
    parser.add_argument("--out", required=True)
    args = parser.parse_args()
    compile(args.source, args.out)
```
