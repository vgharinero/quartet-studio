import ply.yacc as yacc
from lexer import tokens, lexer, error, errors

# --- Estructuras de Datos para Análisis Semántico ---
symbol_table = {}  # { name: { 'type': type, 'value': value, 'scope': scope } }
record_table = {}  # { name: { field_name: field_type } }
function_table = {} # { name: [ { 'params': [(name, type)], 'return': type, 'body': ast } ] }
current_scope = 'global'
current_function = None
loop_ends = []
temp_count = 0
label_count = 0
quartets = []
source_lines = []
statement_ids = []
statement_id = 1


def emit(line, operation, arg1='_', arg2='_', result='_', *, structural=False):
    global statement_id
    statement_ids.append(0 if structural else statement_id)
    if not structural and operation in {'ASSIGN', 'PRINT', 'JUMPF', 'JUMPT', 'JUMP', 'RET'}:
        statement_id += 1
    quartets.append((operation, arg1, arg2, result))
    source_lines.append(line)


# --- Clases Auxiliares ---
class Type:
    INT = 'int'
    FLOAT = 'float'
    CHAR = 'char'
    BOOLEAN = 'boolean'
    VOID = 'void'

def is_compatible(source, target):
    if source == target:
        return True
    if source == Type.CHAR and target in [Type.INT, Type.FLOAT]:
        return True
    if source == Type.INT and target == Type.FLOAT:
        return True
    return False

def get_higher_type(t1, t2):
    if t1 == t2: return t1
    if Type.FLOAT in [t1, t2]: return Type.FLOAT
    if Type.INT in [t1, t2]: return Type.INT
    return t1

def new_temp():
    global temp_count
    temp_count += 1
    return f"@T{temp_count}"

def new_label():
    global label_count
    label_count += 1
    return f"@L{label_count}"

def get_col(p, index):
    line_start = p.lexer.lexdata.rfind('\n', 0, p.lexpos(index)) + 1
    return p.lexpos(index) - line_start

# --- Reglas de Precedencia ---
precedence = (
    ('nonassoc', 'IFX'),
    ('nonassoc', 'ELSE'),
    ('left', 'OR'),
    ('left', 'AND'),
    ('right', 'NOT'),
    ('nonassoc', 'GT', 'GTE', 'LT', 'LTE', 'EQ'),
    ('left', 'PLUS', 'MINUS'),
    ('left', 'TIMES', 'DIVIDE'),
    ('right', 'UMINUS', 'UPLUS'),
    ('left', 'DOT'),
)

# --- Gramática ---

def p_program(p):
    '''program : declaration_list'''
    p[0] = p[1]

def p_declaration_list(p):
    '''declaration_list : declaration declaration_list
                        | empty'''
    if len(p) == 3:
        p[0] = [p[1]] + p[2]
    else:
        p[0] = []

def p_declaration(p):
    '''declaration : record_declaration
                   | function_declaration
                   | statement
                   | SEMICOLON'''
    p[0] = p[1]

# --- Registros ---
def p_record_declaration(p):
    '''record_declaration : RECORD ID LPAREN param_list RPAREN SEMICOLON'''
    name = p[2]
    fields = {}
    for p_name, p_type in p[4]:
        fields[p_name] = p_type
    record_table[name] = fields
    p[0] = ('record_decl', name, fields)

# --- Funciones ---
def p_function_declaration(p):
    '''function_declaration : type_specifier ID LPAREN param_list RPAREN LBRACE set_current_func add_params statement_list unset_current_func RBRACE'''
    ret_type = p[1]
    name = p[2]
    params = p[4]
    body = p[9]
    
    # Comprobar si ya existe una función con la misma firma (sobrecarga)
    if name not in function_table:
        function_table[name] = []
    
    # Comprobar firma
    param_types = [pt for pn, pt in params]
    for f in function_table[name]:
        if [p_info[1] for p_info in f['params']] == param_types:
            error('semantic', p.lineno(2), get_col(p, 2), f"Función '{name}' con los mismos parámetros ya declarada.")
            return

    function_table[name].append({
        'params': params,
        'return': ret_type,
        'body': body
    })
    p[0] = ('func_decl', ret_type, name, params, body)

def p_set_current_func(p):
    '''set_current_func :'''
    global current_function
    current_function = p[-5] # ID de la función

def p_add_params(p):
    '''add_params :'''
    params = p[-4]
    for p_name, p_type in params:
        symbol_table[p_name] = {'type': p_type, 'value': None, 'scope': 'local'}

