# Security

Use the latest preview and include the exact commit or release in reports. Security fixes are developed on `main`.

## Trust boundary

A compiler project can run Python or another local executable with your account permissions. The trust prompt and time limit do not sandbox it. Inspect code before running it, including dependencies and local virtual environments. Use an isolated environment for unfamiliar submissions. Importing result files lets you review a compiler's output without starting its executable.

Source snapshots, diagnostics and logs are stored in `~/.quartet-studio/history/`. Treat them as private student data. Review any attachments before sharing them.

## Reporting

Use [GitHub private vulnerability reporting](https://github.com/vgharinero/quartet-studio/security/advisories/new) when enabled. If unavailable, contact the [maintainer](https://github.com/vgharinero) privately or open an issue requesting a private contact channel without including technical details. Include the OS, version, impact and minimal reproduction in the private report. Never post credentials or identifiable coursework.

## En español

Los proyectos pueden ejecutar programas con tus permisos. Revisa su código antes de ejecutarlo y utiliza un entorno aislado para entregas desconocidas. Trata el historial local como información privada. Comunica las vulnerabilidades por un canal privado y evita incluir datos del alumnado.
