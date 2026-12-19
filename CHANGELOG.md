# Changelog

## 0.1.1 · Python SDK integration

- Migrated Prefix and Lava to the SDK and bundled it with all four desktop examples.
- Added `Analysis.quartet` for existing code generators and `include_empty` for empty reports.
- Preserved Lava’s coursework exports and fixed the encoding of comma character literals.
- Added the logo to the PyPI description and credited PLY and David Beazley in Studio and the documentation.

[Release notes in English and Spanish](docs/releases/v0.1.1.md)

## 0.1.0 · First teaching preview

- Follow Calc from tokens through PLY reductions and semantic checks to executable quartets. Edit playground patterns and input separately while preserving .mini files.
- Validate protocol v1 reports from the command line and try the standalone JavaScript lexer.

[Release notes in English and Spanish](docs/releases/v0.1.0.md)

- Open one compiler project or import analysis files. Start with a conventional PLY lexer, explore Prefix and Lava, or test patterns in the separate Regex Playground.
- Inspect tokens, reductions, syntax trees, symbol tables, diagnostics and executable quartets. Follow compiler-provided source locations in both directions.
- Debug with breakpoints, statement and quartet stepping, memory changes and program output.
- Switch between English and Spanish, choose a theme and adjust the editor and runtime limits.
- Export analysis and typed quartets with the optional Python SDK.
- Build native Linux, macOS and Windows installers with a bundled Java runtime.