def p_unset_current_func(p):
    '''unset_current_func :'''
    global current_function
    current_function = None
    # Remove local params from symbol_table (simplified scope management)
    # Ideally we'd have a stack of scopes, but for this we can just remove them
    # Actually, we can just clear local variables or keep them if we don't care about memory
    # Let's remove them to avoid leaking to other functions
    keys_to_delete = [k for k, v in symbol_table.items() if v['scope'] == 'local']
    for k in keys_to_delete:
        del symbol_table[k]

def p_param_list(p):
    '''param_list : param_list_full
                  | empty'''
    p[0] = p[1] if p[1] else []

def p_param_list_full(p):
    '''param_list_full : param COMMA param_list_full
                       | param'''
    if len(p) == 4:
        p[0] = [p[1]] + p[3]
    else:
        p[0] = [p[1]]

def p_param(p):
    '''param : type_specifier ID'''
    p[0] = (p[2], p[1])

# --- Sentencias ---
def p_statement_list(p):
    '''statement_list : statement statement_list
                      | empty'''
    if len(p) == 3:
        p[0] = [p[1]] + p[2]
    else:
        p[0] = []

def p_statement(p):
    '''statement : variable_declaration
                 | assignment
                 | if_statement
                 | while_statement
                 | do_while_statement
                 | break_statement
                 | return_statement
                 | print_statement
                 | expression_stmt
                 | LBRACE statement_list RBRACE'''
    if len(p) == 2:
        p[0] = p[1]
    else:
        p[0] = ('block', p[2])

def p_variable_declaration(p):
    '''variable_declaration : type_specifier id_list SEMICOLON
                            | type_specifier ID ASSIGN expression SEMICOLON'''
    v_type = p[1]
    if len(p) == 4:
        # type_specifier id_list SEMICOLON
        for name in p[2]:
            if name in symbol_table:
                error('semantic', p.lineno(3), get_col(p, 3), f"Variable '{name}' ya declarada.")
            else:
                default_val = 0
                if v_type == Type.FLOAT: default_val = 0.0
                elif v_type == Type.CHAR: default_val = ''
                elif v_type == Type.BOOLEAN: default_val = False
                elif v_type in record_table: default_val = None
                
                symbol_table[name] = {'type': v_type, 'value': default_val, 'scope': current_scope}
        p[0] = ('var_decl', v_type, p[2])
    else:
        # type_specifier ID ASSIGN expression SEMICOLON
        name = p[2]
        expr = p[4]
        if name in symbol_table:
            error('semantic', p.lineno(2), get_col(p, 2), f"Variable '{name}' ya declarada.")
        else:
            if not is_compatible(expr['type'], v_type):
                error('semantic', p.lineno(2), get_col(p, 2), f"No se puede asignar {expr['type']} a {v_type}")
            symbol_table[name] = {'type': v_type, 'value': None, 'scope': current_scope}
            emit(p.lineno(2), 'ASSIGN', expr['place'], '_', name)
        p[0] = ('var_decl_assign', v_type, name, expr)

def p_id_list(p):
    '''id_list : ID COMMA id_list
               | ID'''
    if len(p) == 4:
        p[0] = [p[1]] + p[3]
    else:
        p[0] = [p[1]]

def p_assignment(p):
    '''assignment : lvalue ASSIGN expression SEMICOLON'''
    target = p[1]
    expr = p[3]
    
    # Comprobación de tipos
    target_type = target['type']
    expr_type = expr['type']
    
    if not is_compatible(expr_type, target_type):
        error('semantic', p.lineno(2), get_col(p, 2), f"No se puede asignar {expr_type} a {target_type}")
    
    # Generación de código
    if target.get('kind') == 'id':
        emit(p.lineno(2), 'ASSIGN', expr['place'], '_', target['name'])
    
    p[0] = ('assign', target, expr)

def p_lvalue(p):
    '''lvalue : ID
              | lvalue DOT ID'''
    if len(p) == 2:
        name = p[1]
        if name not in symbol_table:
            error('semantic', p.lineno(1), get_col(p, 1), f"Variable '{name}' no declarada.")
            p[0] = {'type': 'error', 'kind': 'id', 'name': name}
        else:
            p[0] = {'type': symbol_table[name]['type'], 'kind': 'id', 'name': name}
    else:
        # Acceso a propiedad de registro
        base = p[1]
        field = p[3]
        if base['type'] in record_table:
            fields = record_table[base['type']]
            if field in fields:
                p[0] = {'type': fields[field], 'kind': 'field', 'base': base, 'field': field}
            else:
                error('semantic', p.lineno(3), get_col(p, 3), f"El registro '{base['type']}' no tiene el campo '{field}'")
                p[0] = {'type': 'error', 'kind': 'field'}
        else:
            base_name = base.get('name', '<unknown>')
            error('semantic', p.lineno(3), get_col(p, 3), f"'{base_name}' no es un registro.")
            p[0] = {'type': 'error', 'kind': 'field'}

