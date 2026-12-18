import json
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase

from quartet_studio import Program, Type


class ProgramTest(TestCase):
    def test_files(self):
        program = Program()
        x = program.variable("x", Type.INT)
        total = program.temp(Type.INT)
        program.add(2, 3, total, line=1)
        program.assign(total, x, line=1)
        program.print(x, line=2)
        with TemporaryDirectory() as tmp:
            program.export(tmp)
            out = Path(tmp)
            self.assertEqual((out / "quartets.quartets").read_text().splitlines(), [
                "ADD,2,3,@T1", "ASSIGN,@T1,_,x", "PRINT,x,_,_"])
            self.assertEqual(json.loads((out / "lines.json").read_text()), [1, 1, 2])
            self.assertEqual(json.loads((out / "tables.json").read_text())["symbols"][0]["name"], "x")

    def test_optional_statements(self):
        program = Program()
        x = program.variable("x", Type.INT)
        with TemporaryDirectory() as tmp:
            p = Path(tmp) / "statements.json"
            program.export(tmp)
            self.assertFalse(p.exists())
            program.statement()
            program.add(1, 2, x, line=1)
            program.assign(3, x, line=1)
            program.statement()
            program.print(x, line=1)
            program.export(tmp)
            self.assertEqual(json.loads(p.read_text()), [1, 1, 2])

    def test_type_checks(self):
        program = Program()
        x = program.variable("x", Type.INT)
        with self.assertRaises(TypeError):
            program.add(5, True, x)
        with self.assertRaises(TypeError):
            program.assign(2.5, x)
        with self.assertRaises(TypeError):
            program.print(Program().temp(Type.INT))
        with self.assertRaises(ValueError):
            program.variable("true", Type.BOOL)

    def test_label_checks(self):
        program = Program()
        end = program.label()
        program.jump(end, if_false=False)
        with TemporaryDirectory() as tmp:
            with self.assertRaises(ValueError):
                program.export(tmp)
            program.mark(end)
            program.export(tmp)
            with self.assertRaises(ValueError):
                program.mark(end)
