# Conecta un compilador

[English](plugin-guide.md) · [Español](plugin-guide.es.md) · [Inicio](../README.es.md)

Studio acepta ficheros UTF-8. Puedes escribir el compilador en cualquier lenguaje. En **Importar resultados**, elige un fichero de salida para leer los resultados de su carpeta sin ejecutar código. **Abrir proyecto** permite usar un compilador de confianza con el texto del editor.

## Prepara tu primera práctica

1. Copia [Primer lexer](../compilers/first-lexer/) en el proyecto de la asignatura. En tu entorno de Python, ejecuta `python -m pip install ply==3.11 ./sdk/python` desde la raíz del repositorio. Selecciona ese intérprete en Studio. Los ejemplos incluidos en la aplicación ya incorporan el SDK.
2. Pide al alumnado que edite [lexer.py](../compilers/first-lexer/lexer.py) en su IDE. En esta primera práctica se puede dejar intacto el [adaptador](../compilers/first-lexer/main.py). Lee los tokens de PLY, conserva sus posiciones originales y registra los errores con `Analysis`.
3. Abre tu copia de `compiler.json` en Studio. Prueba con `score2 = 007`. Cambia `t_ID` a `r"[a-zA-Z_]+"` en el IDE, guarda el fichero y pulsa **F7** en Studio. El identificador se divide en `score` y `2`. En **Proyecto → Ejecutar pruebas** verás qué caso ha dejado de cumplirse.
4. Añade resultados a medida que avance la asignatura. El alumnado registra explícitamente las reducciones, los nodos del árbol y las acciones semánticas. Studio no puede deducirlos del código Python. Usa `requiredOutputs` para indicar qué ficheros exige cada práctica.

Si utilizas otras herramientas, proporciona un ejecutable local que acepte los mismos argumentos y genere los ficheros descritos a continuación. También puedes recoger los resultados para revisarlos sin ejecutar código del alumnado. Los compiladores locales se ejecutan con todos los permisos de tu cuenta.

## Un lenguaje para todo el curso

El selector del ejemplo de Calc pasa `--stage lexer`, `parser`, `semantics` o `codegen` a [main.py](../compilers/first-lexer/main.py). En una copia local, cambia `default="lexer"` por la fase que quieras enseñar. Adapta las pruebas del analizador léxico conforme añadas comprobaciones. Puedes [validar los resultados guardados](../shared/protocol/README.es.md) sin ejecutar el compilador o usar el [ejemplo en JavaScript](../compilers/words-js/) para enseñar el protocolo sin depender de PLY.

## Carpeta del proyecto

Coloca `compiler.json` junto al punto de entrada. Solo son obligatorios `name` y `language`. Por defecto se ejecuta `main.py`. La lista opcional de palabras reservadas se aplica a los tokens reconocidos sin estilo asignado.

```json
{
  "name": "Mi lenguaje",
  "language": "Calc",
  "protocolVersion": 1,
  "entry": "main.py",
  "guide": {
    "en": "Compile score2. Which rule matched the digit?",
    "es": "Compila score2. ¿Qué regla reconoció el dígito?"
  },
  "requiredOutputs": ["tokens.json"],
  "tokenStyles": {"ID": "identifier", "NUM": "number"},
  "extensions": ["calc", "clc"],
  "keywords": ["sea", "escribir"]
}
```

Usa el campo opcional `guide` para proponer un ejercicio breve. Pulsa **F1** o el libro junto al nombre del fichero para leerlo en **Ayuda → Guía de la práctica**. Si falta la traducción al idioma de la interfaz, usa la versión en inglés. **Archivos del proyecto** muestra los ficheros actuales del disco. **Última ejecución** permite consultar el directorio de trabajo, los argumentos, el código de salida, la entrada guardada y los resultados de la última compilación, incluso si hubo errores.

