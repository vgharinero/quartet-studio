"""A PLY lexer for Calc. Change these rules and run the lexer again."""
import ply.lex as lex

tokens = ("ID", "NUMBER", "ASSIGN", "PLUS")

t_ID = r"[a-zA-Z_][a-zA-Z_0-9]*"
t_ASSIGN = r"="
t_PLUS = r"\+"
t_ignore = " \t\r\n"


def t_NUMBER(t):
    r"[0-9]+"
    t.value = int(t.value)
    return t


def t_error(t):
    t.lexer.on_error(t.lexpos, t.value[0])
    t.lexer.skip(1)


def build(on_error):
    lexer = lex.lex()
    lexer.on_error = on_error
    return lexer
