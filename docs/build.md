# Build from source

[English](build.md) · [Español](build.es.md) · [Home](../README.md)

Build from the repository root with JDK 25 and Maven 3.9. The PLY examples also need Python 3.10+ and PLY. On Linux, JavaFX needs a graphical session and GTK 3.20+. On Ubuntu, install `python3-venv` if creating a virtual environment fails because `ensurepip` is missing.

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install -r requirements.txt ./sdk/python
mvn clean package
java -jar app/target/quartet-studio.jar
```

On Windows, create the environment with `py -m venv .venv` and activate it in PowerShell with `.venv\Scripts\Activate.ps1`. The JAR includes JavaFX for the build platform. Build on the operating system where you plan to run it.

On Linux or macOS, `./scripts/run.sh` also launches the built JAR. It checks `JDK25_HOME`, `JAVA_HOME`, local Temurin 25 installations and the current Java executable. It uses the repository’s Python environment when available.

## Run the tests

Run `mvn test` for Java tests or `mvn -Dply=true test` to include the starter projects and playground with the Python environment active. Add `-Dui=true` in a graphical session to test the JavaFX workspace. The SDK has [separate tests](../sdk/python/README.md).

```sh
python -m unittest discover -s sdk/python/tests
mvn -B -ntp -Dply=true -Dui=true clean package
```

On headless Linux, prefix the Maven command with `xvfb-run -a`.

## Installers

After building, run `python scripts/package.py` on each target OS with JDK 25. It writes an installer with a bundled Java runtime to `app/target/installers`. Linux uses DEB with fakeroot, macOS uses DMG and Windows uses MSI with WiX. The examples need Python and PLY. In Settings → Compiler, choose a Python executable or point `QUARTET_PYTHON` at your environment’s interpreter. Development installers are unsigned.

Use `python scripts/package.py --test` to launch the packaged app as a smoke test. See [release checks](releasing.md).
