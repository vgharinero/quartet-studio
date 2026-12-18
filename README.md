# <img src="branding/quartet.svg" width="32" alt=""> Quartet Studio

**English** · [Español](README.es.md)

Write a small language, inspect what your compiler produces, and step through the result. Quartet Studio is a JavaFX desktop workbench for teaching compiler construction. A lab can start with a single lexer and grow into a working compiler.

![The debugger pauses on x = x + 1. The corresponding ASSIGN instruction changes x from 1 to 2, and the previous iteration printed 1.](docs/images/workspace-en.png)

## Install for class

See [GitHub Releases](https://github.com/vgharinero/quartet-studio/releases) and the [0.1.0 notes](docs/releases/v0.1.0.md). When available, choose the Linux x86-64 DEB, Windows x64 MSI or Apple Silicon DMG. These include Java. The examples need Python 3.10+ and PLY. Install `ply==3.11` in a virtual environment and select its interpreter in **Settings → Compiler**. If an installer is unavailable for your platform, build from source.

## Build from source

Build from the repository root with JDK 25 and Maven 3.9. The three examples also need Python 3.10+ and PLY. On Linux, JavaFX needs a graphical session and GTK 3.20+. On Ubuntu, install `python3-venv` if creating a virtual environment fails because `ensurepip` is missing.

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install -r requirements.txt ./sdk/python
mvn clean package
java -jar app/target/quartet-studio.jar
```

On Windows, create the environment with `py -m venv .venv` and activate it in PowerShell with `.venv\Scripts\Activate.ps1`. The JAR includes JavaFX for the build platform. Build on the operating system where you plan to run it.

On Linux or macOS, `./scripts/run.sh` also launches the built JAR. It checks `JDK25_HOME`, `JAVA_HOME`, local Temurin 25 installations and the current Java executable. It uses the repository’s Python environment when available.

Open **Edit → Settings** with Ctrl+, (⌘, on macOS). Preview System, Light or Dark, configure the editor and Python interpreter, or change the debugger speed and limits. Cancel restores the previous appearance. System follows the color scheme reported by JavaFX. The integrated title bar uses JavaFX 25’s preview HeaderBar. macOS uses the system menu. For native window decorations, enable **Use system title bar** and restart, or launch with `java -Dquartet.nativeFrame=true -jar app/target/quartet-studio.jar`.

The start screen offers three examples packaged in the JAR. Each opens its own source file. Use **File → Open project** to switch projects or **File → Close project** to return to the launcher. **Save** asks for a destination the first time you save a bundled example.

**Debugging in 0.1.0** · Press **F1** for the exercise guide, **Shift+F7** to run the lexer when available and **F7** to compile.

- In **Lava**, click line number 3 or place the caret there and press **F9**. Press **F5** to stop just before that line executes. Press **F5** again to reach the next iteration. **F6** pauses and **Shift+F5** restarts. Editing the source clears breakpoints.
- **F8** executes one statement, or one line if the compiler provides only line numbers. **F10** executes one quartet. Amber marks execution and green marks changed variables. The step counter counts quartets.
- Click a symbol in the editor and check the tokens, tree or quartets tab. Select a row or node to locate its source. Links depend on the positions supplied by the compiler. Click the error count to return to diagnostics.

Ctrl+wheel (⌘+wheel on macOS) changes the editor font size. The gear at the bottom left opens settings. Studio remembers panel sizes and the last five projects.

Choose **Project → Inspect project** to read the current compiler files without running them. In **Regex lab**, open `main.py` to see how Python builds the PLY lexer from your rules. After compiling, open **Last run** to compare the saved input (`source.mini`) with `tokens.json`, the log and any errors. You can edit the source and still see what the last compile actually used.

**Already have quartets?** You can skip Python entirely. Select **Open .quartets…** and choose [loops.quartets](core/src/main/resources/examples/loops.quartets). Press **Run** to print `5`. Edit the instructions and choose **Validate** to check them again.

## Three first labs

1. **Color the source.** Open **Regex lab** and press **Compile**. PLY rules go above `---` and test input goes below it. Initially `score2` produces two tokens. Change the first rule to `WORD = [a-zA-Z][a-zA-Z0-9]*` and compile again. How many tokens do you get now? Add `@` below the separator and select the diagnostic to locate it.

   Try replacing `0xFF` with `0xkl`. With the original rules, both inputs produce a `NUMBER` (`0`) followed by a `WORD` (`xFF` or `xkl`). Hover over each token to see the matching rule. The lexer has no rule for hexadecimal literals, so neither input triggers an error.

2. **Inspect a parser.** Choose **Prefix** and compile [the expression](compilers/prefix/example.prefix) `+ 3 * 4 5`. Each operator comes before its operands, so this means `3 + (4 * 5)`. Select the `TIMES` row in **Tokens** to highlight just `*`. Compare the syntax tree with the reductions and their intermediate values, 20 and 23. Remove the last operand and compile again. The parser reports an error. This exercise generates no executable code.
3. **Watch a branch.** Select **Lava** to open [the sample program](compilers/lava/example.lava). Select **Compile**, then press **F10**. Follow the highlighted source line, quartet and changed variable. Predict the output before pressing **Run**. You should get `1, 2, 3, 3` on separate lines. Change `false` to `true` and recompile. Why does the last line change?

![PLY rules and their matches in the editor and token table](docs/images/regex-en.png)

**Run lexer** runs just the lexer in Prefix or Lava. Editing clears the previous results. Hover over a token to see the rule that matched it when supplied. **Project → Run tests** runs the project’s saved cases without changing the editor.

Switch between English and Spanish in the status bar without resetting execution. Choose **View → Reduce motion** to disable transitions. Compiler messages retain the language chosen by their author.

## Bring your own compiler

Keep editing your compiler in your preferred IDE. Choose **Open compiler.json…** and select that file inside your project. Use **File → Open source…** to choose a source file filtered by your language. **Compile** runs the saved compiler in place, so changes to the compiler are picked up on the next run. To inspect saved results without launching a compiler, choose **Import results** and select one result file. Studio reads the other results in the same folder.

Only compile projects you trust. They run with your account's permissions. Each run stores a copy of the source and results under `~/.quartet-studio/history/`. Delete old run directories when you no longer need them.

- [Compiler integration and example files](docs/plugin-guide.md)
- [Quartet instruction format](shared/quartet-format.md)
- [Optional Python SDK](sdk/python/README.md)

## Installers

After building, run `python scripts/package.py` on each target OS with JDK 25. It writes an installer with a bundled Java runtime to `app/target/installers`. Linux uses DEB with fakeroot, macOS uses DMG and Windows uses MSI with WiX. The examples need Python and PLY. In Settings → Compiler, choose a Python executable or point `QUARTET_PYTHON` at your environment’s interpreter. Development installers are unsigned.

## Development status

Version 0.1.0 is a teaching preview. The Lava example generates executable code for a scalar subset with branches and loops. Its record and function declarations are for semantic analysis only. The interpreter has a shared variable space across calls. By default, the debugger stops after 10,000 steps, and compiler processes have a 10-second time limit.

Run `mvn test` for Java tests or `mvn -Dply=true test` to include all three example projects with the Python environment active. Add `-Dui=true` in a graphical session to test the JavaFX workspace. The SDK has [separate tests](sdk/python/README.md).

The idea grew out of teaching language processors and compilers at Universidad Carlos III de Madrid. Each course can define its own language, semantics and assessment criteria.

## Community

[Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Changelog](CHANGELOG.md) · [MIT license](LICENSE) · [Third-party notices](THIRD_PARTY.md)
