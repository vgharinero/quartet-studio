# <img src="branding/quartet.svg" width="32" alt=""> Quartet Studio

[![Desktop builds](https://github.com/vgharinero/quartet-studio/actions/workflows/desktop.yml/badge.svg?branch=main)](https://github.com/vgharinero/quartet-studio/actions/workflows/desktop.yml)
[![JDK 25](https://img.shields.io/badge/JDK-25-6355ae)](docs/build.es.md)
[![PyPI](https://img.shields.io/pypi/v/quartet-studio)](https://pypi.org/project/quartet-studio/)
[![Python 3.10+](https://img.shields.io/badge/python-3.10%2B-3273aa)](sdk/python/README.md#español)
[![MIT](https://img.shields.io/badge/license-MIT-e87722)](LICENSE)

[English](README.md) · **Español** · **[0.2.0 · Versión preliminar para docencia](docs/releases/v0.2.0.md)**

**Desarrolla tu compilador en tu IDE y descubre cómo funciona en Quartet Studio.** Prueba un programa escrito en el lenguaje que estás diseñando, identifica la regla que ha reconocido cada token o ejecuta paso a paso las instrucciones que genera tu compilador.

[Última versión publicada](https://github.com/vgharinero/quartet-studio/releases/latest) · [Guía de uso](app/README.es.md) · [Preparar una práctica](docs/plugin-guide.es.md) · [Usar el SDK de Python](sdk/python/README.md#español) · [Compilar desde el código fuente](docs/build.es.md)

![Lava en pausa en x = x + 1. El cuarteto ASSIGN cambia x de 1 a 2. En la iteración anterior se imprimió 1.](docs/images/workspace-es.png)

## ¿Qué se escribe en el editor?

Abre **Primer lexer** y pulsa **F7**. En el editor verás [un programa en Calc](compilers/first-lexer/example.calc). Selecciona `score2` en **Tokens**. ¿Por qué forma parte del identificador el dígito final?

| Dónde mirar | Qué encontrarás |
| --- | --- |
| Editor de Studio | `score2 = score + 1` es la entrada de tu analizador léxico. |
| [lexer.py](compilers/first-lexer/lexer.py) | La regla de PLY `t_ID = r"[a-zA-Z_][a-zA-Z_0-9]*"` admite dígitos a partir del segundo carácter. |
| [main.py](compilers/first-lexer/main.py) | El SDK de Python registra la posición y la longitud de cada token y guarda los resultados. |
| Tabla de tokens de Studio | Un único `ID` de seis caracteres. Sustituye `+` por `@` y vuelve a pulsar **F7** para ver el error léxico. Prueba con `007`. PLY lo convierte en `7` y el SDK conserva la longitud original de tres caracteres. |

Sin cambiar de programa, elige **Sintaxis**, **Semántica** y **Cuartetos**. Pulsa **F7** en cada fase. Al ejecutar con **F5**, Calc imprime el último valor asignado, `43`. [Recorre las cuatro fases](app/README.es.md#calc).

## ¿Tengo que usar PLY?

Los cuatro ejemplos de la aplicación usan [PLY (Python Lex-Yacc)](https://github.com/dabeaz/ply), creado por [David Beazley](https://www.dabeaz.com/), e incluyen el [SDK de Python](sdk/python/README.md#español). En tu compilador puedes usarlo para exportar resultados y generar instrucciones con comprobación de tipos. Tú defines las reglas léxicas, la gramática y las comprobaciones semánticas.

**Puedes implementar el [protocolo de ficheros](docs/plugin-guide.es.md) en cualquier lenguaje.** Abre `compiler.json` para indicar a Studio qué script de Python o ejecutable debe lanzar. Al pulsar **F7**, Studio guarda el texto del editor, pasa al compilador la ruta del fichero y una carpeta de salida nueva y valida los resultados. Si ya tienes un compilador, quizá necesites un pequeño adaptador.

![F7 pasa el programa de Calc a tu compilador. Studio muestra los tokens y, si hay cuartetos, F5 ejecuta el programa e imprime 43.](docs/images/compiler-flow-es.png)

Puedes empezar con una sola fase. Studio muestra los resultados que genera tu compilador. Al editar el código se borra el resaltado anterior.

| Fase | Ficheros que genera tu compilador | Qué puedes explorar en Studio |
| --- | --- | --- |
| Análisis léxico | `tokens.json` | Posiciones, valores y reglas de los tokens en [Primer lexer](compilers/first-lexer/) |
| Análisis sintáctico | `tree.json`, `reductions.json` | Cómo se obtiene `23` a partir de `+ 3 * 4 5` en [Prefix](compilers/prefix/) |
| Análisis semántico | `tables.json` | Símbolos, tipos, ámbitos y tablas propias de la práctica |
| Cualquier fase | `errors.json` | Diagnósticos vinculados al código fuente |
| Generación de código | `quartets.quartets` y, opcionalmente, `lines.json` y `statements.json` | Puntos de interrupción, ejecución paso a paso, memoria y salida en [Lava](compilers/lava/) |

El intérprete solo ejecuta [cuartetos compatibles](shared/quartet-format.es.md). **Importar resultados** permite consultar ficheros guardados sin lanzar el compilador. Con **Abrir .quartets** puedes ejecutar instrucciones sin Python. Ejecuta solo compiladores de confianza, ya que tienen los permisos de tu cuenta.

**¿Y los ficheros `.mini`?** El [Laboratorio de regex](playgrounds/regex/) tiene editores independientes para las reglas y el texto de prueba. Selecciona una regla para resaltar sus coincidencias o un token para ver qué regla lo ha reconocido. Guarda ambas secciones en una ficha separadas por `---`. Su script de Python convierte esos patrones en reglas de PLY. Este formato es exclusivo de ese ejercicio.

## Contenido del repositorio

- [Aplicación de escritorio](app/README.es.md) y [núcleo en Java](core/) — interfaz JavaFX, ejecución de proyectos, lectura de resultados e intérprete de cuartetos.
- [SDK de Python](sdk/python/README.md#español) — paquete `quartet-studio`. Usa `Analysis` para exportar resultados y `Program` para generar cuartetos con comprobación de tipos.
- [Ejemplos](compilers/) y [laboratorios](playgrounds/) — proyectos que puedes adaptar a tu asignatura.

El proyecto nació de la experiencia docente en Procesadores del Lenguaje y Compiladores en la Universidad Carlos III de Madrid. Cada curso puede definir su propio lenguaje, sus reglas semánticas y sus criterios de evaluación.

**¿Utilizas otras herramientas?** Prueba el [analizador léxico de JavaScript](compilers/words-js/) y comprueba los resultados con el [validador independiente y los esquemas v1](shared/protocol/README.es.md). Consulta los [límites actuales](app/README.es.md#límites).

[Contribuir](CONTRIBUTING.md) · [Seguridad](SECURITY.md) · [Cambios](CHANGELOG.md) · [Licencia MIT](LICENSE) · [Licencias de terceros](THIRD_PARTY.md)
