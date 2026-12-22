# <img src="branding/quartet.svg" width="32" alt=""> Quartet Studio

[![Desktop builds](https://github.com/vgharinero/quartet-studio/actions/workflows/desktop.yml/badge.svg?branch=main)](https://github.com/vgharinero/quartet-studio/actions/workflows/desktop.yml)
[![JDK 25](https://img.shields.io/badge/JDK-25-6355ae)](docs/build.md)
[![PyPI](https://img.shields.io/pypi/v/quartet-studio)](https://pypi.org/project/quartet-studio/)
[![Python 3.10+](https://img.shields.io/badge/python-3.10%2B-3273aa)](sdk/python/README.md)
[![MIT](https://img.shields.io/badge/license-MIT-e87722)](LICENSE)

**English** · [Español](README.es.md) · **[0.2.0 teaching preview](docs/releases/v0.2.0.md)**

**Build a compiler in your IDE. See what it does in Quartet Studio.** Test a program in the language you’re designing, trace a highlighted token back to a lexer rule, or step through the instructions your compiler generated.

[Latest public release](https://github.com/vgharinero/quartet-studio/releases/latest) · [Desktop guide](app/README.md) · [Set up a course](docs/plugin-guide.md) · [Use the Python SDK](sdk/python/README.md#english) · [Build from source](docs/build.md)

![Lava paused on x = x + 1. The ASSIGN quartet changes x from 1 to 2, and the previous iteration printed 1.](docs/images/workspace-en.png)

## What goes in the editor?

Open **First lexer** and press **F7**. The editor contains [a program in Calc](compilers/first-lexer/example.calc). Select `score2` in **Tokens**. Why does the digit belong to the identifier?

| Where to look | What you’ll find |
| --- | --- |
| Studio’s editor | `score2 = score + 1` is the input to your lexer. |
| [lexer.py](compilers/first-lexer/lexer.py) | The PLY rule `t_ID = r"[a-zA-Z_][a-zA-Z_0-9]*"` allows digits after the first character. |
| [main.py](compilers/first-lexer/main.py) | The Python SDK records the matched span and writes the results. |
| Studio’s token table | One `ID` spanning all six characters. Replace `+` with `@` and press **F7** again to see the lexer’s error. Try `007`. PLY converts it to `7` and the SDK preserves the original three-character span. |

Keep the program open. Choose **Parser**, **Semantics**, then **Quartets**, pressing **F7** at each stage. Press **F5** to run. Calc prints the last assigned value, `43`. [Follow the four stages](app/README.md#calc).

## Does my compiler need PLY?

All four desktop examples use [PLY (Python Lex-Yacc)](https://github.com/dabeaz/ply), created by [David Beazley](https://www.dabeaz.com/), and include the [Python SDK](sdk/python/). In your own compiler, you can use the SDK to report results and generate typed instructions. You still write the lexer, grammar and semantic checks.

**Any language can implement the [file protocol](docs/plugin-guide.md).** Open `compiler.json` to tell Studio which Python script or executable to launch. On **F7**, Studio saves the editor text, calls your compiler with the source path and a fresh output directory, then validates the files it receives. An existing compiler may need a small adapter.

![F7 sends the Calc program to your compiler. Studio displays the tokens and, if the compiler emits quartets, F5 runs them and prints 43.](docs/images/compiler-flow-en.png)

Start with one phase. Studio shows the results your compiler provides. Editing the source clears the previous highlights.

| Phase | Your compiler writes | Explore in Studio |
| --- | --- | --- |
| Lexing | `tokens.json` | Token ranges, values and matching rules in [First lexer](compilers/first-lexer/) |
| Parsing | `tree.json`, `reductions.json` | How `+ 3 * 4 5` becomes `23` in [Prefix](compilers/prefix/) |
| Semantics | `tables.json` | Symbols, types, scopes and course-specific tables |
| Any phase | `errors.json` | Diagnostics linked to the source |
| Code generation | `quartets.quartets`, optional `lines.json` and `statements.json` | Breakpoints, stepping, memory and output in [Lava](compilers/lava/) |

Only compatible [quartets](shared/quartet-format.md) run in the interpreter. **Import results** opens saved reports without launching a compiler. **Open .quartets** runs standalone instructions without Python. Only run trusted compiler projects. They execute with your account’s permissions.

**What about `.mini`?** The separate [Regex Playground](playgrounds/regex/) has editors for rules and test input. Select a rule to highlight its matches, or select a token to see which rule matched it. It saves both sections in one worksheet separated by `---`. Its Python script turns those patterns into PLY rules. This format belongs to that exercise alone.

## Inside this repository

- [Desktop app](app/) and [Java core](core/) — JavaFX workspace, project runner, result readers and quartet interpreter.
- [Python SDK](sdk/python/) — the `quartet-studio` Python package. Use `Analysis` for reports and `Program` for typed quartets.
- [Examples](compilers/) and [playgrounds](playgrounds/) — teaching projects you can adapt to your course.

Quartet Studio grew out of teaching language processors and compilers at Universidad Carlos III de Madrid. Each course can choose its own language, semantics and assessment criteria.

**Using another toolchain?** Try the [JavaScript lexer](compilers/words-js/) and check its output with the [standalone validator and v1 schemas](shared/protocol/README.md). See the [preview limitations](app/README.md#limits).

[Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Changelog](CHANGELOG.md) · [MIT license](LICENSE) · [Third-party notices](THIRD_PARTY.md)