# --- Control de Flujo ---
# Emit branch instructions before PLY reduces the body of the statement.
def check_condition(p, index):
    expr = p[index]
    if expr['type'] != Type.BOOLEAN:
        error('semantic', p.lineno(1), get_col(p, 1), 'La condición debe ser booleana.')
    return expr['place']


def p_if_prefix(p):
    'if_prefix : IF LPAREN expression RPAREN'
    otherwise = new_label()
    emit(p.lineno(1), 'JUMPF', check_condition(p, 3), otherwise)
    p[0] = (p[3], otherwise, p.lineno(1))


def p_else_prefix(p):
    'else_prefix : if_prefix statement ELSE'
    expr, otherwise, line = p[1]
    end = new_label()
    emit(p.lineno(3), 'JUMP', end, structural=True)
    emit(p.lineno(3), 'LABEL', otherwise, structural=True)
    p[0] = (expr, p[2], end, line)


def p_if_statement(p):
    '''if_statement : if_prefix statement %prec IFX
                    | else_prefix statement'''
    if p.slice[1].type == 'if_prefix':
        expr, end, line = p[1]
        p[0] = ('if', expr, p[2])
    else:
        expr, body, end, line = p[1]
        p[0] = ('if_else', expr, body, p[2])
    emit(line, 'LABEL', end, structural=True)


def begin_loop(line):
    start, end = new_label(), new_label()
    loop_ends.append(end)
    emit(line, 'LABEL', start)
    return start, end, line


def p_while_start(p):
    'while_start : WHILE'
    p[0] = begin_loop(p.lineno(1))


def p_do_start(p):
    'do_start : DO'
    p[0] = begin_loop(p.lineno(1))


def p_while_test(p):
    'while_test : while_start LPAREN expression RPAREN'
    start, end, line = p[1]
    emit(line, 'JUMPF', check_condition(p, 3), end)
    p[0] = (start, end, line, p[3])


def p_while_statement(p):
    'while_statement : while_test statement'
    start, end, line, expr = p[1]
    loop_ends.pop()
    emit(line, 'JUMP', start, structural=True)
    emit(line, 'LABEL', end, structural=True)
    p[0] = ('while', expr, p[2])


def p_do_while_statement(p):
    'do_while_statement : do_start statement WHILE LPAREN expression RPAREN SEMICOLON'
    start, end, line = p[1]
    loop_ends.pop()
    emit(p.lineno(3), 'JUMPT', check_condition(p, 5), start)
    emit(line, 'LABEL', end, structural=True)
    p[0] = ('do_while', p[2], p[5])


def p_break_statement(p):
    'break_statement : BREAK SEMICOLON'
    if loop_ends:
        emit(p.lineno(1), 'JUMP', loop_ends[-1])
    else:
        error('semantic', p.lineno(1), get_col(p, 1), "'break' fuera de un bucle.")
    p[0] = ('break',)


def p_return_statement(p):
    '''return_statement : RETURN expression SEMICOLON
                        | RETURN SEMICOLON'''
    if len(p) == 4:
        emit(p.lineno(1), 'RET', p[2]['place'])
        p[0] = ('return', p[2])
    else:
        emit(p.lineno(1), 'RET')
        p[0] = ('return', None)

def p_print_statement(p):
    '''print_statement : PRINT LPAREN expression RPAREN SEMICOLON'''
    emit(p.lineno(1), 'PRINT', p[3]['place'])
    p[0] = ('print', p[3])

def p_expression_stmt(p):
    '''expression_stmt : expression SEMICOLON'''
    p[0] = p[1]

# --- Expresiones ---
def p_expression_binop(p):
    '''expression : expression PLUS expression
                  | expression MINUS expression
                  | expression TIMES expression
                  | expression DIVIDE expression
                  | expression AND expression
                  | expression OR expression
                  | expression GT expression
                  | expression GTE expression
                  | expression LT expression
                  | expression LTE expression
                  | expression EQ expression'''
    op_map = {
        '+': 'ADD', '-': 'SUB', '*': 'MUL', '/': 'DIV',
        '&&': 'AND', '||': 'OR', '>': 'GT', '>=': 'GTE',
        '<': 'LT', '<=': 'LTE', '==': 'EQ'
    }
    op = p[2]
    left = p[1]
    right = p[3]
    
    res_type = get_higher_type(left['type'], right['type'])
    if op in ['&&', '||']: res_type = Type.BOOLEAN
    if op in ['>', '>=', '<', '<=', '==']: res_type = Type.BOOLEAN
    
    place = new_temp()
    emit(p.lineno(2), op_map[op], left['place'], right['place'], place)
    p[0] = {'type': res_type, 'place': place}

