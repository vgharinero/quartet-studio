import argparse
import os
from pathlib import Path
from lexer import lexer, find_column, errors
import lexer as definitions
from lexer import reserved

def token_rule(kind):
    name = 'ID' if kind in reserved.values() else kind
    rule = getattr(definitions, 't_' + name)
    return rule if isinstance(rule, str) else rule.__doc__


def run_studio(data, out, lexer_only):
    from quartet_studio import Analysis

    report = Analysis(data)
    rules = {kind: token_rule(kind) for kind in definitions.tokens}
    read = report.token_reader(lexer, rules=rules)
    if lexer_only:
        errors.clear()
        lexer.lineno = 1
        lexer.input(data)
        while read() is not None:
            pass
    else:
        # A broken grammar must not prevent students from running their lexer.
        import parser as grammar
        ast = grammar.parse_code(data, tokenfunc=read)
        if ast is None and not errors:
            line, column = report.position(len(data))
            report.error('syntax', 'Análisis fallido', line=line, column=column)

    for error in errors:
        report.error(error['phase'], error['message'], line=error['line'], column=error['col'])
    if lexer_only or report.failed:
        report.export(out)
        return 1 if report.failed else 0

    for name, info in grammar.symbol_table.items():
        report.symbol(name, info['type'], scope=info['scope'])
    for name, fields in grammar.record_table.items():
        report.record(name, fields)
    for name, versions in grammar.function_table.items():
        for version in versions:
            report.function(name, version['params'], version['return'])

    # This teaching compiler only lowers scalar programs to executable IR.
    if not grammar.function_table and not grammar.record_table:
        for row, line, statement in zip(grammar.quartets, grammar.source_lines,
                                        grammar.statement_ids, strict=True):
            report.quartet(*row, line=line, statement=statement)
    report.export(out, include_empty=['symbols', 'records', 'functions'])
    return 0


def generate_symbols(output_file, has_control_or_func):
    with open(output_file, 'w') as f:
        for name, info in symbol_table.items():
            if has_control_or_func:
                f.write(f"{name}:{info['type']}\n")
            else:
                f.write(f"{name}:{info['type']},{info['value']}\n")

def generate_records(output_file):
    with open(output_file, 'w') as f:
        for name, fields in record_table.items():
            fields_str = ", ".join([f"{fname}:{ftype}" for fname, ftype in fields.items()])
            f.write(f"{name}: [{fields_str}]\n")

def generate_functions(output_file):
    with open(output_file, 'w') as f:
        for name, versions in function_table.items():
            for v in versions:
                params_str = ", ".join([f"{pn}:{pt}" for pn, pt in v['params']])
                f.write(f"{name}: [{params_str}],{v['return']}\n")

def generate_quartets(output_file):
    with open(output_file, 'w') as f:
        for q in quartets:
            f.write(f"{q[0]},{q[1]},{q[2]},{q[3]}\n")

def main():
    cli = argparse.ArgumentParser()
    cli.add_argument('filename')
    cli.add_argument('--token', action='store_true')
    cli.add_argument('--out', type=Path)
    args = cli.parse_args()
    filename = args.filename

    if not os.path.exists(filename):
        print(f"Error: El archivo '{filename}' no existe.")
        return

    base_name = os.path.splitext(filename)[0]

    data = Path(filename).read_text(encoding='utf-8')
    if args.out:
        raise SystemExit(run_studio(data, args.out, args.token))

    # Preserve the original coursework files when run without Studio or the SDK.
    lexer.input(data)
    with open(f"{base_name}.token", 'w') as f:
        for tok in lexer:
            start = find_column(data, tok)
            end = start + lexer.lexpos - tok.lexpos
            f.write(f"{{ {tok.type}, {tok.value}, {tok.lineno}, {start}, {end} }}\n")

    if args.token:
        return

    global symbol_table, record_table, function_table, quartets
    from parser import parse_code, symbol_table, record_table, function_table, quartets

    ast = parse_code(data)
    if ast is not None:
        # Determinar si hay estructuras de control o funciones
        has_control_or_func = False
        if function_table:
            has_control_or_func = True
        else:
            # Buscar en el AST (simplificado: si hay bloques o sentencias de control)
            def check_control(node):
                if isinstance(node, list):
                    return any(check_control(n) for n in node)
                if isinstance(node, tuple):
                    if node[0] in ['if', 'if_else', 'while', 'do_while', 'func_decl']:
                        return True
                    return any(check_control(n) for n in node[1:])
                return False
            has_control_or_func = check_control(ast)

        # Generar archivos de salida
        generate_symbols(f"{base_name}.symbols", has_control_or_func)
        generate_records(f"{base_name}.records")
        if function_table:
            generate_functions(f"{base_name}.functions")
        if quartets:
            generate_quartets(f"{base_name}.quartets")
        
        print("Análisis completado exitosamente.")
    else:
        print("Análisis fallido debido a errores sintácticos.")

if __name__ == "__main__":
    main()
