"""Run the Calc lexer and write its matches and diagnostics for Studio."""
import argparse
from pathlib import Path

from quartet_studio import Analysis
import lexer


def analyze(source):
    report = Analysis(source)

    def unexpected(offset, character):
        line, column = report.position(offset)
        report.error("lexical", f"Unexpected character {character!r}",
                     line=line, column=column, length=1)

    scanner = lexer.build(unexpected)
    scanner.input(source)
    # PLY stores string rules as strings and function rules in their docstrings.
    read = report.token_reader(scanner, rules={
        "ID": lexer.t_ID,
        "NUMBER": lexer.t_NUMBER.__doc__,
        "ASSIGN": lexer.t_ASSIGN,
        "PLUS": lexer.t_PLUS,
    })
    while read() is not None:
        pass
    return report


if __name__ == "__main__":
    cli = argparse.ArgumentParser()
    cli.add_argument("source", type=Path)
    cli.add_argument("--out", type=Path, required=True)
    args = cli.parse_args()
    result = analyze(args.source.read_text(encoding="utf-8"))
    result.export(args.out)
    raise SystemExit(1 if result.failed else 0)
