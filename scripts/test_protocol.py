"""The validator checks data. Only these integration tests launch the repository's own examples."""
import json
from pathlib import Path
import shutil
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest

from validate import Draft202012Validator, SCHEMAS, project, validate

ROOT = Path(__file__).resolve().parents[1]


class ProtocolTests(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.folder = Path(temp.name)

    def write(self, name, obj):
        (self.folder / name).write_text(json.dumps(obj), encoding="utf-8")

    def test_schemas(self):
        for path in SCHEMAS.glob("*.schema.json"):
            with self.subTest(schema=path.name):
                Draft202012Validator.check_schema(json.loads(path.read_text(encoding="utf-8")))

    def test_examples(self):
        for folder in [*sorted((ROOT / "compilers").glob("*/compiler.json")), ROOT / "playgrounds/regex/compiler.json"]:
            with self.subTest(project=folder.parent.name):
                root = folder.parent
                manifest = project(root)
                source = root / ("example." + manifest["extensions"][0])
                entry = root / manifest.get("entry", "main.py")
                executable = shutil.which("node") if entry.suffix == ".mjs" else sys.executable
                if not executable:
                    self.skipTest("Node is needed for the JavaScript example")
                output = self.folder / root.name
                args = [executable, str(entry), str(source), "--out", str(output)]
                if root.name == "first-lexer":
                    args.extend(["--stage", "codegen"])
                subprocess.run(args, check=True, cwd=root, timeout=15)
                self.assertEqual(validate(output, manifest, source.read_text(encoding="utf-8")), 0)

    def run_example(self, name, source, *args, status=0):
        root = ROOT / "compilers" / name
        src = self.folder / f"source.{name}"
        src.write_text(source, encoding="utf-8")
        out = self.folder / "out"
        result = subprocess.run([sys.executable, str(root / "main.py"), str(src), "--out", str(out), *args],
                                cwd=root, timeout=15)
        self.assertEqual(result.returncode, status)
        self.assertEqual(validate(out, None if "--token" in args else project(root), source), status)
        return {f.stem: json.loads(f.read_text(encoding="utf-8")) if f.suffix == ".json"
                else f.read_text(encoding="utf-8") for f in out.iterdir()}

    def test_prefix_missing_operand_preserves_partial_results(self):
        data = self.run_example("prefix", "+ 2\n", status=1)
        self.assertEqual(data["reductions"], ["expr → NUMBER (2)"])
        self.assertEqual(data["errors"], [dict(phase="syntax", message="EOF", line=2, col=0)])
        self.assertNotIn("tree", data)

    def test_lava_lexer_preserves_converted_token_width(self):
        data = self.run_example("lava", "/* a\nb */ int x = 0xFF;", "--token")
        self.assertEqual(set(data), {"tokens"})
        keyword, _, _, number, _ = data["tokens"]
        self.assertIn("a-zA-Z", keyword["rule"])
        self.assertEqual((number["value"], number["line"], number["col_start"], number["col_end"]),
                         ("255", 2, 13, 17))

    def test_lava_declarations_are_analysis_only(self):
        data = self.run_example("lava", "record Point(int x, float y); int answer() { return 42; }")
        self.assertEqual(set(data), {"tokens", "tables"})
        self.assertEqual(data["tables"]["functions"], [dict(name="answer", params=[], returnType="int")])
        self.assertEqual(data["tables"]["records"][0]["fields"][1], dict(name="y", type="float"))

    def test_lava_comma_is_one_operand(self):
        data = self.run_example("lava", "char c = ',';\nprint(c);")
        self.assertEqual(data["quartets"], "ASSIGN,'\\u002c',_,c\nPRINT,c,_,_\n")
        self.assertEqual(data["lines"], [1, 2])
        self.assertEqual(data["statements"], [1, 2])

    def test_missing_and_empty_are_distinct(self):
        with self.assertRaisesRegex(ValueError, "tokens.json"):
            validate(self.folder, {"requiredOutputs": ["tokens.json"]})
        self.write("tokens.json", [])
        self.assertEqual(validate(self.folder, {"requiredOutputs": ["tokens.json"]}), 0)
        self.write("tokens.json", [{"type": "ID", "value": "a"}])
        with self.assertRaisesRegex(ValueError, r"tokens.json.*\[0\]"):
            validate(self.folder)

    def test_valid_diagnostic_is_not_a_protocol_error(self):
        self.write("errors.json", [{"phase": "lexical", "message": "Unexpected", "line": 1, "col": 0, "col_end": 1}])
        self.assertEqual(validate(self.folder, {"requiredOutputs": ["tokens.json"]}, "@"), 1)
        with self.assertRaisesRegex(ValueError, "outside"):
            validate(self.folder, source="")

    def test_unicode_bounds_and_overlaps(self):
        token = dict(type="ID", value="x", line=1, col_start=1, col_end=2)
        self.write("tokens.json", [token])
        validate(self.folder, source="🌍x")
        with self.assertRaisesRegex(ValueError, "outside"):
            validate(self.folder, source="🌍")
        self.write("tokens.json", [token, token])
        with self.assertRaisesRegex(ValueError, "overlapping"):
            validate(self.folder)

    def test_mapping_and_instruction_errors(self):
        ir = self.folder / "quartets.quartets"
        self.write("statements.json", [1])
        with self.assertRaisesRegex(ValueError, "requires"):
            validate(self.folder)
        self.write("lines.json", [1])
        ir.write_text("PRINT,1,_,_\nPRINT,2,_,_\n", encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "per quartet"):
            validate(self.folder)
        ir.write_text("JUMP,@L1,_,_\n", encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "undefined"):
            validate(self.folder)

    def test_project_does_not_run_code(self):
        self.write("compiler.json", {"name": "Test", "language": "Demo"})
        (self.folder / "main.py").write_text("raise AssertionError()", encoding="utf-8")
        project(self.folder)
        self.write("compiler.json", {"name": "Test", "language": "Demo", "protocolVersion": 2})
        with self.assertRaisesRegex(ValueError, "protocolVersion"):
            project(self.folder)


if __name__ == "__main__":
    unittest.main()
