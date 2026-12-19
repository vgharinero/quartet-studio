"""Optional reporting helpers for a single compilation. No PLY dependency."""
from __future__ import annotations

import json
from bisect import bisect_right
from pathlib import Path
from typing import TYPE_CHECKING, Any, Callable, Iterable, Literal, Mapping, Sequence, get_args

if TYPE_CHECKING:
    from . import Program

Style = Literal["keyword", "identifier", "number", "string", "operator", "punctuation",
                "comment", "type", "literal"]
Phase = Literal["lexical", "syntax", "semantic"]
Output = Literal["reductions", "symbols", "records", "functions"]


def _write_code(out: Path, rows: Iterable[str], lines: Sequence[int],
                statements: Sequence[int] | None) -> None:
    (out / "quartets.quartets").write_text("".join(row + "\n" for row in rows), encoding="utf-8")
    (out / "lines.json").write_text(json.dumps(lines), encoding="utf-8")
    if statements is not None:
        (out / "statements.json").write_text(json.dumps(statements), encoding="utf-8")


class Analysis:
    """Record the compiler's own decisions and export Studio v1 files."""

    def __init__(self, source: str) -> None:
        self.source = source
        self._starts = [0] + [i + 1 for i, char in enumerate(source) if char == "\n"]
        self._tokens: list[dict[str, Any]] | None = None
        self._errors: list[dict[str, Any]] = []
        self._reductions: list[str] = []
        self._tree: dict[str, Any] | None = None
        self._code: list[tuple[str, int, int]] = []
        self._tables: dict[str, list[dict[str, Any]]] = {}

    def position(self, offset: int) -> tuple[int, int]:
        if not 0 <= offset <= len(self.source):
            raise ValueError(f"Offset {offset} outside source")
        line = bisect_right(self._starts, offset)
        return line, offset - self._starts[line - 1]

    def token(self, t: Any, *, end: int | None = None, style: Style | None = None,
              rule: str | None = None) -> None:
        """Call as the lexer returns a token, before requesting the next one."""
        start = t.lexpos
        if end is None:
            if not hasattr(t, "lexer"):
                raise ValueError("Supply end=lexer.lexpos or use token_reader()")
            end = t.lexer.lexpos
        line, col = self.position(start)
        if not start < end <= len(self.source) or "\n" in self.source[start:end]:
            raise ValueError(f"Expected a non-empty, single-line token at {start}..{end}")
        if self._tokens is None:
            self._tokens = []
        row = dict(type=t.type, value=str(t.value), line=line, col_start=col, col_end=col + end - start)
        if style is not None:
            if style not in get_args(Style):
                raise ValueError(f"Unknown token style {style}")
            row["style"] = style
        if rule is not None:
            row["rule"] = rule
        self._tokens.append(row)

    def token_reader(self, lexer: Any, *, styles: Mapping[str, Style] | None = None,
                     rules: Mapping[str, str] | None = None) -> Callable[[], Any]:
        """Use as parser.parse(..., tokenfunc=reader) or consume directly in a lexer lab."""
        if self._tokens is None:
            self._tokens = []

        def read() -> Any:
            t = lexer.token()
            if t is not None:
                # PLY string rules may not attach t.lexer. Never infer width from a converted value.
                self.token(t, end=lexer.lexpos, style=styles.get(t.type) if styles else None,
                           rule=rules.get(t.type) if rules else None)
            return t
        return read

    def error(self, phase: Phase, message: str, *, line: int, column: int,
              length: int | None = None) -> None:
        if phase not in get_args(Phase):
            raise ValueError(f"Unknown phase {phase}")
        if not 1 <= line <= len(self._starts) or column < 0 or not message.strip():
            raise ValueError("Invalid diagnostic location or message")
        limit = self._starts[line] - 1 if line < len(self._starts) else len(self.source)
        if (length is not None and length < 0) or self._starts[line - 1] + column + (length or 0) > limit:
            raise ValueError("Diagnostic extends past end of line")
        row = dict(phase=phase, message=message, line=line, col=column)
        if length is not None:
            row["col_end"] = column + length
        self._errors.append(row)

    def reduction(self, production: str, value: object | None = None) -> None:
        self._reductions.append(production if value is None else f"{production} ⇒ {value}")

    def tree(self, root: dict[str, Any]) -> None:
        self._tree = root

    def symbol(self, name: str, type: str, *, scope: str = "global", value: object | None = None) -> None:
        row = dict(name=name, type=type, scope=scope)
        if value is not None:
            row["value"] = str(value)
        self._tables.setdefault("symbols", []).append(row)

    def record(self, name: str, fields: Mapping[str, str]) -> None:
        self._tables.setdefault("records", []).append(
            dict(name=name, fields=[dict(name=k, type=v) for k, v in fields.items()]))

    def function(self, name: str, params: Mapping[str, str] | Iterable[tuple[str, str]], returns: str) -> None:
        pairs = params.items() if isinstance(params, Mapping) else params
        self._tables.setdefault("functions", []).append(
            dict(name=name, params=[f"{k}:{v}" for k, v in pairs], returnType=returns))

    def table(self, name: str, columns: Sequence[str], rows: Iterable[Sequence[object]]) -> None:
        data = [[str(x) for x in row] for row in rows]
        if not name.strip() or not columns or any(not c.strip() for c in columns) or any(
                len(row) != len(columns) for row in data):
            raise ValueError("Expected a table name, columns and matching row widths")
        self._tables.setdefault("custom", []).append(dict(name=name, columns=list(columns), rows=data))

    def quartet(self, operation: str, arg1: str = "_", arg2: str = "_", result: str = "_",
                *, line: int = 0, statement: int | None = None) -> None:
        """Record existing IR. Check field encoding and source maps, leaving types to the compiler."""
        fields = operation, arg1, arg2, result
        if any(not isinstance(f, str) or not f or f != f.strip() or any(c in f for c in ",\r\n")
               for f in fields):
            raise ValueError("Expected four nonempty fields without commas, line breaks or padding")
        if type(line) is not int or not 0 <= line <= len(self._starts):
            raise ValueError("Expected a source line or zero for an unmapped instruction")
        # Match Studio’s line-based stepping unless the compiler supplies a group.
        if statement is None:
            statement = line
        if type(statement) is not int or statement < 0:
            raise ValueError("Expected a nonnegative statement ID")
        self._code.append((",".join(fields), line, statement))

    @property
    def failed(self) -> bool:
        return bool(self._errors)

    def export(self, folder: str | Path, *, program: Program | None = None,
               include_empty: Iterable[Output] = ()) -> None:
        """Use a fresh folder. Preserve valid partial results on source errors."""
        if program is not None and self._code:
            raise ValueError("Choose either program= or quartet() for a single export")
        requested = set(include_empty)
        if not requested.issubset(get_args(Output)):
            raise ValueError("Unknown output in include_empty")
        out = Path(folder)
        out.mkdir(parents=True, exist_ok=True)
        tables = dict(self._tables)
        if program is not None and not self.failed:
            program.export(out)
            defaults = json.loads((out / "tables.json").read_text(encoding="utf-8"))
            tables.setdefault("symbols", defaults["symbols"])
        if self._code and not self.failed:
            rows, lines, statements = zip(*self._code)
            _write_code(out, rows, lines, statements)
        for name in sorted(requested - {"reductions"}):
            tables.setdefault(name, [])
        files = {"tokens": self._tokens, "errors": self._errors or None,
                 "reductions": self._reductions if self._reductions or "reductions" in requested else None,
                 "tree": self._tree, "tables": tables or None}
        for name, value in files.items():
            if value is not None:
                (out / f"{name}.json").write_text(json.dumps(value, ensure_ascii=False), encoding="utf-8")
