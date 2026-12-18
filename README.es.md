# <img src="branding/quartet.svg" width="32" alt=""> Quartet Studio

[English](README.md) · **Español**

Diseña un lenguaje, inspecciona lo que genera tu compilador y ejecuta el resultado paso a paso. Quartet Studio es un entorno de escritorio en JavaFX para aprender a construir compiladores. Puedes empezar con un analizador léxico y añadir las demás fases a medida que avance el curso.

![El depurador se detiene en x = x + 1. El cuarteto ASSIGN cambia el valor de x de 1 a 2. La iteración anterior ha mostrado un 1 en la salida.](docs/images/workspace-es.png)

## Instalación para estudiantes

Consulta las [versiones de GitHub](https://github.com/vgharinero/quartet-studio/releases) y las [notas de la versión 0.1.0](docs/releases/v0.1.0.md). Cuando se publiquen los instaladores, elige el DEB para Linux x86-64, el MSI para Windows x64 o el DMG para Mac con Apple Silicon. Incluyen Java. Para los ejemplos necesitas Python 3.10 o posterior y PLY. Instala `ply==3.11` en un entorno virtual y selecciona su intérprete en **Preferencias → Compilador**. Si aún no hay instalador para tu equipo, compila desde el código fuente.

## Compilar desde el código fuente

Desde la raíz del repositorio, compila el proyecto con JDK 25 y Maven 3.9. Los tres ejemplos también requieren Python 3.10 o superior y PLY. En Linux, JavaFX necesita una sesión gráfica y GTK 3.20+. En Ubuntu, instala `python3-venv` si al crear el entorno virtual falta `ensurepip`.

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install -r requirements.txt ./sdk/python
mvn clean package
java -jar app/target/quartet-studio.jar
```

En Windows, crea el entorno con `py -m venv .venv` y actívalo en PowerShell con `.venv\Scripts\Activate.ps1`. El JAR incorpora JavaFX para la plataforma donde se genera. Compila en el sistema operativo en el que vayas a ejecutarlo.

En Linux o macOS también puedes ejecutar el JAR con `./scripts/run.sh`. Este comando busca Java en `JDK25_HOME`, `JAVA_HOME`, las instalaciones locales de Temurin 25 y el ejecutable de Java actual. Usa el entorno de Python del repositorio si está disponible.

Abre **Edición → Preferencias** con Ctrl+, (⌘, en macOS). Puedes probar los temas Sistema, Claro y Oscuro, configurar el editor y Python o ajustar la velocidad y los límites del depurador. Cancelar recupera la apariencia anterior. Sistema sigue los colores que detecta JavaFX. La cabecera integrada usa la función preliminar HeaderBar de JavaFX 25. macOS usa el menú del sistema. Para recuperar la barra nativa, activa **Usar la barra de título del sistema** y reinicia o ejecuta `java -Dquartet.nativeFrame=true -jar app/target/quartet-studio.jar`.

La pantalla de inicio ofrece tres ejemplos incluidos en el JAR. Cada uno abre su propio fichero fuente. Usa **Archivo → Abrir proyecto** para cambiar de proyecto o **Archivo → Cerrar proyecto** para volver al inicio. La primera vez que guardes un ejemplo incluido, **Guardar** te pedirá una ubicación.

**Depuración en la versión 0.1.0** · Pulsa **F1** para consultar la guía, **Mayús+F7** para ejecutar el analizador léxico si está disponible y **F7** para compilar.

- En **Lava**, pulsa el número de la línea 3 o sitúa el cursor en ella y pulsa **F9**. **F5** ejecuta hasta justo antes de esa línea. Vuelve a pulsar **F5** para continuar hasta la siguiente iteración. **F6** pausa y **Mayús+F5** reinicia. Al editar el código se borran los puntos de interrupción.
- **F8** ejecuta una sentencia. Si el compilador solo indica líneas, avanza una línea. **F10** ejecuta un cuarteto. El ámbar señala la ejecución y el verde, las variables modificadas. El contador mide cuartetos.
- Pulsa un símbolo en el editor y consulta las pestañas de tokens, árbol o cuartetos. También puedes elegir una fila o un nodo para localizar su origen. Los enlaces dependen de las posiciones que proporciona el compilador. Pulsa el número de errores para ver los diagnósticos.

La rueda del ratón con Ctrl (⌘ en macOS) cambia el tamaño del texto. La rueda dentada de la esquina inferior izquierda abre las preferencias. Studio recuerda las proporciones de los paneles y los cinco últimos proyectos.

Pulsa **Proyecto → Ver proyecto** para leer los ficheros del compilador sin ejecutarlo. En **Regex lab**, abre `main.py` para ver cómo Python construye el analizador léxico de PLY con tus reglas. Tras compilar, abre **Última ejecución** para comparar la entrada guardada (`source.mini`) con `tokens.json`, el registro y los posibles errores. Aunque edites el texto, seguirás viendo la entrada que usaste al compilar.

**¿Ya tienes cuartetos?** Puedes omitir los pasos de Python. Pulsa **Abrir .quartets…**, elige [loops.quartets](core/src/main/resources/examples/loops.quartets) y pulsa **Ejecutar**. Verás un `5` en la salida. Modifica las instrucciones y pulsa **Validar** para comprobarlas de nuevo.

## Tres prácticas para empezar

1. **Dale color al código.** Abre **Regex lab** y pulsa **Compilar**. Las líneas anteriores a `---` son reglas de PLY. Debajo está el texto de prueba. Al principio, `score2` genera dos tokens. Cambia la primera regla a `WORD = [a-zA-Z][a-zA-Z0-9]*` y vuelve a compilar. ¿Cuántos tokens genera ahora? Escribe `@` debajo del separador y selecciona el diagnóstico para localizar el carácter.

   Prueba a sustituir `0xFF` por `0xkl`. Con las reglas originales, ambos textos generan un `NUMBER` (`0`) seguido de un `WORD` (`xFF` o `xkl`). Pasa el ratón sobre cada token para ver la regla que lo ha reconocido. El analizador léxico no tiene una regla para los literales hexadecimales, así que ninguno de los dos textos provoca un error.

2. **Explora el análisis sintáctico.** Elige **Prefix** y compila [la expresión](compilers/prefix/example.prefix) `+ 3 * 4 5`. Cada operador precede a sus operandos, por lo que equivale a `3 + (4 * 5)`. Selecciona la fila `TIMES` en **Tokens** para resaltar solo `*`. Compara el árbol sintáctico con las reducciones y sus valores intermedios, 20 y 23. Elimina el último operando y vuelve a compilar. El analizador detectará un error. En esta práctica no se genera código ejecutable.
3. **Sigue un salto condicional.** Elige **Lava** para abrir [el programa de ejemplo](compilers/lava/example.lava). Pulsa **Compilar** y después **F10**. Observa la línea de código, el cuarteto y la variable que cambia. Intenta predecir la salida antes de pulsar **Ejecutar**. Deberías ver `1, 2, 3, 3` en líneas separadas. Cambia `false` por `true` y vuelve a compilar. ¿Por qué cambia la última línea?

![Las reglas de PLY y sus coincidencias en el editor y la tabla de tokens](docs/images/regex-es.png)

**Análisis léxico** ejecuta solo el analizador léxico de Prefix o Lava. Al editar el texto se borran los resultados anteriores. Pasa el ratón sobre un token para ver la regla que lo reconoció, si está disponible. **Proyecto → Ejecutar pruebas** ejecuta los casos guardados en el proyecto sin modificar el editor.

Puedes cambiar de idioma en la barra de estado sin reiniciar la ejecución. Selecciona **Ver → Reducir movimiento** para desactivar las transiciones. Los mensajes de cada compilador conservan el idioma que haya elegido su autor.

## Conecta tu compilador

Desarrolla el compilador en tu editor habitual. Pulsa **Abrir compiler.json…** y selecciona ese fichero dentro de la carpeta del proyecto. Con **Archivo → Abrir código fuente…** puedes elegir un fichero fuente filtrado por la extensión de tu lenguaje. **Compilar** ejecuta el compilador directamente desde su carpeta. Basta con guardar los cambios y volver a compilar. Para consultar resultados sin ejecutar el compilador, pulsa **Importar resultados** y elige un fichero de salida. Studio lee también los demás resultados de esa carpeta.

Compila únicamente proyectos de confianza. Se ejecutan con los permisos de tu cuenta. Cada ejecución guarda una copia del código y los resultados en `~/.quartet-studio/history/`. Puedes borrar las carpetas de las ejecuciones que ya no necesites.

- [Guía de integración y ficheros de ejemplo](docs/plugin-guide.es.md)
- [Formato de los cuartetos](shared/quartet-format.es.md)
- [Biblioteca opcional de Python](sdk/python/README.md#español)

## Instaladores

Tras compilar, ejecuta `python scripts/package.py` en cada sistema de destino con el JDK 25. Genera un instalador en `app/target/installers` con Java incluido. En Linux se usa DEB con fakeroot, en macOS DMG y en Windows MSI con WiX. Los ejemplos necesitan Python y PLY. Si abres Studio desde el escritorio, configura `QUARTET_PYTHON` con la ruta al intérprete de tu entorno. Los instaladores de desarrollo no están firmados.

## Estado del proyecto

La versión 0.1.0 es una primera versión para uso docente. El compilador de Lava genera código ejecutable para un subconjunto del lenguaje con tipos escalares, condicionales y bucles. Los registros y las funciones se limitan al análisis semántico. El intérprete comparte el espacio de variables entre llamadas. Por defecto, el depurador se detiene al alcanzar los 10 000 pasos y el compilador dispone de 10 segundos por ejecución.

Ejecuta `mvn test` para probar el código Java o `mvn -Dply=true test` con el entorno de Python activo para incluir los compiladores de ejemplo. Añade `-Dui=true` en una sesión gráfica para probar la interfaz de JavaFX. La biblioteca tiene [pruebas independientes](sdk/python/README.md#español).

El proyecto nació de la experiencia docente en Procesadores del Lenguaje y Compiladores en la Universidad Carlos III de Madrid. Cada curso puede definir su propio lenguaje, sus reglas semánticas y sus criterios de evaluación.

## Comunidad

[Contribuir](CONTRIBUTING.md) · [Seguridad](SECURITY.md) · [Cambios](CHANGELOG.md) · [Licencia MIT](LICENSE) · [Licencias de terceros](THIRD_PARTY.md)
