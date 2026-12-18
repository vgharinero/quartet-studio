#!/bin/sh
# Start the desktop JAR without changing the Java version used by other projects.
set -eu
cd "$(dirname "$0")/.."
jar=app/target/quartet-studio.jar
if [ ! -f "$jar" ]; then
    echo "Build Quartet Studio with JDK 25 and mvn clean package first." >&2
    exit 1
fi
if [ -z "${QUARTET_PYTHON:-}" ] && [ -x .venv/bin/python ]; then
    export QUARTET_PYTHON="$PWD/.venv/bin/python"
fi
for java in "${JDK25_HOME:-}/bin/java" "${JAVA_HOME:-}/bin/java" "$HOME"/.local/opt/temurin-25*/bin/java java; do
    if "$java" -version 2>&1 | grep -Eq 'version "(2[5-9]|[3-9][0-9])([.]|")'; then
        exec "$java" -jar "$jar" "$@"
    fi
done
echo "Set JDK25_HOME to a JDK 25 installation." >&2
exit 1
