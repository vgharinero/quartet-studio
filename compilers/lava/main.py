import argparse
import json
import os
from pathlib import Path
from lexer import lexer, find_column, errors
import lexer as definitions
from lexer import reserved

def scan_tokens(data):
    lexer.input(data)
    for tok in lexer:
        start = find_column(data, tok)
        name = 'ID' if tok.type in reserved.values() else tok.type
        rule = getattr(definitions, 't_' + name)
        yield dict(type=tok.type, value=str(tok.value), line=tok.lineno,
                   rule=rule if isinstance(rule, str) else rule.__doc__,
                   col_start=start, col_end=start + lexer.lexpos - tok.lexpos)

def write_studio_tables(out):
    tables = {
        'symbols': [dict(name=name, type=info['type'], scope=info['scope'])
                    for name, info in symbol_table.items()],
        'records': [dict(name=name, fields=[dict(name=n, type=t) for n, t in fields.items()])
                    for name, fields in record_table.items()],
        'functions': [dict(name=name, returnType=v['return'],
                           params=[f'{n}:{t}' for n, t in v['params']])
                      for name, versions in function_table.items() for v in versions],
    }
    (out / 'tables.json').write_text(json.dumps(tables), encoding='utf-8')
    # This teaching compiler only lowers scalar programs to executable IR.
    if not function_table and not record_table and quartets:
        generate_quartets(out / 'quartets.quartets')
        (out / 'statements.json').write_text(json.dumps(statement_ids), encoding='utf-8')
        (out / 'lines.json').write_text(json.dumps(source_lines), encoding='utf-8')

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
    tokens = scan_tokens(data)
    if args.out:
        args.out.mkdir(parents=True, exist_ok=True)
        (args.out / 'tokens.json').write_text(json.dumps(list(tokens)), encoding='utf-8')
    else:
        with open(f"{base_name}.token", 'w') as f:
            for tok in tokens:
                f.write("{{ {type}, {value}, {line}, {col_start}, {col_end} }}\n".format(**tok))

    if args.token:
        if args.out and errors:
            (args.out / 'errors.json').write_text(json.dumps(errors), encoding='utf-8')
            raise SystemExit(1)
        return

    # A broken grammar must not prevent students from running their lexer.
    global symbol_table, record_table, function_table, quartets, source_lines, statement_ids
    from parser import parse_code, symbol_table, record_table, function_table, quartets, source_lines, statement_ids

    # Realizar el análisis
    ast = parse_code(data)

    if args.out:
        if errors or ast is None:
            (args.out / 'errors.json').write_text(json.dumps(errors), encoding='utf-8')
            raise SystemExit(1)
        write_studio_tables(args.out)
    elif ast is not None:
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
