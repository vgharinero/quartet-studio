import ply.lex as lex

errors = []


def error(phase, line, col, message):
    diagnostic = dict(phase=phase, line=line, col=col, message=message)
    if diagnostic not in errors:
        errors.append(diagnostic)
        print(f"{phase} [{line}, {col}] {message}")


# Palabras reservadas
reserved = {keyword.lower(): keyword for keyword in (
    'TRUE', 
    'FALSE', 
    'INT', 
    'FLOAT', 
    'CHAR', 
    'BOOLEAN', 
    'VOID', 
    'RETURN', 
    'IF', 
    'ELSE', 
    'DO', 
    'WHILE', 
    'BREAK', 
    'PRINT', 
    'NEW', 
    'RECORD'
)}

# Lista de tokens
tokens = [
    'ID',
    'INT_VALUE',
    'FLOAT_VALUE',
    'CHAR_VALUE',
    'PLUS',
    'MINUS',
    'TIMES',
    'DIVIDE',
    'AND',
    'OR',
    'NOT',
    'GT',
    'GTE',
    'LT',
    'LTE',
    'EQ',
    'ASSIGN',
    'DOT',
    'LPAREN',
    'RPAREN',
    'LBRACE',
    'RBRACE',
    'COMMA',
    'SEMICOLON',
] + list(reserved.values())

# Reglas de expresiones regulares para tokens simples
t_PLUS = r'\+'
t_MINUS = r'-'
t_TIMES = r'\*'
t_DIVIDE = r'/'
t_AND = r'&&'
t_OR = r'\|\|'
t_NOT = r'!'
t_GT = r'>'
t_GTE = r'>='
t_LT = r'<'
t_LTE = r'<='
t_EQ = r'=='
t_ASSIGN = r'='
t_DOT = r'\.'
t_LPAREN = r'\('
t_RPAREN = r'\)'
t_LBRACE = r'\{'
t_RBRACE = r'\}'
t_COMMA = r','
t_SEMICOLON = r';'

# Regla para números reales (float)
# Debe ir antes que los enteros para capturar la parte decimal
def t_FLOAT_VALUE(t):
    r'(\d+\.\d+([eE][-+]?\d+)?)|(\d+[eE][-+]?\d+)'
    t.value = float(t.value)
    return t

# Regla para números enteros (int)
def t_INT_VALUE(t):
    r'(0x[0-9A-Fa-f]+)|(0b[01]+)|(0[0-7]+)|([1-9]\d*|0)'
    if t.value.startswith('0x'):
        t.value = int(t.value, 16)
    elif t.value.startswith('0b'):
        t.value = int(t.value, 2)
    elif t.value.startswith('0') and len(t.value) > 1:
        t.value = int(t.value, 8)
    else:
        t.value = int(t.value)
    return t

# Regla para caracteres
def t_CHAR_VALUE(t):
    r"'.'"
    t.value = t.value[1:-1]
    return t

# Regla para identificadores y palabras reservadas
def t_ID(t):
    r'[a-zA-Z][a-zA-Z0-9]*'
    t.type = reserved.get(t.value, 'ID')
    return t

# Ignorar espacios y tabulaciones
t_ignore = ' \t'

# Ignorar comentarios de una línea
def t_COMMENT_SINGLE(t):
    r'//.*'
    pass

# Ignorar comentarios multi-línea
def t_COMMENT_MULTI(t):
    r'/\*(.|\n)*?\*/'
    t.lexer.lineno += t.value.count('\n')

# Seguimiento de números de línea
def t_newline(t):
    r'\n+'
    t.lexer.lineno += len(t.value)

# Manejo de errores léxicos
def t_error(t):
    col = find_column(t.lexer.lexdata, t)
    error('lexical', t.lexer.lineno, col, f"Carácter ilegal '{t.value[0]}'")
    t.lexer.skip(1)

# Función para calcular la columna
def find_column(input, token):
    line_start = input.rfind('\n', 0, token.lexpos) + 1
    return (token.lexpos - line_start)

# Construir el lexer
lexer = lex.lex()
