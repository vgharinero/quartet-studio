# Documentation images

The compiler and SDK diagrams use the desktop palette. Edit the English and Spanish SVGs together. The PNGs render on GitHub and PyPI. Keep reference tables in Markdown so students can search, copy and navigate them with a screen reader.

From the repository root, install CairoSVG in a development environment and export both languages at 1.5×.

```sh
python -m pip install cairosvg
for file in docs/images/*-flow-*.svg; do
  cairosvg "$file" -s 1.5 -o "${file%.svg}.png"
done
```

The SDK README uses absolute PNG URLs pinned to its release tag. Update those references before tagging a new SDK version that changes the diagrams. The workspace, lexer and regex screenshots come from the running app with the corresponding interface language selected.
