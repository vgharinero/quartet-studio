# Words · JavaScript

[English](#english) · [Español](#español)

## English

This [Node.js lexer](main.mjs) writes the same token and diagnostic files as a PLY project. It needs no npm packages. On Linux and macOS with `node` on the application’s PATH, open [compiler.json](compiler.json) and press **F7**. On Windows, or to review results offline, run this command from the repository root with a fresh output folder.

```sh
node compilers/words-js/main.mjs compilers/words-js/example.words --out words-run
```

In Studio, choose **Import results** and select `words-run/tokens.json`. Imported reports lack a source snapshot, so source highlighting is available only for a project run. Try `🌍hola`. The emoji generates one diagnostic and `hola` starts in column 1. [Check the files](../../shared/protocol/README.md).

## Español

Este [analizador léxico de Node.js](main.mjs) genera los mismos ficheros de tokens y diagnósticos que un proyecto PLY. No requiere paquetes de npm. En Linux y macOS, si la aplicación encuentra `node` en el PATH, abre [compiler.json](compiler.json) y pulsa **F7**. En Windows o para revisar los resultados sin ejecutar el proyecto en Studio, usa el comando anterior desde la raíz del repositorio con una carpeta de salida nueva.

En Studio, pulsa **Importar resultados** y selecciona `words-run/tokens.json`. Los resultados importados carecen de copia del código fuente, así que el resaltado solo está disponible al ejecutar el proyecto. Prueba `🌍hola`. El emoji produce un diagnóstico y `hola` empieza en la columna 1. [Comprueba los ficheros](../../shared/protocol/README.es.md).