Pulsa **Abrir compiler.json…** y elige ese fichero dentro del proyecto. La lista opcional `extensions` filtra los ficheros al abrir y guardar. La primera extensión determina el nombre de la copia que recibe el compilador (`source.calc`) y el ejemplo que Studio abre si existe (`example.calc`). Si omites la lista, Studio utiliza el nombre de `language` en minúsculas y sustituye los caracteres especiales por guiones bajos.

Studio ejecuta el punto de entrada desde la carpeta del proyecto con tres argumentos. El primero es la ruta absoluta del fichero fuente, seguido de `--out` y la ruta absoluta de la carpeta de salida. Para probar el ejemplo de notación prefija desde la raíz del repositorio, utiliza una carpeta nueva.

```sh
python3 compilers/prefix/main.py compilers/prefix/example.prefix --out output
```

Para Python, Studio consulta primero **Preferencias → Compilador**, luego `QUARTET_PYTHON`, después el entorno `.venv` de la carpeta del compilador y, por último, `python3` en Unix o `python` en Windows. Utiliza una ruta de ejecutable sin argumentos para `QUARTET_PYTHON`. Los demás puntos de entrada deben ser ejecutables dentro del proyecto. Studio los lanza directamente, sin intérprete de comandos. El límite de compilación se puede ajustar y es de 10 segundos por defecto.

## Ficheros de salida

Genera solo los ficheros que necesite la práctica. La consola del compilador recoge la salida estándar y la de errores. Devuelve cero si el análisis ha terminado correctamente. Un código de salida distinto de cero, un diagnóstico de error o una instrucción mal formada impiden la ejecución. Usa una carpeta nueva en cada prueba para evitar mezclar resultados.

| Fichero | Contenido y ejemplo |
| --- | --- |
| `tokens.json` | `[{"type":"ID","value":"x","line":1,"col_start":0,"col_end":1}]` |
| `tree.json` | `{"label":"expr","children":[{"label":"x","line":1,"col_start":0,"col_end":1}]}` |
| `reductions.json` | `["expr → ID"]` en orden de reducción |
| `tables.json` | `{"symbols":[{"name":"x","type":"int","scope":"global"}]}` |
| `errors.json` | `[{"phase":"syntax","line":1,"col":4,"message":"Se esperaba un valor"}]` |
| `quartets.quartets` | [Instrucciones ejecutables](../shared/quartet-format.es.md), una por línea |
| `lines.json` | `[1,1,2]` relaciona tres cuartetos con sus líneas de origen. El cero indica que no hay correspondencia. |
| `statements.json` | Opcional. `[1,1,2]` agrupa dos cuartetos de una sentencia y uno de la siguiente. Requiere `lines.json`. |
| `console.txt` | Salida del compilador al importar resultados. Studio la captura automáticamente en los proyectos locales. |

Cada nodo del árbol puede incluir las tres coordenadas de un token. La primera línea es 1 y la primera columna es 0. El final se excluye. Para depurar por sentencia, asigna un identificador positivo distinto a cada sentencia y escribe una entrada por cuarteto. Reserva el 0 para el control de flujo auxiliar. Si omites este fichero, **F8** agrupa por línea. Sin correspondencias, los alumnos pueden seguir usando **F10**. Al importar resultados sin código fuente, Studio desactiva los enlaces al editor.

Las líneas empiezan en 1 y las columnas en 0. El intervalo excluye la columna final. Cuenta las columnas en puntos de código Unicode, como en Python. Tras compilar, selecciona un token para resaltar solo su intervalo o un diagnóstico para seleccionar el intervalo indicado. Al importar resultados, el documento abierto puede pertenecer a otro programa. Usa `lexical`, `syntax` o `semantic` para que Studio traduzca el nombre de la fase. El texto del mensaje lo proporciona el compilador.

La tabla también admite `"records":[{"name":"Point","fields":[{"name":"x","type":"int"}]}]` y `"functions":[{"name":"abs","returnType":"int","params":["x:int"]}]`.

