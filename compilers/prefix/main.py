"""A PLY parser lab. No code generation, SDK or interpreter required."""
import argparse
import json
from pathlib import Path

import ply.lex as lex
import ply.yacc as yacc

tokens = ("NUMBER", "PLUS", "TIMES")
t_PLUS = r"\+"
t_TIMES = r"\*"
t_NUMBER = r"[0-9]+"
t_ignore = " \t\r"
reductions = []
errors = []


def t_newline(t):
    r"\n+"
    t.lexer.lineno += len(t.value)


def column(t):
    return t.lexpos - data.rfind("\n", 0, t.lexpos) - 1


def t_error(t):
    errors.append(dict(phase="lexical", line=t.lineno, col=column(t), message=t.value[0]))
    t.lexer.skip(1)


def node(token, children=None):
    start = column(token)
    return dict(label=token.value, line=token.lineno, col_start=start,
                col_end=start + len(token.value), children=children or [])


def p_number(p):
    "expr : NUMBER"
    reductions.append(f"expr → NUMBER ({p[1]})")
    p[0] = (node(p.slice[1]), int(p[1]))


def p_binary(p):
    """expr : PLUS expr expr
            | TIMES expr expr"""
    left, right = p[2][1], p[3][1]
    value = left + right if p[1] == "+" else left * right
    reductions.append(f"expr → {p.slice[1].type} expr expr    {left} {p[1]} {right} ⇒ {value}")
    p[0] = (node(p.slice[1], [p[2][0], p[3][0]]), value)


def p_error(t):
    errors.append(dict(phase="syntax", line=t.lineno if t else lexer.lineno,
                       col=column(t) if t else len(data.rsplit("\n", 1)[-1]), message=t.value if t else "EOF"))


if __name__ == "__main__":
    cli = argparse.ArgumentParser()
    cli.add_argument("source", type=Path)
    cli.add_argument("--out", type=Path, required=True)
    cli.add_argument("--token", action="store_true")
    args = cli.parse_args()
    data = args.source.read_text(encoding="utf-8")
    lexer = lex.lex()
    rules = {"PLUS": t_PLUS, "TIMES": t_TIMES, "NUMBER": t_NUMBER}
    recognized = []

    def next_token():
        t = lexer.token()
        if t:
            start = column(t)
            recognized.append(dict(type=t.type, value=t.value, line=t.lineno,
                                   col_start=start, col_end=start + len(t.value), rule=rules[t.type]))
        return t

    results = {"tokens": recognized}
    if args.token:
        lexer.input(data)
        while next_token() is not None:
            pass
    else:
        parser = yacc.yacc(write_tables=False, debug=False)
        parsed = parser.parse(data, lexer=lexer, tokenfunc=next_token)
        results["reductions"] = reductions
        if parsed and not errors:
            results["tree"] = parsed[0]
    if errors:
        results["errors"] = errors
    args.out.mkdir(exist_ok=True, parents=True)
    for name, value in results.items():
        (args.out / f"{name}.json").write_text(json.dumps(value), encoding="utf-8")
    raise SystemExit(1 if errors else 0)
