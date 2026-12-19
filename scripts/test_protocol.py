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
