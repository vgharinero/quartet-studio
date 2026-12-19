"""Run as many stages of the Calc compiler as the exercise needs."""
import argparse
from pathlib import Path

from quartet_studio import Analysis
import lexer


def analyze(source, stage):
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
    if stage == "lexer":
        while read() is not None:
            pass
        return report, None

    from grammar import parse
    tree = parse(report, scanner, read)
    if tree is None or report.failed:
        return report, None
    report.tree(tree)
    if stage == "parser":
        return report, None

    from semantics import check
    check(tree, report)
    if stage == "semantics" or report.failed:
        return report, None

    from codegen import generate
    return report, generate(tree)


if __name__ == "__main__":
    cli = argparse.ArgumentParser()
    cli.add_argument("source", type=Path)
    cli.add_argument("--out", type=Path, required=True)
    cli.add_argument("--stage", choices=("lexer", "parser", "semantics", "codegen"), default="lexer")
    args = cli.parse_args()
    result, program = analyze(args.source.read_text(encoding="utf-8"), args.stage)
    result.export(args.out, program=program)
    raise SystemExit(1 if result.failed else 0)
