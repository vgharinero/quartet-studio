# <img src="https://raw.githubusercontent.com/vgharinero/quartet-studio/sdk-v0.2.0/app/src/main/resources/vgh/quartet/studio/quartet.png" width="40" height="40" alt=""> Quartet Studio · Python SDK

[![PyPI](https://img.shields.io/pypi/v/quartet-studio)](https://pypi.org/project/quartet-studio/)
[![Python 3.10+](https://img.shields.io/badge/python-3.10%2B-3273aa)](https://github.com/vgharinero/quartet-studio/tree/main/sdk/python)
[![No runtime dependencies](https://img.shields.io/badge/runtime_dependencies-none-27864b)](https://github.com/vgharinero/quartet-studio/blob/main/sdk/python/pyproject.toml)
[![MIT](https://img.shields.io/badge/license-MIT-e87722)](https://github.com/vgharinero/quartet-studio/blob/main/LICENSE)

[English](#english) · [Español](#español)

## English

SDK 0.2.0 follows the desktop release numbering. The Python API and protocol v1 are unchanged from 0.1.1. Existing compilers need no migration.

This is the optional Python library for [Quartet Studio](https://github.com/vgharinero/quartet-studio). [Download the desktop app separately](https://github.com/vgharinero/quartet-studio/releases). Use `Analysis` to record tokens, diagnostics, reductions and tables. Use `Program` when your compiler is ready to generate executable quartets.

![Analysis exports tokens and diagnostics. Program writes quartets and a source map so Studio can execute the code.](https://raw.githubusercontent.com/vgharinero/quartet-studio/sdk-v0.2.0/docs/images/sdk-flow-en.png)

Install with `python -m pip install quartet-studio`. The desktop examples use [PLY (Python Lex-Yacc)](https://github.com/dabeaz/ply), created by [David Beazley](https://www.dabeaz.com/). To run them from source, also install `ply==3.11`. The desktop app bundles the SDK.

Install the development package from the repository root with `python -m pip install ./sdk/python`. It has no runtime dependencies. Run `python -m unittest discover -s sdk/python/tests` after installation.

Start with [a PLY lexer](https://github.com/vgharinero/quartet-studio/blob/main/compilers/first-lexer/lexer.py) and [its SDK adapter](https://github.com/vgharinero/quartet-studio/blob/main/compilers/first-lexer/main.py). The [analysis example](#analysis) shows how to pass the token reader to a parser.

Use these helpers inside PLY actions or after building a syntax tree. You choose the grammar, scope rules and conversions. `Program` checks its own operands, destination types and labels. A source line of zero means no mapping.

```python
from quartet_studio import Program, Type

p = Program()
x = p.variable("x", Type.INT)
total = p.temp(Type.INT)
p.statement()
p.add(2, 3, total, line=1)
p.assign(total, x, line=1)
p.statement()
p.print(x, line=2)
p.export("output")
```

Choose **Import results**, select `output/quartets.quartets` and press **Run**. Expect `5`. Export to a fresh folder for each run. You can keep writing your course's own files alongside the Studio files.

## Español

El SDK 0.2.0 sigue la numeración de la aplicación de escritorio. La API de Python y el protocolo v1 se mantienen como en la versión 0.1.1. Los compiladores existentes no requieren cambios.

Esta biblioteca de Python es opcional. La aplicación de escritorio [Quartet Studio](https://github.com/vgharinero/quartet-studio/releases) se descarga por separado. Usa `Analysis` para registrar tokens, diagnósticos, reducciones y tablas. Usa `Program` cuando tu compilador pueda generar cuartetos ejecutables.

![Analysis exporta tokens y diagnósticos. Program escribe los cuartetos y su correspondencia con el código fuente para ejecutarlos en Studio.](https://raw.githubusercontent.com/vgharinero/quartet-studio/sdk-v0.2.0/docs/images/sdk-flow-es.png)

Instala la biblioteca con `python -m pip install quartet-studio`. Los ejemplos de la aplicación usan [PLY (Python Lex-Yacc)](https://github.com/dabeaz/ply), creado por [David Beazley](https://www.dabeaz.com/). Para ejecutarlos desde el código fuente, instala también `ply==3.11`. La aplicación ya incluye el SDK.

Instala la versión de desarrollo desde la raíz con `python -m pip install ./sdk/python`. No requiere otras bibliotecas en tiempo de ejecución. Después de instalarla, ejecuta `python -m unittest discover -s sdk/python/tests`.

Empieza con [un analizador léxico de PLY](https://github.com/vgharinero/quartet-studio/blob/main/compilers/first-lexer/lexer.py) y [su adaptador para el SDK](https://github.com/vgharinero/quartet-studio/blob/main/compilers/first-lexer/main.py). El [ejemplo de análisis](#analysis) muestra cómo pasar el lector de tokens al analizador sintáctico.

Puedes usar el ejemplo anterior en las acciones de PLY o tras construir el árbol sintáctico. Tú defines la gramática, los ámbitos y las conversiones. `Program` comprueba los operandos, los tipos de destino y las etiquetas de los cuartetos. La línea cero indica que no hay correspondencia con el código fuente.

Pulsa **Importar resultados**, selecciona `output/quartets.quartets` y pulsa **Ejecutar**. Deberías obtener `5`. Usa una carpeta nueva para cada ejecución. Puedes seguir generando los ficheros que pida tu asignatura junto con los de Studio.

## API

| Method / Método | English | Español |
| --- | --- | --- |
| `statement()` | Optional. Call before each source statement to group its quartets for F8. | Opcional. Llama a este método antes de cada sentencia para agrupar sus cuartetos al pulsar F8. |
| `variable(name, kind)`, `temp(kind)` | Create a named variable or temporary | Crea una variable o un temporal |
| `binary(op, a, b, dest)` | Arithmetic, numeric comparisons or boolean logic | Aritmética, comparaciones numéricas o lógica booleana |
| `assign(value, dest)`, `print(value)` | Store or display a value | Asigna o muestra un valor |
| `label()`, `mark(label)` | Reserve or place a label | Reserva o coloca una etiqueta |
| `jump(label, if_false=condition)` | Omit the condition for an unconditional jump | Omite la condición para un salto incondicional |
| `export(folder)` | Write tables, source lines and instructions | Genera las tablas, la correspondencia de líneas y los cuartetos |

`Type.INT` · `Type.FLOAT` · `Type.BOOL`

## Existing compilers · Compiladores existentes

[Prefix](https://github.com/vgharinero/quartet-studio/blob/sdk-v0.2.0/compilers/prefix/main.py) records each grammar reduction with `report.reduction(...)` and attaches the syntax tree with `report.tree(root)`. Use `report.export(folder, include_empty=["reductions"])` to distinguish a parser that ran without reducing anything from a lexer-only run.

[Lava](https://github.com/vgharinero/quartet-studio/blob/sdk-v0.2.0/compilers/lava/main.py) already generates quartets. Use `report.quartet("PRINT", "x", line=2, statement=1)` for each instruction, then `report.export(folder)`. Omit `statement` to step by line or use `statement=0` for synthetic control flow. The SDK checks field formatting and source positions. Your compiler checks types. Choose either `quartet()` or `export(..., program=program)` for a run.

En [Prefix](https://github.com/vgharinero/quartet-studio/blob/sdk-v0.2.0/compilers/prefix/main.py), `report.reduction(...)` registra cada reducción y `report.tree(root)` guarda el árbol sintáctico. Con `report.export(folder, include_empty=["reductions"])` se distingue un análisis sintáctico sin reducciones de un análisis exclusivamente léxico.

[Lava](https://github.com/vgharinero/quartet-studio/blob/sdk-v0.2.0/compilers/lava/main.py) ya genera cuartetos. Usa `report.quartet("PRINT", "x", line=2, statement=1)` por cada instrucción y termina con `report.export(folder)`. Omite `statement` para avanzar por líneas o usa `statement=0` para los saltos y etiquetas sin sentencia propia. El SDK comprueba el formato de los campos y las posiciones en el código fuente. Tu compilador comprueba los tipos. En cada ejecución elige entre `quartet()` y `export(..., program=program)`.

## Analysis

Use one `Analysis` per source. With PLY, let the parser request tokens through the reader. It records the actual matches and preserves the width of converted values. For a lexer-only lab, call `lexer.input(source)` and consume `read()` until it returns `None`.

Crea un objeto `Analysis` por texto fuente. Con PLY, deja que el analizador sintáctico pida los tokens a través de `read`. Se registran las coincidencias reales y se conserva la longitud original de los valores convertidos. Para probar solo el léxico, llama a `lexer.input(source)` y consume `read()` hasta recibir `None`.

```python
from quartet_studio import Analysis

report = Analysis(source)
read = report.token_reader(lexer, styles={"NUMBER": "number"}, rules={"NUMBER": t_NUMBER})
root = parser.parse(source, lexer=lexer, tokenfunc=read)
if root is not None and not report.failed:
    report.tree(root)
report.export(output_directory)
```

Here `t_NUMBER` is a regex string. For a function rule use its regex docstring. The parser supplies a tree of `{"label": "...", "children": [...]}` nodes if it builds one. Call the following methods from your own compiler actions. To export executable code with these reports, use `report.export(output_directory, program=p)` once. When there are errors only the analysis is exported. Use a fresh directory for each run.

Aquí `t_NUMBER` es una cadena de texto con la expresión regular. Si es una función, utiliza su cadena de documentación con la regla. Si construyes un árbol, usa nodos de la forma `{"label": "...", "children": [...]}`. Llama a los métodos siguientes desde las acciones de tu compilador. Para incluir los cuartetos, llama una sola vez a `report.export(output_directory, program=p)`. Si hay errores, solo se exporta el análisis. Usa una carpeta nueva en cada ejecución.

| Example / Ejemplo | English | Español |
| --- | --- | --- |
| `report.position(t.lexpos)` | One-based line, zero-based column | Línea desde 1, columna desde 0 |
| `report.error("syntax", "Expected ID", line=1, column=0, length=1)` | Report a diagnostic with an optional width | Registra un diagnóstico con longitud opcional |
| `report.reduction("expr → NUMBER", 5)` | Record a rule and optional result | Guarda la regla y el resultado opcional |
| `report.symbol("x", "int", value=5)` | Declaration, scope and optional value | Declaración, ámbito y valor opcional |
| `report.record("Point", {"x": "float"})` | Declare a record layout | Describe un registro |
| `report.function("square", {"x": "int"}, "int")` | Function signature | Firma de una función |
| `report.table("AJSON", ["Path", "Value"], [["a.b", 5]])` | Course-specific table | Tabla propia de la asignatura |