## Adaptación a tu asignatura

Mantén los ficheros de entrega de la asignatura. Un adaptador puede escribir los de Studio en la misma carpeta. También puedes abrir directamente un fichero `.quartets`. Consulta el [analizador de notación prefija](../compilers/prefix/main.py), el [exportador de Lava](../compilers/lava/main.py) y la [biblioteca opcional de Python](../sdk/python/README.md#español).

## Versión 1 y prácticas

Si omites `protocolVersion`, los proyectos anteriores siguen funcionando. Studio rechaza las versiones incompatibles. Usa `requiredOutputs` para indicar los ficheros obligatorios cuando la compilación termina correctamente. Omítelo si un analizador sintáctico puede terminar sin generar salida. Una lista vacía en `tokens.json` indica que el analizador no encontró tokens. Si falta un fichero obligatorio, hay un fallo de integración. Si hay errores, Studio permite inspeccionar los resultados parciales y bloquea la ejecución.

Para ejecutar los ejemplos de Python desde el código fuente, ejecuta `python -m pip install quartet-studio==0.2.0 ply==3.11` en el entorno seleccionado. Prefix registra las reducciones y el árbol sintáctico con `Analysis`. Lava usa `Analysis.quartet` para exportar sus instrucciones y asociarlas a las líneas y sentencias del código fuente. Si omites `--out`, Lava genera los ficheros originales de la práctica sin usar el SDK.

Añade `"supportsLexer": true` solo si el compilador admite la opción adicional `--token` y genera `tokens.json` al finalizar correctamente el análisis léxico. Consulta [Prefix](../compilers/prefix/main.py) y [Lava](../compilers/lava/main.py). [Primer lexer](../compilers/first-lexer/main.py) ejecuta por defecto el análisis léxico. Su opción `--stage` es propia de Calc. El [Laboratorio de regex](../playgrounds/regex/main.py) construye las reglas de cadena de PLY a partir de una ficha `.mini`. Ignora espacios, tabulaciones y saltos de línea. En ese ejercicio las coincidencias deben limitarse a una línea.

Devuelve los tokens en orden y sin solapamientos. Puedes incluir la expresión regular en `rule` y el estilo en `style`. Studio aplica primero el estilo del token, después `tokenStyles` por tipo, luego la lista de palabras reservadas y, por último, un color según el tipo de token. Se admiten `keyword`, `identifier`, `number`, `string`, `operator`, `punctuation`, `comment`, `type` y `literal`. Studio muestra la regla que usó el analizador del alumno. El texto ignorado queda sin colorear. Conserva el intervalo original aunque el valor cambie, por ejemplo al convertir `0xFF` en `255`.

Los diagnósticos admiten una columna final exclusiva `col_end`. Si se omite, Studio selecciona el token correspondiente o un carácter. Al final de una línea, el margen indica la posición. Usa la línea cero si el error no tiene posición. La recuperación permite mostrar varios errores en el mismo análisis. Para incluir resultados propios, añade `"custom": [{"name":"AJSON","columns":["Ruta","Valor"],"rows":[["a.b","5"]]}]` a `tables.json`. Cada símbolo puede incluir el campo de texto `value`.

## Casos de prueba

Coloca [tests.json](../compilers/lava/tests.json) junto al manifiesto y vuelve a abrir el proyecto. Cada caso tiene un nombre y un texto fuente. Por defecto se espera un análisis correcto. Con `errors` se indican las fases de los errores esperados en orden. Usa `tokenTypes` para la secuencia de tokens, `reductions` para la traza exacta, `lexerOnly` para ejecutar solo el léxico y `output` para la salida exacta del intérprete, incluidos los saltos de línea. Cada prueba ejecuta el compilador de confianza con el texto guardado, sin modificar el editor. La primera diferencia se muestra como valor esperado ≠ valor obtenido.
