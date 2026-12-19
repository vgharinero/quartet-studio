import json
from pathlib import Path
from tempfile import TemporaryDirectory
from types import SimpleNamespace
from unittest import TestCase

from quartet_studio import Analysis, Program, Type


class AnalysisTest(TestCase):
    def setUp(self):
        folder = TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.out = Path(folder.name)

    def read(self, name):
        return json.loads((self.out / (name + ".json")).read_text(encoding="utf-8"))

    def test_lexer_uses_original_width_and_unicode_columns(self):
        a = Analysis("first\n💡 0xFF")
        t = SimpleNamespace(lexpos=8, type="HEX", value=255)
        lexer = SimpleNamespace(token=lambda: t, lexpos=12)
        read = a.token_reader(lexer, styles={"HEX": "number"}, rules={"HEX": "0x[A-F]+"})
        self.assertIs(read(), t)
        a.export(self.out)
        self.assertEqual(self.read("tokens"), [dict(type="HEX", value="255", line=2, col_start=2,
                                                   col_end=6, style="number", rule="0x[A-F]+")])

    def test_empty_lexer_and_silent_parser_differ(self):
        a = Analysis("")
        a.export(self.out)
        self.assertFalse((self.out / "tokens.json").exists())
        a.token_reader(SimpleNamespace(token=lambda: None))()
        a.export(self.out)
        self.assertEqual(self.read("tokens"), [])

    def test_errors_preserve_partial_analysis_and_block_execution(self):
        a = Analysis("a = true;")
        a.error("semantic", "Wrong type", line=1, column=4, length=4)
        a.symbol("a", "int")
        a.export(self.out, program=Program())
        self.assertTrue(a.failed)
        self.assertEqual(self.read("errors")[0]["col_end"], 8)
        self.assertEqual(self.read("tables")["symbols"][0]["type"], "int")
        self.assertFalse((self.out / "quartets.quartets").exists())
        with self.assertRaises(ValueError):
            a.error("syntax", "Outside input", line=1, column=4, length=20)

    def test_semantics_and_executable_share_an_export(self):
        a = Analysis("5")
        a.reduction("expr → NUMBER", 5)
        a.tree({"label": "5"})
        a.record("Point", {"x": "int"})
        a.function("square", {"x": "int"}, "int")
        a.table("AJSON", ["Path", "Value"], [["a.b", 5]])
        p = Program()
        p.variable("x", Type.INT)
        p.print(5, line=1)
        a.export(self.out, program=p)
        self.assertEqual(self.read("reductions"), ["expr → NUMBER ⇒ 5"])
        self.assertEqual(self.read("tree"), {"label": "5"})
        tables = self.read("tables")
        self.assertEqual(tables["custom"][0]["rows"], [["a.b", "5"]])
        self.assertEqual(tables["records"][0]["fields"][0]["name"], "x")
        self.assertEqual(tables["functions"][0]["params"], ["x:int"])
        self.assertEqual(tables["symbols"][0]["name"], "x")
        self.assertEqual(self.read("lines"), [1])
        with self.assertRaises(ValueError):
            a.table("Bad", ["A", "B"], [["one"]])

    def test_generated_quartets_preserve_source_and_statement_maps(self):
        a = Analysis("loop\nprint x")
        a.quartet("LABEL", "@L1", line=1, statement=0)
        a.quartet("PRINT", "x", line=2, statement=3)
        a.quartet("JUMP", "@L1", line=1)
        a.export(self.out, include_empty=["symbols", "records", "functions"])
        self.assertEqual(self.read("tables"), {"symbols": [], "records": [], "functions": []})
        self.assertEqual(self.read("lines"), [1, 2, 1])
        self.assertEqual(self.read("statements"), [0, 3, 1])
        self.assertEqual((self.out / "quartets.quartets").read_text(encoding="utf-8"),
                         "LABEL,@L1,_,_\nPRINT,x,_,_\nJUMP,@L1,_,_\n")

    def test_invalid_quartets_and_conflicting_generators(self):
        a = Analysis("print x")
        for arg in ["", "a,b", " x", "x\ny", "x\ry", 1]:
            with self.subTest(arg=arg), self.assertRaises(ValueError):
                a.quartet("PRINT", arg)
        for mapping in [dict(line=2), dict(line=True), dict(statement=-1), dict(statement=1.5)]:
            with self.subTest(mapping=mapping), self.assertRaises(ValueError):
                a.quartet("PRINT", "x", **mapping)
        a.quartet("PRINT", "x")
        with self.assertRaises(ValueError):
            a.export(self.out, program=Program())
        with self.assertRaises(ValueError):
            a.export(self.out, include_empty=["unknown"])
        a.error("semantic", "Undefined x", line=1, column=6)
        a.export(self.out, include_empty=["reductions"])
        self.assertEqual(self.read("reductions"), [])
        self.assertEqual({p.name for p in self.out.iterdir()}, {"errors.json", "reductions.json"})
