# Quartet Studio · Guía de la aplicación

[English](README.md) · [Español](README.es.md) · [Inicio](../README.es.md)

Esta guía corresponde a [Quartet Studio 0.2.0](../docs/releases/v0.2.0.md).

## Prepara los ejemplos

[Descarga la última versión publicada](https://github.com/vgharinero/quartet-studio/releases/latest) o [compila desde el código fuente](../docs/build.es.md). El DEB para Linux x86-64, el MSI para Windows x64 y el DMG para Mac con Apple Silicon incluyen Java. Los instaladores de prueba están sin firmar.

**¿Ya tienes cuartetos?** Puedes omitir los pasos de Python. Pulsa **Abrir .quartets…**, elige [loops.quartets](../core/src/main/resources/examples/loops.quartets) y pulsa **Ejecutar**. Verás un `5` en la salida. Modifica las instrucciones y pulsa **Validar** para comprobarlas de nuevo.

Los ejemplos requieren Python 3.10 o posterior y PLY. Studio incluye el código del SDK que necesitan. Si ya creaste el entorno al compilar la aplicación, pasa directamente a seleccionar el intérprete.

**Linux / macOS**

```sh
python3 -m venv .venv
.venv/bin/python -m pip install ply==3.11
```

**Windows**

```powershell
py -m venv .venv
.\.venv\Scripts\python.exe -m pip install ply==3.11
```

En **Edición → Preferencias → Compilador**, selecciona el ejecutable de Python de la segunda línea del bloque correspondiente. También puedes asignar su ruta completa a `QUARTET_PYTHON`.

## Primer lexer · ¿Qué ha reconocido la regla?

1. Abre **Primer lexer**. El editor contiene [example.calc](../compilers/first-lexer/example.calc). Pulsa **F7** para ejecutar el analizador léxico y **F1** para consultar la guía.
2. Selecciona la fila de `score2` en **Tokens**. Se resaltan solo esos seis caracteres. Pasa el ratón sobre el token para ver la expresión regular.
3. En **Proyecto → Ver proyecto**, consulta las reglas de PLY en [lexer.py](../compilers/first-lexer/lexer.py) y las llamadas al SDK en [main.py](../compilers/first-lexer/main.py). **Última ejecución** muestra la copia de `source.calc`, `tokens.json` y la consola del compilador.
4. Sustituye `+` por `@`. Desaparece el resaltado anterior. Pulsa **F7** y selecciona el diagnóstico. El analizador se salta el carácter erróneo y reconoce el `1`. Prueba ahora con `007`. Su valor es `7`, pero se resaltan los tres caracteres.

![Al elegir score2 en Tokens se resalta un único identificador](../docs/images/lexer-es.png)

## Calc

Recupera `score = 42` y `score2 = score + 1`. En **Primer lexer**, el menú junto al nombre del proyecto permite elegir hasta dónde llega el compilador. Al cambiar de fase se conserva el código y se borran los resultados anteriores. Pulsa **F7** después de cada cambio.

| Fase | Qué puedes probar | Dónde se implementa |
| --- | --- | --- |
| 1 · Léxico | Selecciona `score2` para localizar el token. | [lexer.py](../compilers/first-lexer/lexer.py) |
| 2 · Sintaxis | Busca el `+` en el árbol, elimina el `1` y observa el error sintáctico. Vuelve a escribir el `1`. | [grammar.py](../compilers/first-lexer/grammar.py) |
| 3 · Semántica | Prueba `score2 = missing + 1` en la segunda línea. La sintaxis es correcta, pero falta una asignación previa a `missing`. Recupera `score`. | [semantics.py](../compilers/first-lexer/semantics.py) |
| 4 · Cuartetos | Pulsa **F10** dos veces. El temporal contiene `43` antes de asignarlo a `score2`. Pulsa **F5** para imprimir el último valor asignado. | [codegen.py](../compilers/first-lexer/codegen.py) |

Calc admite asignaciones y sumas de enteros. Las pruebas guardadas del proyecto cubren el análisis léxico. El selector de fases pertenece al ejemplo incluido. Si abres una copia local, `main.py` ejecuta por defecto el analizador léxico. Consulta la [guía de integración](../docs/plugin-guide.es.md) para cambiar la fase predeterminada.

Usa **Archivo → Abrir proyecto** para cambiar de proyecto o **Archivo → Cerrar proyecto** para volver al inicio. La primera vez que guardes un ejemplo incluido, **Guardar** te pedirá una ubicación.

## Compara dos programas

Con un proyecto abierto, usa **Archivo → Nuevo fichero fuente** o **Abrir código fuente…**. Puedes elegir varios ficheros a la vez. Cada pestaña conserva sus cambios, la fase de Calc, los resultados y el estado del depurador. **F7** analiza solo el programa activo. Un punto junto al nombre indica cambios sin guardar.

Prueba a compilar el ejemplo de Calc en la fase de semántica. En otra pestaña, escribe `score2 = missing + 1` y pulsa **F7**. Vuelve a la primera con **Ctrl+Tab** para comparar el resultado con el del programa válido.

- **Ctrl+N**, **Ctrl+O** y **Ctrl+W** crean, abren y cierran ficheros. **Ctrl+Mayús+W** cierra el proyecto.
- **Ctrl+F** busca texto literal en el editor activo. Usa **Intro** y **Mayús+Intro** para avanzar y retroceder, y **Esc** para volver al editor.
- En macOS usa **⌘** para las acciones de fichero y la búsqueda. **Ctrl+Tab** y **Ctrl+Mayús+Tab** cambian de pestaña en todas las plataformas.

## Prefix y Lava · Del análisis sintáctico a la ejecución

**Explora el análisis sintáctico.** Elige **Prefix** y compila [la expresión](../compilers/prefix/example.prefix) `+ 3 * 4 5`. Cada operador precede a sus operandos, por lo que equivale a `3 + (4 * 5)`. Selecciona la fila `TIMES` en **Tokens** para resaltar solo `*`. En **Árbol sintáctico**, alterna entre **Diagrama** y **Esquema**. Selecciona un nodo con posición para localizarlo en el código. En **Reducciones**, busca el paso que calcula `4 * 5` y el que suma `3` al resultado. ¿Por qué aparece `20` antes que `23`? Elimina el último operando y vuelve a compilar. El analizador detectará un error. En esta práctica no se genera código ejecutable.

**Sigue un salto condicional.** Elige **Lava** para abrir [el programa de ejemplo](../compilers/lava/example.lava). Pulsa **Compilar** y después **F10**. Observa la línea de código, el cuarteto y la variable que cambia. Intenta predecir la salida antes de pulsar **Ejecutar**. Deberías ver `1, 2, 3, 3` en líneas separadas. Cambia `false` por `true` y vuelve a compilar. ¿Por qué cambia la última línea?

**Análisis léxico** ejecuta solo el analizador léxico de Prefix o Lava. Al editar el texto se borran los resultados anteriores. Pasa el ratón sobre un token para ver la regla que lo reconoció, si está disponible. **Proyecto → Ejecutar pruebas** ejecuta los casos guardados en el proyecto sin modificar el editor.

**Depuración** · Pulsa **F1** para consultar la guía, **Mayús+F7** para ejecutar el analizador léxico si está disponible y **F7** para compilar.

- En **Lava**, pulsa el número de la línea 3 o sitúa el cursor en ella y pulsa **F9**. **F5** ejecuta hasta justo antes de esa línea. Vuelve a pulsar **F5** para continuar hasta la siguiente iteración. **F6** pausa y **Mayús+F5** reinicia. Al editar el código se borran los puntos de interrupción.
- **F8** ejecuta una sentencia. Si el compilador solo indica líneas, avanza una línea. **F10** ejecuta un cuarteto. El ámbar señala la ejecución y el verde, las variables modificadas. El contador mide cuartetos.
- Pulsa un símbolo en el editor y consulta las pestañas de tokens, árbol o cuartetos. También puedes elegir una fila o un nodo para localizar su origen. Los enlaces dependen de las posiciones que proporciona el compilador. Pulsa el número de errores para ver los diagnósticos.

## Ejercicio opcional · Laboratorio de regex

Abre **Laboratorio de regex** en la pantalla de inicio. Solo este ejercicio usa [una ficha `.mini`](../playgrounds/regex/example.mini). Escribe una regla `TOKEN = expresión regular` por línea en **Reglas léxicas** y prueba el ejemplo en **Texto de prueba**. El fichero guarda una línea oculta `---` entre ambos. La numeración coincide con la ficha guardada. [El script del laboratorio](../playgrounds/regex/main.py) construye el analizador léxico de PLY con esos patrones. Pulsa **F7** para probarlos.

Tras pulsar **Probar reglas**, selecciona la regla `WORD` para resaltar todas sus coincidencias. Selecciona un token para localizar tanto el texto reconocido como su regla.

La primera regla divide `score2` en `score` y `2`. Sustitúyela por `WORD = [a-zA-Z][a-zA-Z0-9]*` y vuelve a probar. ¿Qué filas han cambiado?

![Las reglas de PLY y sus coincidencias en el editor y la tabla de tokens](../docs/images/regex-es.png)

Prueba a sustituir `0xFF` por `0xkl`. Con las reglas originales, ambos textos generan un `NUMBER` (`0`) seguido de un `WORD` (`xFF` o `xkl`). Pasa el ratón sobre cada token para ver la regla que lo ha reconocido. El analizador léxico no tiene una regla para los literales hexadecimales, así que ninguno de los dos textos provoca un error.

## Conecta tu compilador

Desarrolla el compilador en tu editor habitual. Pulsa **Abrir compiler.json…** y selecciona ese fichero dentro de la carpeta del proyecto. Con **Archivo → Abrir código fuente…** puedes elegir un fichero fuente filtrado por la extensión de tu lenguaje. **Compilar** ejecuta el compilador directamente desde su carpeta. Basta con guardar los cambios y volver a compilar. Para consultar resultados sin ejecutar el compilador, pulsa **Importar resultados** y elige un fichero de salida. Studio lee también los demás resultados de esa carpeta.

Compila únicamente proyectos de confianza. Se ejecutan con los permisos de tu cuenta. Cada ejecución guarda una copia del código y los resultados en `~/.quartet-studio/history/`. Puedes borrar las carpetas de las ejecuciones que ya no necesites.

- [Guía de integración y ficheros de ejemplo](../docs/plugin-guide.es.md)
- [Formato de los cuartetos](../shared/quartet-format.es.md)
- [Biblioteca opcional de Python](../sdk/python/README.md#español)

Si el compilador falla, consulta **Consola del compilador**. Cuando una traza de Python contiene un enlace a un fichero del proyecto, púlsalo para ver la línea en el inspector de solo lectura. Corrige el compilador en tu IDE y vuelve a pulsar **F7**. En **Proyecto → Ejecutar pruebas**, compara el resultado esperado con el obtenido si falla un caso.

## Preferencias

Abre **Edición → Preferencias** con Ctrl+, (⌘, en macOS). Puedes probar los temas Sistema, Claro y Oscuro, configurar el editor y Python o ajustar la velocidad y los límites del depurador. Cancelar recupera la apariencia anterior. Sistema sigue los colores que detecta JavaFX. La cabecera integrada usa la función preliminar HeaderBar de JavaFX 25. macOS usa el menú del sistema. Para recuperar la barra nativa, activa **Usar la barra de título del sistema** y reinicia o ejecuta `java -Dquartet.nativeFrame=true -jar app/target/quartet-studio.jar`.

La rueda del ratón con Ctrl (⌘ en macOS) cambia el tamaño del texto. La rueda dentada de la esquina inferior derecha abre las preferencias. Studio recuerda las proporciones de los paneles y los cinco últimos proyectos.

Puedes cambiar de idioma en la barra de estado sin reiniciar la ejecución. Selecciona **Ver → Reducir movimiento** para desactivar las transiciones. Los mensajes de cada compilador conservan el idioma que haya elegido su autor.

## Límites

La versión 0.2.0 es una versión preliminar para uso docente. El compilador de Lava genera código ejecutable para un subconjunto del lenguaje con tipos escalares, condicionales y bucles. Los registros y las funciones se limitan al análisis semántico. El intérprete comparte el espacio de variables entre llamadas. Por defecto, el depurador se detiene al alcanzar los 10 000 pasos y el compilador dispone de 10 segundos por ejecución.
