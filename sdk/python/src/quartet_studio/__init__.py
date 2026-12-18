"""Typed helpers for a scalar subset of the Quartet instruction set."""
from __future__ import annotations

import json
import math
import re
from dataclasses import dataclass
from enum import Enum
from pathlib import Path
from typing import TypeAlias

from .analysis import Analysis as Analysis, Style as Style, Phase as Phase


class Type(Enum):
    INT = "int"
    FLOAT = "float"
    BOOL = "boolean"


@dataclass(frozen=True)
class Ref:
    name: str
    type: Type


Operand: TypeAlias = Ref | int | float | bool


class Program:
    """Collect instructions in memory. Source-language policies stay in the compiler."""

    def __init__(self) -> None:
        self._refs: dict[str, Ref] = {}
        self._rows: list[str] = []
        self._lines: list[int] = []
        self._statements: list[int] = []
        self._statement = 0
        self._temps = 0
        self._labels: set[str] = set()
        self._defined: set[str] = set()
        self._targets: set[str] = set()

    def _declare(self, name: str, kind: Type) -> Ref:
        if not isinstance(kind, Type):
            raise TypeError("Expected a Quartet Type")
        if name in self._refs:
            raise ValueError(f"Duplicate reference {name}")
        ref = Ref(name, kind)
        self._refs[name] = ref
        return ref

    def variable(self, name: str, kind: Type) -> Ref:
        if not re.fullmatch(r"[A-Za-z_][A-Za-z_0-9]*", name) or name in {
            "_", "true", "false", "NaN", "Infinity"
        }:
            raise ValueError(f"Invalid variable name {name}")
        return self._declare(name, kind)

    def temp(self, kind: Type) -> Ref:
        self._temps += 1
        return self._declare(f"@T{self._temps}", kind)

    def label(self) -> str:
        name = f"@L{len(self._labels) + 1}"
        self._labels.add(name)
        return name

    def _operand(self, value: Operand) -> tuple[str, Type]:
        if isinstance(value, Ref) and self._refs.get(value.name) is value:
            return value.name, value.type
        if isinstance(value, bool):
            return str(value).lower(), Type.BOOL
        if isinstance(value, int) and -(2**31) <= value < 2**31:
            return str(value), Type.INT
        if isinstance(value, float) and math.isfinite(value):
            return repr(value), Type.FLOAT
        raise TypeError(f"Invalid operand or foreign reference: {value!r}")

    def statement(self) -> None:
        """Start a source statement. Call before each statement, including the first."""
        self._statement += 1

    def _write(self, op: str, a: str, b: str, dest: str, line: int) -> None:
        if type(line) is not int or line < 0:
            raise ValueError("Expected a positive source line or zero for unmapped instructions")
        self._rows.append(",".join((op, a, b, dest)))
        self._lines.append(line)
        self._statements.append(self._statement)

    def binary(self, op: str, left: Operand, right: Operand, dest: Ref, *, line: int = 0) -> None:
        a, first = self._operand(left)
        b, second = self._operand(right)
        if not isinstance(dest, Ref):
            raise TypeError("Expected a destination reference")
        target, kind = self._operand(dest)
        if op in {"AND", "OR"}:
            valid = first == second == kind == Type.BOOL
        elif op in {"ADD", "SUB", "MUL", "DIV", "EQ", "NEQ", "GT", "LT", "GTE", "LTE"}:
            numeric = Type.FLOAT if Type.FLOAT in (first, second) else Type.INT
            result = numeric if op in {"ADD", "SUB", "MUL", "DIV"} else Type.BOOL
            valid = Type.BOOL not in (first, second) and kind == result
        else:
            raise ValueError(f"Unknown binary operation {op}")
        if not valid:
            raise TypeError(f"{op}: {first.value}, {second.value} → {kind.value} (line {line})")
        self._write(op, a, b, target, line)

    def add(self, left: Operand, right: Operand, dest: Ref, *, line: int = 0) -> None:
        self.binary("ADD", left, right, dest, line=line)

    def assign(self, value: Operand, dest: Ref, *, line: int = 0) -> None:
        a, first = self._operand(value)
        if not isinstance(dest, Ref) or dest.name.startswith("@"):
            raise TypeError("ASSIGN requires a user variable")
        target, kind = self._operand(dest)
        if first != kind:
            raise TypeError(f"ASSIGN: {first.value} → {kind.value} (line {line})")
        self._write("ASSIGN", a, "_", target, line)

    def print(self, value: Operand, *, line: int = 0) -> None:
        self._write("PRINT", self._operand(value)[0], "_", "_", line)

    def mark(self, label: str, *, line: int = 0) -> None:
        if label not in self._labels or label in self._defined:
            raise ValueError(f"Unknown or duplicate label {label}")
        self._write("LABEL", label, "_", "_", line)
        self._defined.add(label)

    def jump(self, label: str, *, if_false: Operand | None = None, line: int = 0) -> None:
        if label not in self._labels:
            raise ValueError(f"Unknown label {label}")
        if if_false is None:
            self._write("JUMP", label, "_", "_", line)
        else:
            value, kind = self._operand(if_false)
            if kind != Type.BOOL:
                raise TypeError("JUMPF requires a boolean")
            self._write("JUMPF", value, label, "_", line)
        self._targets.add(label)

    def export(self, folder: str | Path) -> None:
        missing = self._targets - self._defined
        if missing:
            raise ValueError(f"Undefined labels: {sorted(missing)}")
        out = Path(folder)
        out.mkdir(parents=True, exist_ok=True)
        symbols = [dict(name=r.name, type=r.type.value, scope="global")
                   for r in self._refs.values() if not r.name.startswith("@")]
        (out / "tables.json").write_text(json.dumps({"symbols": symbols}), encoding="utf-8")
        if self._statement:
            (out / "statements.json").write_text(json.dumps(self._statements), encoding="utf-8")
        (out / "lines.json").write_text(json.dumps(self._lines), encoding="utf-8")
        (out / "quartets.quartets").write_text(
            "".join(row + "\n" for row in self._rows), encoding="utf-8")
