# Comprueba la integración de un compilador

[English](README.md) · **Español** · [Protocolo de ficheros](../../docs/plugin-guide.es.md) · [Esquemas JSON v1](v1/)

El [validador independiente](../../scripts/validate.py) comprueba la definición de un proyecto o los resultados de una ejecución. Lee los ficheros locales sin importar ni lanzar el compilador y sin ejecutar las instrucciones del alumnado. Solo esta herramienta requiere `jsonschema`. El SDK carece de dependencias en tiempo de ejecución.

Desde la raíz del repositorio, instala el validador en un entorno con Python 3.10 o posterior y comprueba el manifiesto y la definición de las pruebas.

```sh
python -m pip install -r scripts/requirements.txt
python scripts/validate.py --project compilers/first-lexer
```

Para generar un ejemplo, el **primer** comando ejecuta el compilador de confianza de Calc y requiere PLY y el [SDK](../../sdk/python/README.md#español). El **segundo** comprueba los ficheros guardados. Para revisar las entregas del alumnado, usa solo el segundo con las rutas correspondientes.

```sh
python compilers/first-lexer/main.py compilers/first-lexer/example.calc --stage codegen --out calc-run
python scripts/validate.py calc-run --project compilers/first-lexer --source compilers/first-lexer/example.calc
```

- Usa una carpeta de salida nueva por ejecución. Para una ejecución de Studio, utiliza la carpeta del historial y su copia `source.calc`. Omite `--project` para comprobar solo los resultados o `--source` si no tienes la copia exacta del código.
- Para comprobar solo la fase léxica de un compilador completo, añade `--token`. Si el análisis termina correctamente, debe existir `tokens.json` aunque contenga una lista vacía.
- El código **0** indica que los ficheros son válidos, incluso si describen errores del programa del estudiante. El **1** indica un formato incorrecto o una incoherencia. El **2** indica un uso incorrecto del comando.
- Se comprueban la estructura JSON, los ficheros obligatorios, las posiciones, el orden de los tokens, la anchura de las tablas, las instrucciones, el número de campos, las etiquetas y la correspondencia con el código fuente. Studio comprueba los operandos y la ejecución. La validación no determina si el compilador implementa correctamente el lenguaje.

Para ver un ejemplo sin PLY, consulta el [analizador léxico de JavaScript](../../compilers/words-js/). El comando `python scripts/test_protocol.py -v` prueba el validador y genera resultados con los compiladores de ejemplo del repositorio. Esas pruebas sí los ejecutan.
