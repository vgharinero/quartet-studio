"""Render the transparent SVG into the PNG, ICO and ICNS used by the native installers.

Run with CairoSVG installed in a development environment. Packaging uses the checked-in files.
"""
from pathlib import Path
from struct import pack

from cairosvg import svg2png

ROOT = Path(__file__).resolve().parents[1]
BRAND = ROOT / "branding"
RESOURCES = ROOT / "app/src/main/resources/vgh/quartet/studio"


def windows_icon(images):
    sizes = (16, 24, 32, 48, 64, 128, 256)
    header = pack("<HHH", 0, 1, len(sizes))
    directory = bytearray()
    payload = bytearray()
    offset = len(header) + 16 * len(sizes)
    for size in sizes:
        png = images[size]
        # ICO encodes a 256-pixel dimension as zero.
        dimension = size if size < 256 else 0
        directory.extend(pack("<BBBBHHII", dimension, dimension, 0, 0, 1, 32, len(png), offset))
        payload.extend(png)
        offset += len(png)
    return header + directory + payload


def mac_icon(images):
    def chunk(kind, data):
        return pack(">4sI", kind, 8 + len(data)) + data

    sizes = {b"icp4": 16, b"icp5": 32, b"icp6": 64, b"ic07": 128, b"ic08": 256,
             b"ic09": 512, b"ic10": 1024, b"ic11": 32, b"ic12": 64, b"ic13": 256, b"ic14": 512}
    return chunk(b"icns", b"".join(chunk(kind, images[size]) for kind, size in sizes.items()))


if __name__ == "__main__":
    svg = (BRAND / "quartet.svg").read_bytes()
    images = {size: svg2png(bytestring=svg, output_width=size, output_height=size)
              for size in (16, 24, 32, 48, 64, 128, 256, 512, 1024)}
    (RESOURCES / "quartet.png").write_bytes(images[256])
    (BRAND / "quartet.ico").write_bytes(windows_icon(images))
    (BRAND / "quartet.icns").write_bytes(mac_icon(images))
