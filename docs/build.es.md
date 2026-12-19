# Compilar desde el código fuente

[English](build.md) · [Español](build.es.md) · [Inicio](../README.es.md)

Desde la raíz del repositorio, compila el proyecto con JDK 25 y Maven 3.9. Los ejemplos de PLY también requieren Python 3.10 o superior y PLY. En Linux, JavaFX necesita una sesión gráfica y GTK 3.20+. En Ubuntu, instala `python3-venv` si al crear el entorno virtual falta `ensurepip`.

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install -r requirements.txt ./sdk/python
mvn clean package
java -jar app/target/quartet-studio.jar
```

En Windows, crea el entorno con `py -m venv .venv` y actívalo en PowerShell con `.venv\Scripts\Activate.ps1`. El JAR incorpora JavaFX para la plataforma donde se genera. Compila en el sistema operativo en el que vayas a ejecutarlo.

En Linux o macOS también puedes ejecutar el JAR con `./scripts/run.sh`. Este comando busca Java en `JDK25_HOME`, `JAVA_HOME`, las instalaciones locales de Temurin 25 y el ejecutable de Java actual. Usa el entorno de Python del repositorio si está disponible.

## Ejecutar las pruebas

Ejecuta `mvn test` para probar el código Java o `mvn -Dply=true test` con el entorno de Python activo para incluir los compiladores de ejemplo. Añade `-Dui=true` en una sesión gráfica para probar la interfaz de JavaFX. La biblioteca tiene [pruebas independientes](../sdk/python/README.md#español).

```sh
python -m unittest discover -s sdk/python/tests
mvn -B -ntp -Dply=true -Dui=true clean package
```

En Linux sin escritorio, antepón `xvfb-run -a` al comando de Maven.

## Instaladores

Tras compilar, ejecuta `python scripts/package.py` en cada sistema de destino con el JDK 25. Genera un instalador en `app/target/installers` con Java incluido. En Linux se usa DEB con fakeroot, en macOS DMG y en Windows MSI con WiX. Los ejemplos necesitan Python y PLY. Si abres Studio desde el escritorio, configura `QUARTET_PYTHON` con la ruta al intérprete de tu entorno. Los instaladores de desarrollo no están firmados.

Usa `python scripts/package.py --test` para comprobar que la aplicación empaquetada arranca. Consulta las [comprobaciones de publicación](releasing.md).
