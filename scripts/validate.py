"""Check a Quartet Studio project or one saved run without executing the compiler."""
import argparse
import json
import sys
from pathlib import Path

try:
    from jsonschema import Draft202012Validator
except ImportError:
    sys.exit("Install the validator dependency with python -m pip install -r scripts/requirements.txt")

SCHEMAS = Path(__file__).resolve().parents[1] / "shared" / "protocol" / "v1"
REPORTS = ("tokens", "tree", "tables", "errors", "reductions", "lines", "statements")


def read_json(path):
    def unique(pairs):
        result = {}
        for key, item in pairs:
            if key in result:
                raise ValueError(f"duplicate key {key!r}")
            result[key] = item
        return result

    def invalid(value):
        raise ValueError(f"invalid JSON constant {value}")

    try:
        data = json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique, parse_constant=invalid)
    except ValueError as exc:
        raise ValueError(f"{path.name}: {exc}") from exc
    schema = json.loads((SCHEMAS / f"{path.stem}.schema.json").read_text(encoding="utf-8"))
    error = next(Draft202012Validator(schema).iter_errors(data), None)
    if error:
        raise ValueError(f"{path.name} {error.json_path}: {error.message}")
    return data


def project(folder):
    manifest = read_json(folder / "compiler.json")
    entry = Path(manifest.get("entry", manifest.get("entryPoint", "main.py")))
    script = (folder / entry).resolve()
    if entry.is_absolute() or not script.is_relative_to(folder.resolve()) or not script.is_file():
        raise ValueError(f"compiler.json: expected a project file for entry {entry}")
    if (folder / "tests.json").exists():
        for test in read_json(folder / "tests.json"):
            if test.get("lexerOnly") and not manifest.get("supportsLexer"):
                raise ValueError(f"tests.json: {test['name']} needs supportsLexer")
    return manifest


def check_positions(reports, source):
    lines = source.split("\n") if source is not None else None

    def span(where, item, diagnostic=False):
        line = item.get("line", 0)
        start = item.get("col", 0) if diagnostic else item["col_start"]
        end = item.get("col_end", start)
        if end < start or (not diagnostic and end == start):
            raise ValueError(f"{where}: invalid span {start}..{end}")
        if lines is not None and line and (line > len(lines) or end > len(lines[int(line) - 1])):
            raise ValueError(f"{where}: {line}:{end} is outside the source")

    previous = (0, 0)
    for i, token in enumerate(reports.get("tokens", [])):
        span(f"tokens.json[{i}]", token)
        if (token["line"], token["col_start"]) < previous:
            raise ValueError(f"tokens.json[{i}]: overlapping or unordered token")
        previous = token["line"], token["col_end"]
    for i, error in enumerate(reports.get("errors", [])):
        span(f"errors.json[{i}]", error, diagnostic=True)
    if "tree" in reports:
        stack = [(reports["tree"], 0)]
        while stack:
            node, depth = stack.pop()
            if depth > 512:
                raise ValueError("tree.json: deeper than 512 levels")
            if "line" in node:
                span(f"tree.json {node['label']!r}", node)
            stack.extend((child, depth + 1) for child in node.get("children", []))
    if lines is not None and any(n > len(lines) for n in reports.get("lines", [])):
        raise ValueError("lines.json: mapped line is outside the source")


# Structural checks only. Studio validates the operands and runs the instructions.
OPCODES = set("""ADD SUB MUL DIV UPLUS UMINUS GT GTE LT LTE EQ NEQ AND OR NOT
CHAR_TO_INT INT_TO_FLOAT ASSIGN JUMP JUMPT JUMPF NEW GET_FIELD SET_FIELD
PARAM GET_PARAM CALL RET PRINT LABEL""".split())


def check_quartets(path):
    count = 0
    labels, references = set(), set()
    for number, raw in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        if not raw.strip():
            continue
        fields = raw.split(",")
        if len(fields) != 4 or not all(fields) or fields[0] not in OPCODES:
            raise ValueError(f"{path.name}:{number}: expected an opcode and three fields")
        opcode, a, b, _ = fields
        if opcode == "LABEL":
            if a in labels:
                raise ValueError(f"{path.name}:{number}: duplicate label {a}")
            labels.add(a)
        elif opcode in ("JUMP", "CALL"):
            references.add(a)
        elif opcode in ("JUMPF", "JUMPT"):
            references.add(b)
        count += 1
    if references - labels:
        raise ValueError(f"{path.name}: undefined labels {sorted(references - labels)}")
    return count


def validate(folder, manifest=None, source=None, lexer_only=False):
    if not folder.is_dir():
        raise ValueError(f"expected a results directory: {folder}")
    reports = {key: read_json(folder / f"{key}.json") for key in REPORTS if (folder / f"{key}.json").exists()}
    ir = folder / "quartets.quartets"
    if not reports and not ir.exists() and manifest is None:
        raise ValueError("no recognized reports or quartets")
    if lexer_only and manifest is not None and not manifest.get("supportsLexer"):
        raise ValueError("compiler.json: supportsLexer is not enabled")
    if not reports.get("errors"):
        required = ["tokens.json"] if lexer_only else (manifest or {}).get("requiredOutputs", [])
        for name in required:
            if not (folder / name).is_file():
                raise ValueError(f"missing required output {name}")
    check_positions(reports, source)
    for table in reports.get("tables", {}).get("custom", []):
        for i, row in enumerate(table["rows"]):
            if len(row) != len(table["columns"]):
                raise ValueError(f"tables.json: {table['name']} row {i} has the wrong width")
    if "statements" in reports and "lines" not in reports:
        raise ValueError("statements.json requires lines.json")
    count = check_quartets(ir) if ir.exists() else None
    for key in ("lines", "statements"):
        if key in reports and len(reports[key]) != count:
            raise ValueError(f"{key}.json: expected one entry per quartet in quartets.quartets")
    return len(reports.get("errors", []))


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("results", type=Path, nargs="?", help="directory containing one run")
    cli.add_argument("--project", type=Path, help="directory containing compiler.json")
    cli.add_argument("--source", type=Path, help="exact source snapshot for range checks")
    cli.add_argument("--token", action="store_true", help="check a lexer-only run of a full compiler")
    args = cli.parse_args()
    if args.results is None and (not args.project or args.source or args.token):
        cli.error("supply a results directory or use --project alone")
    try:
        manifest = project(args.project) if args.project else None
        if args.results is None:
            print("Valid Quartet Studio v1 project")
        else:
            source = args.source.read_text(encoding="utf-8") if args.source else None
            diagnostics = validate(args.results, manifest, source, args.token)
            print(f"Valid Quartet Studio v1 reports ({diagnostics} source diagnostics)")
    except (ValueError, OSError, RecursionError) as exc:
        cli.exit(1, f"Invalid: {exc}\n")


if __name__ == "__main__":
    main()
