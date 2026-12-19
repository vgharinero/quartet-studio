"""A PLY lab. Rules above --- are regular expressions, never Python code."""
import argparse
import re
from pathlib import Path
from types import SimpleNamespace

import ply.lex as lex
from quartet_studio import Analysis


def analyze(source):
    report = Analysis(source)
    rules = {}
    offset = 0

    def issue(line, col, message):
        report.error("lexical", message, line=line, column=col)

    for line, raw in enumerate(source.splitlines(keepends=True), 1):
        offset += len(raw)
        if raw.strip() == "---":
            break
        if not raw.strip():
            continue
        name, sep, pattern = raw.strip().partition("=")
        name, pattern = name.strip(), pattern.strip()
        if not sep or not re.fullmatch("[A-Z][A-Z0-9_]*", name) or name in rules:
            issue(line, 0, "Expected a unique TOKEN = pattern")
            continue
        col = raw.find(pattern, raw.index("=") + 1)
        try:
            regex = re.compile(f"(?P<t_{name}>{pattern})", re.VERBOSE)
            if regex.match(""):
                issue(line, col, "A token cannot match empty text")
            else:
                rules[name] = pattern
        except re.error as exc:
            issue(line, col, exc.msg)
    else:
        issue(1, 0, "Separate rules and input with ---")
    if report.failed:
        return report
    if not rules:
        issue(1, 0, "Add a TOKEN = pattern above ---")
        return report

    def t_error(t):
        row, column = report.position(t.lexpos)
        report.error("lexical", f"Unexpected character {t.value[0]!r}", line=row, column=column, length=1)
        t.lexer.skip(1)

    module = SimpleNamespace(__file__=__file__, tokens=tuple(rules), t_ignore=" \t\r\n", t_error=t_error,
                             **{"t_" + name: pattern for name, pattern in rules.items()})
    try:
        lexer = lex.lex(module=module)
    except (SyntaxError, re.error) as exc:
        issue(1, 0, str(exc))
        return report
    lexer.input(source)
    lexer.skip(offset)
    read = report.token_reader(lexer, rules=rules)
    try:
        while read() is not None:
            pass
    except ValueError as exc:
        line, _ = report.position(lexer.lexpos)
        issue(line, 0, str(exc))
    return report


if __name__ == "__main__":
    cli = argparse.ArgumentParser()
    cli.add_argument("source", type=Path)
    cli.add_argument("--out", type=Path, required=True)
    args = cli.parse_args()
    result = analyze(args.source.read_text(encoding="utf-8"))
    result.export(args.out)
    raise SystemExit(1 if result.failed else 0)