def p_expression_unop(p):
    '''expression : MINUS expression %prec UMINUS
                  | PLUS expression %prec UPLUS
                  | NOT expression'''
    op = p[1]
    expr = p[2]
    op_map = {'-': 'UMINUS', '+': 'UPLUS', '!': 'NOT'}
    place = new_temp()
    emit(p.lineno(1), op_map[op], expr['place'], '_', place)
    p[0] = {'type': expr['type'], 'place': place}

def p_expression_group(p):
    '''expression : LPAREN expression RPAREN'''
    p[0] = p[2]

def p_expression_literal(p):
    '''expression : INT_VALUE
                  | FLOAT_VALUE
                  | CHAR_VALUE
                  | TRUE
                  | FALSE'''
    val = p[1]
    if isinstance(val, int): t = Type.INT
    elif isinstance(val, float): t = Type.FLOAT
    elif val in ['true', 'false', True, False]: t = Type.BOOLEAN
    else: t = Type.CHAR
    p[0] = {'type': t, 'place': repr(val).replace(",", r"\u002c") if t == Type.CHAR else str(val)}

def p_expression_id(p):
    '''expression : lvalue'''
    p[0] = {'type': p[1]['type'], 'place': p[1].get('name', 'tmp')}

def p_expression_new(p):
    '''expression : NEW ID LPAREN arg_list RPAREN'''
    name = p[2]
    args = p[4]
    if name not in record_table:
        error('semantic', p.lineno(1), get_col(p, 1), f"El registro '{name}' no existe.")
        p[0] = {'type': 'error', 'place': 'error'}
    else:
        # Comprobar argumentos
        fields = record_table[name]
        if len(args) != len(fields):
            error('semantic', p.lineno(1), get_col(p, 1), f"Número de argumentos incorrecto para el registro '{name}'")
        p[0] = {'type': name, 'place': f"new {name}"}

def p_expression_call(p):
    '''expression : ID LPAREN arg_list RPAREN'''
    name = p[1]
    args = p[3]
    
    # Comprobar recursión directa
    if name == current_function:
        error('semantic', p.lineno(1), get_col(p, 1), f"Recursión directa prohibida en la función '{name}'.")
    
    if name not in function_table:
        error('semantic', p.lineno(1), get_col(p, 1), f"La función '{name}' no existe.")
        p[0] = {'type': 'error', 'place': 'error'}
    else:
        # Buscar función compatible (sobrecarga)
        arg_types = [a['type'] for a in args]
        found = False
        for f in function_table[name]:
            f_param_types = [pt for pn, pt in f['params']]
            if len(arg_types) == len(f_param_types):
                match = True
                for i in range(len(arg_types)):
                    if not is_compatible(arg_types[i], f_param_types[i]):
                        match = False
                        break
                if match:
                    found = True
                    place = new_temp()
                    emit(p.lineno(1), 'CALL', name, '_', place)
                    p[0] = {'type': f['return'], 'place': place}
                    break
        if not found:
            error('semantic', p.lineno(1), get_col(p, 1), f"No se encontró una versión compatible de la función '{name}'")
            p[0] = {'type': 'error', 'place': 'error'}

def p_arg_list(p):
    '''arg_list : arg_list_full
                | empty'''
    p[0] = p[1] if p[1] else []

def p_arg_list_full(p):
    '''arg_list_full : expression COMMA arg_list_full
                     | expression'''
    if len(p) == 4:
        p[0] = [p[1]] + p[3]
    else:
        p[0] = [p[1]]

def p_type_specifier(p):
    '''type_specifier : INT
                      | FLOAT
                      | CHAR
                      | BOOLEAN
                      | VOID
                      | ID'''
    p[0] = p[1]

def p_empty(p):
    '''empty :'''
    pass

def p_error(p):
    if p:
        line_start = p.lexer.lexdata.rfind('\n', 0, p.lexpos) + 1
        col = p.lexpos - line_start
        error('syntax', p.lineno, col, f"Token '{p.value}' inesperado")
    else:
        error('syntax', lexer.lineno, len(lexer.lexdata.rsplit('\n', 1)[-1]), 'Fin de archivo inesperado')

# Construir el parser
parser = yacc.yacc(write_tables=False, debug=False)

def parse_code(data, *, tokenfunc=None):
    global temp_count, label_count, current_function
    current_function = None
    errors.clear()
    loop_ends.clear()
    global statement_id
    statement_id = 1
    statement_ids.clear()
    source_lines.clear()
    symbol_table.clear()
    record_table.clear()
    function_table.clear()
    quartets.clear()
    temp_count = 0
    label_count = 0
    lexer.lineno = 1
    return parser.parse(data, lexer=lexer, tracking=True, tokenfunc=tokenfunc)
