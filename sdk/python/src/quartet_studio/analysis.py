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


class Analysis:
    """Record the compiler's own decisions and export Studio v1 files."""

    def __init__(self, source: str) -> None:
        self.source = source
        self._starts = [0] + [i + 1 for i, char in enumerate(source) if char == "\n"]
        self._tokens: list[dict[str, Any]] | None = None
        self._errors: list[dict[str, Any]] = []
        self._reductions: list[str] = []
        self._tree: dict[str, Any] | None = None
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

    def function(self, name: str, params: Mapping[str, str], returns: str) -> None:
        self._tables.setdefault("functions", []).append(
            dict(name=name, params=[f"{k}:{v}" for k, v in params.items()], returnType=returns))

    def table(self, name: str, columns: Sequence[str], rows: Iterable[Sequence[object]]) -> None:
        data = [[str(x) for x in row] for row in rows]
        if not name.strip() or not columns or any(not c.strip() for c in columns) or any(
                len(row) != len(columns) for row in data):
            raise ValueError("Expected a table name, columns and matching row widths")
        self._tables.setdefault("custom", []).append(dict(name=name, columns=list(columns), rows=data))

    @property
    def failed(self) -> bool:
        return bool(self._errors)

    def export(self, folder: str | Path, *, program: Program | None = None) -> None:
        """Use a fresh folder. Preserve valid partial results on source errors."""
        out = Path(folder)
        out.mkdir(parents=True, exist_ok=True)
        tables = dict(self._tables)
        if program is not None and not self.failed:
            program.export(out)
            defaults = json.loads((out / "tables.json").read_text(encoding="utf-8"))
            tables.setdefault("symbols", defaults["symbols"])
        files = {"tokens": self._tokens, "errors": self._errors or None,
                 "reductions": self._reductions or None, "tree": self._tree, "tables": tables or None}
        for name, value in files.items():
            if value is not None:
                (out / f"{name}.json").write_text(json.dumps(value, ensure_ascii=False), encoding="utf-8")
