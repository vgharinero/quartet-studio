"""Validate a desktop release directory and write SHA256SUMS for the installers."""
from hashlib import sha256
from pathlib import Path
import argparse
import xml.etree.ElementTree as ET

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("directory", type=Path)
parser.add_argument("tag")
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
version = ET.parse(root / "pom.xml").findtext("{*}version")
if args.tag != f"v{version}" or not (root / "docs/releases" / f"{args.tag}.md").is_file():
    raise SystemExit("Tag must match pom.xml and have release notes")
expected = {
    f"quartet-studio_{version}_amd64.deb": b"!<arch>\n",
    f"quartet-studio-{version}-windows-x86_64.msi": bytes.fromhex("D0CF11E0A1B11AE1"),
    f"quartet-studio-{version}-macos-arm64.dmg": b"koly",
}
if {p.name for p in args.directory.iterdir()} - {"SHA256SUMS"} != set(expected):
    raise SystemExit(f"Expected exactly these installers: {sorted(expected)}")
lines = []
for name, magic in sorted(expected.items()):
    with (args.directory / name).open("rb") as f:
        if name.endswith(".dmg"):
            f.seek(-512, 2)
        if f.read(len(magic)) != magic:
            raise SystemExit(f"Invalid installer: {name}")
        f.seek(0)
        checksum = sha256()
        for block in iter(lambda: f.read(1024 * 1024), b""):
            checksum.update(block)
        lines.append(f"{checksum.hexdigest()}  {name}\n")
(args.directory / "SHA256SUMS").write_bytes("".join(lines).encode("ascii"))
