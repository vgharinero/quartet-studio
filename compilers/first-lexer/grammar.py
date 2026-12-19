"""Calc grammar. Each PLY action records its reduction and builds part of the tree."""
import ply.yacc as yacc
from lexer import tokens


def parse(report, scanner, read):
    def leaf(p, index):
        line, column = report.position(p.lexpos(index))
        text = p.slice[index].spelling if p.slice[index].type == "NUMBER" else p[index]
        return dict(label=text, line=line, col_start=column, col_end=column + len(text))

    def p_program(p):
        """program : statement
                   | program statement"""
        if len(p) == 2:
            report.reduction("program → statement")
            p[0] = dict(label="Calc", children=[p[1]])
        else:
            report.reduction("program → program statement")
            p[0] = p[1]
            p[0]["children"].append(p[2])

    def p_statement(p):
        "statement : ID ASSIGN expression"
        report.reduction("statement → ID ASSIGN expression")
        p[0] = dict(label="=", children=[leaf(p, 1), p[3]])

    def p_expression(p):
        """expression : atom
                      | expression PLUS atom"""
        if len(p) == 2:
            report.reduction("expression → atom")
            p[0] = p[1]
        else:
            report.reduction("expression → expression PLUS atom")
            p[0] = dict(label="+", children=[p[1], p[3]])

    def p_atom(p):
        """atom : ID
                | NUMBER"""
        report.reduction("atom → " + p.slice[1].type)
        p[0] = leaf(p, 1)

    def p_error(token):
        offset = token.lexpos if token else len(report.source)
        line, column = report.position(offset)
        message = f"Unexpected {token.type}" if token else "Incomplete assignment"
        report.error("syntax", message, line=line, column=column)

    parser = yacc.yacc(debug=False, write_tables=False)
    return parser.parse(lexer=scanner, tokenfunc=read)
