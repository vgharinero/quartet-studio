# Contributing to Quartet Studio

Questions, bug reports and contributions in English or Spanish are welcome. Start with the [English](docs/build.md) or [Spanish](docs/build.es.md) build guide. Report security issues privately using [SECURITY.md](SECURITY.md).

For a bug, include the platform, version, steps, expected result and a small synthetic example. Remove student names, coursework, credentials and machine-specific paths. For a new feature, explain the concept a student would learn and how to try it.

## Before opening a pull request

1. Create a branch. Keep changes focused and include a test or reproduction.
2. With JDK 25 and Maven 3.9, activate a Python 3.10+ virtual environment and run `python -m pip install -r requirements.txt ./sdk/python`.
3. Install the validator with `python -m pip install -r scripts/requirements.txt` and run `python scripts/test_protocol.py -v` with Node.js available. Run `python -m unittest discover -s sdk/python/tests -v` and `mvn -B -ntp -Dply=true -Dui=true clean package` from the repository root. On headless Linux use `xvfb-run -a` before Maven.
4. Update both resource bundles and guides when wording or behavior changes. For visual changes check both themes and languages, including a small window.
5. Keep generated artifacts, virtual environments and local run history out of Git.

The desktop application lives in `app`, the interpreter and file contracts in `core`, the lab projects in `compilers`, the regex worksheet in `playgrounds` and the optional SDK in `sdk/python`. The [plugin guide](docs/plugin-guide.md) explains optional outputs. Existing compilers should remain usable when new artifacts are introduced.

## En español

Puedes contribuir en español. Incluye un ejemplo mínimo sin datos de estudiantes, explica qué debería ocurrir y añade una prueba. Sigue la [guía de compilación](docs/build.es.md) y ejecuta las pruebas anteriores. Si cambia la interfaz, revisa los dos idiomas y los temas claro y oscuro. Consulta la [guía de integración](docs/plugin-guide.es.md) para ampliar los formatos de salida.
