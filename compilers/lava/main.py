import sys
import os
from lexer import lexer, find_column
from parser import parse_code, symbol_table, record_table, function_table, quartets

def generate_tokens(input_file, output_file):
    with open(input_file, 'r') as f:
        data = f.read()
    
    lexer.input(data)
    with open(output_file, 'w') as f:
        while True:
            tok = lexer.token()
            if not tok:
                break
            col_start = find_column(data, tok)
            col_end = col_start + len(str(tok.value))
            f.write(f"{{ {tok.type}, {tok.value}, {tok.lineno}, {col_start}, {col_end} }}\n")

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
    if len(sys.argv) < 2:
        print("Uso: python main.py [--token] <archivo>")
        return

    only_tokens = False
    filename = ""

    if sys.argv[1] == "--token":
        only_tokens = True
        filename = sys.argv[2]
    else:
        filename = sys.argv[1]

    if not os.path.exists(filename):
        print(f"Error: El archivo '{filename}' no existe.")
        return

    base_name = os.path.splitext(filename)[0]

    # Siempre generar tokens
    generate_tokens(filename, f"{base_name}.token")

    if only_tokens:
        return

    with open(filename, 'r') as f:
        data = f.read()

    # Realizar el análisis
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
