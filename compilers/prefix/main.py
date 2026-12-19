"""A PLY parser lab. Report reductions and a syntax tree without generating code."""
import argparse
from pathlib import Path

import ply.lex as lex
import ply.yacc as yacc
from quartet_studio import Analysis

tokens = ("NUMBER", "PLUS", "TIMES")
t_PLUS = r"\+"
t_TIMES = r"\*"
t_NUMBER = r"[0-9]+"
t_ignore = " \t\r"


def t_newline(t):
    r"\n+"
    t.lexer.lineno += len(t.value)


def t_error(t):
    line, column = report.position(t.lexpos)
    char = t.value[0]
    report.error("lexical", repr(char) if char.isspace() else char, line=line, column=column)
    t.lexer.skip(1)


def node(token, children=None):
    line, start = report.position(token.lexpos)
    return dict(label=token.value, line=line, col_start=start,
                col_end=start + len(token.value), children=children or [])


def p_number(p):
    "expr : NUMBER"
    report.reduction(f"expr → NUMBER ({p[1]})")
    p[0] = (node(p.slice[1]), int(p[1]))


def p_binary(p):
    """expr : PLUS expr expr
            | TIMES expr expr"""
    left, right = p[2][1], p[3][1]
    value = left + right if p[1] == "+" else left * right
    report.reduction(f"expr → {p.slice[1].type} expr expr    {left} {p[1]} {right}", value)
    p[0] = (node(p.slice[1], [p[2][0], p[3][0]]), value)


def p_error(t):
    line, column = report.position(t.lexpos if t else len(report.source))
    report.error("syntax", t.value if t else "EOF", line=line, column=column)


if __name__ == "__main__":
    cli = argparse.ArgumentParser()
    cli.add_argument("source", type=Path)
    cli.add_argument("--out", type=Path, required=True)
    cli.add_argument("--token", action="store_true")
    args = cli.parse_args()
    data = args.source.read_text(encoding="utf-8")
    lexer = lex.lex()
    rules = {"PLUS": t_PLUS, "TIMES": t_TIMES, "NUMBER": t_NUMBER}
    report = Analysis(data)
    read = report.token_reader(lexer, rules=rules)
    if args.token:
        lexer.input(data)
        while read() is not None:
            pass
        report.export(args.out)
    else:
        parser = yacc.yacc(write_tables=False, debug=False)
        parsed = parser.parse(data, lexer=lexer, tokenfunc=read)
        if parsed and not report.failed:
            report.tree(parsed[0])
        report.export(args.out, include_empty=["reductions"])
    raise SystemExit(1 if report.failed else 0)
