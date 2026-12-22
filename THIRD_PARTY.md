# Desktop distribution notices

The [MIT license](LICENSE) covers the original Quartet Studio code, SDK, examples and documentation. Dependencies retain their own licenses. The packaged JAR contains these notices under `META-INF/quartet-studio/`.

| Component | License and upstream source |
| --- | --- |
| OpenJFX 25.0.5.1, base, controls, graphics and FXML | [GPLv2 with the Classpath Exception](licenses/javafx.txt) · [OpenJFX sources](https://github.com/openjdk/jfx25u) |
| RichTextFX 0.11.7 | [BSD 2-Clause](licenses/RichTextFX-LICENSE) · [sources](https://github.com/FXMisc/RichTextFX) |
| Flowless 0.7.4 | [BSD 2-Clause](licenses/Flowless-LICENSE) · [sources](https://github.com/FXMisc/Flowless) |
| ReactFX 2.0-M5 | [BSD 2-Clause](licenses/ReactFX-LICENSE) · [sources](https://github.com/TomasMikula/ReactFX) |
| UndoFX 2.1.1 | [BSD 2-Clause](licenses/UndoFX-LICENSE) · [sources](https://github.com/FXMisc/UndoFX) |
| WellBehavedFX 0.3.3 | [BSD 2-Clause](licenses/WellBehavedFX-LICENSE) · [sources](https://github.com/FXMisc/WellBehavedFX) |
| Ikonli 12.4.0, core, JavaFX and Font Awesome 5 pack | [Apache 2.0](licenses/Apache-2.0.txt) · [sources](https://github.com/kordamp/ikonli) |
| Font Awesome Free 5.15.3 fonts by Fonticons, Inc. | [SIL OFL 1.1](licenses/OFL-1.1.txt) · [attribution](licenses/font-awesome.txt) · [sources](https://github.com/FortAwesome/Font-Awesome/tree/5.15.3) |
| Inter 4.1, regular and bold | [SIL OFL 1.1](licenses/Inter-LICENSE.txt) · [sources](https://github.com/rsms/inter/releases/tag/v4.1) |
| JetBrains Mono NL 2.304, regular and bold without ligatures | [SIL OFL 1.1](licenses/JetBrainsMono-OFL.txt) · [sources](https://github.com/JetBrains/JetBrainsMono/tree/v2.304) |
| Gson 2.11.0 and Error Prone annotations 2.27.0 | [Apache 2.0](licenses/Apache-2.0.txt) · [Gson](https://github.com/google/gson) · [Error Prone](https://github.com/google/error-prone) |

The installers also contain a Java runtime built by `jpackage`. Its `legal` directory holds module-specific notices. CI uses [Eclipse Temurin 25](https://github.com/adoptium/temurin25-binaries/releases), built from [OpenJDK](https://github.com/openjdk/jdk25u). The application invokes Python and [PLY (Python Lex-Yacc)](https://github.com/dabeaz/ply) by [David Beazley](https://www.dabeaz.com/) from the user's environment. Neither is bundled.
