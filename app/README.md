# Quartet Studio · Desktop guide

[English](README.md) · [Español](README.es.md) · [Home](../README.md)

This guide covers [Quartet Studio 0.2.0](../docs/releases/v0.2.0.md).

## Set up the examples

[Download the latest public release](https://github.com/vgharinero/quartet-studio/releases/latest) or [build from source](../docs/build.md). The Linux x86-64 DEB, Windows x64 MSI and Apple Silicon DMG include Java. The preview installers are unsigned.

**Already have quartets?** You can skip Python entirely. Select **Open .quartets…** and choose [loops.quartets](../core/src/main/resources/examples/loops.quartets). Press **Run** to print `5`. Edit the instructions and choose **Validate** to check them again.

The examples need Python 3.10+ and PLY. Studio includes the SDK code they use. If you already created the environment in the build guide, skip to selecting the interpreter.

**Linux / macOS**

```sh
python3 -m venv .venv
.venv/bin/python -m pip install ply==3.11
```

**Windows**

```powershell
py -m venv .venv
.\.venv\Scripts\python.exe -m pip install ply==3.11
```

In **Edit → Settings → Compiler**, select the Python executable used on the second line above. You can also set `QUARTET_PYTHON` to its full path.

## First lexer · What did the rule match?

1. Open **First lexer**. The editor contains [example.calc](../compilers/first-lexer/example.calc). Press **F7** to run the lexer. Press **F1** for the exercise guide.
2. Select the `score2` row in **Tokens**. Only those six characters light up. Hover over the token to see the regular expression.
3. In **Project → Inspect project**, read [lexer.py](../compilers/first-lexer/lexer.py) for the PLY rules and [main.py](../compilers/first-lexer/main.py) for the SDK calls. **Last run** shows the saved `source.calc`, `tokens.json` and compiler log.
4. Replace `+` with `@`. The old highlights disappear. Press **F7** and click the diagnostic. The lexer skips the offending character and still finds `1`. Now try `007`. Its value is `7`, but all three characters are highlighted.

![Selecting score2 in Tokens highlights exactly one identifier](../docs/images/lexer-en.png)

## Calc

Restore `score = 42` and `score2 = score + 1`. In the **First lexer** example, the menu beside the project name lets you decide where the compiler stops. Changing stage keeps your source and clears the old results. Press **F7** after each change.

| Stage | What to try | Where it happens |
| --- | --- | --- |
| 1 · Lexer | Select `score2` to see its span. | [lexer.py](../compilers/first-lexer/lexer.py) |
| 2 · Parser | Follow the `+` in the syntax tree, then remove `1` and look for the syntax error. Restore `1`. | [grammar.py](../compilers/first-lexer/grammar.py) |
| 3 · Semantics | Change the second line to `score2 = missing + 1`. It parses, but `missing` has no previous assignment. Restore `score`. | [semantics.py](../compilers/first-lexer/semantics.py) |
| 4 · Quartets | Press **F10** twice. The temporary holds `43` before the assignment to `score2`. Press **F5** to print the last assigned value. | [codegen.py](../compilers/first-lexer/codegen.py) |

Calc supports integer assignments and addition. Its saved project tests cover the lexer. The selector belongs to the bundled example. When you open a local copy, `main.py` defaults to the lexer. See the [integration guide](../docs/plugin-guide.md) to choose another default.

Use **File → Open project** to switch projects or **File → Close project** to return to the launcher. **Save** asks for a destination the first time you save a bundled example.

## Compare two programs

With a project open, use **File → New source** or **Open source…**. You can select several files at once. Each tab keeps its edits, Calc stage, results and debugger state. **F7** analyzes only the active program. A dot beside the filename marks unsaved changes.

Try compiling the Calc example at the semantics stage. In a new tab, enter `score2 = missing + 1` and press **F7**. Use **Ctrl+Tab** to return to the first tab and compare the result with the valid program.

- **Ctrl+N**, **Ctrl+O** and **Ctrl+W** create, open and close files. **Ctrl+Shift+W** closes the project.
- **Ctrl+F** finds literal text in the active editor. Use **Enter** and **Shift+Enter** to move between matches and **Esc** to return to the editor.
- On macOS use **⌘** for file actions and Find. **Ctrl+Tab** and **Ctrl+Shift+Tab** switch tabs on all platforms.

## Prefix and Lava · From parsing to execution

**Inspect a parser.** Choose **Prefix** and compile [the expression](../compilers/prefix/example.prefix) `+ 3 * 4 5`. Each operator comes before its operands, so this means `3 + (4 * 5)`. Select the `TIMES` row in **Tokens** to highlight just `*`. In **Syntax tree**, switch between **Diagram** and **Outline**. Select a node with a source position to locate it in the editor. In **Reductions**, find the step that computes `4 * 5` and the step that adds `3`. Why does `20` appear before `23`? Remove the last operand and compile again. The parser reports an error. This exercise generates no executable code.

**Watch a branch.** Select **Lava** to open [the sample program](../compilers/lava/example.lava). Select **Compile**, then press **F10**. Follow the highlighted source line, quartet and changed variable. Predict the output before pressing **Run**. You should get `1, 2, 3, 3` on separate lines. Change `false` to `true` and recompile. Why does the last line change?

**Run lexer** runs just the lexer in Prefix or Lava. Editing clears the previous results. Hover over a token to see the rule that matched it when supplied. **Project → Run tests** runs the project’s saved cases without changing the editor.

**Debugging** · Press **F1** for the exercise guide, **Shift+F7** to run the lexer when available and **F7** to compile.

- In **Lava**, click line number 3 or place the caret there and press **F9**. Press **F5** to stop just before that line executes. Press **F5** again to reach the next iteration. **F6** pauses and **Shift+F5** restarts. Editing the source clears breakpoints.
- **F8** executes one statement, or one line if the compiler provides only line numbers. **F10** executes one quartet. Amber marks execution and green marks changed variables. The step counter counts quartets.
- Click a symbol in the editor and check the tokens, tree or quartets tab. Select a row or node to locate its source. Links depend on the positions supplied by the compiler. Click the error count to return to diagnostics.

## Optional exercise · Regex Playground

Open **Regex Playground** from the start screen. Only this exercise uses [a `.mini` worksheet](../playgrounds/regex/example.mini). Write one `TOKEN = regex` per line in **Token rules**. Put the sample in **Test input**. The file stores a hidden `---` line between them, so line numbers match the saved worksheet. [The playground script](../playgrounds/regex/main.py) builds a PLY lexer from the patterns. Press **F7** to test them.

After pressing **Test rules**, select the `WORD` rule to highlight all its matches. Select a token to locate both the matched text and its rule.

The first rule splits `score2` into `score` and `2`. Change it to `WORD = [a-zA-Z][a-zA-Z0-9]*` and test again. Which rows changed?

![PLY rules and their matches in the editor and token table](../docs/images/regex-en.png)

Try replacing `0xFF` with `0xkl`. With the original rules, both inputs produce a `NUMBER` (`0`) followed by a `WORD` (`xFF` or `xkl`). Hover over each token to see the matching rule. The lexer has no rule for hexadecimal literals, so neither input triggers an error.

## Bring your own compiler

Keep editing your compiler in your preferred IDE. Choose **Open compiler.json…** and select that file inside your project. Use **File → Open source…** to choose a source file filtered by your language. **Compile** runs the saved compiler in place, so changes to the compiler are picked up on the next run. To inspect saved results without launching a compiler, choose **Import results** and select one result file. Studio reads the other results in the same folder.

Only compile projects you trust. They run with your account's permissions. Each run stores a copy of the source and results under `~/.quartet-studio/history/`. Delete old run directories when you no longer need them.

- [Compiler integration and example files](../docs/plugin-guide.md)
- [Quartet instruction format](../shared/quartet-format.md)
- [Optional Python SDK](../sdk/python/README.md)

If compilation fails, open **Compiler log**. When a Python traceback links to a project file, follow the link to inspect the line in the read-only project viewer. Fix the compiler in your IDE and press **F7** again. Under **Project → Run tests**, compare the expected and actual results of any failed case.

## Preferences

Open **Edit → Settings** with Ctrl+, (⌘, on macOS). Preview System, Light or Dark, configure the editor and Python interpreter, or change the debugger speed and limits. Cancel restores the previous appearance. System follows the color scheme reported by JavaFX. The integrated title bar uses JavaFX 25’s preview HeaderBar. macOS uses the system menu. For native window decorations, enable **Use system title bar** and restart, or launch with `java -Dquartet.nativeFrame=true -jar app/target/quartet-studio.jar`.

Ctrl+wheel (⌘+wheel on macOS) changes the editor font size. The gear at the bottom right opens settings. Studio remembers panel sizes and the last five projects.

Switch between English and Spanish in the status bar without resetting execution. Choose **View → Reduce motion** to disable transitions. Compiler messages retain the language chosen by their author.

## Limits

Version 0.2.0 is a teaching preview. The Lava example generates executable code for a scalar subset with branches and loops. Its record and function declarations are for semantic analysis only. The interpreter has a shared variable space across calls. By default, the debugger stops after 10,000 steps, and compiler processes have a 10-second time limit.
