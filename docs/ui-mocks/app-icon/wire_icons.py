"""Builds the desktop game's icons from the chosen option's SVGs: the macOS .icns (through iconutil), the Windows .ico (PNGs in
an ICO, written here), the Linux .png, and the window's own icons in the desktop module's resources.
Usage: wire_icons.py <master.svg> <32-mark.svg> <16-mark.svg> <repository>"""
import struct, subprocess, sys, tempfile
from pathlib import Path

MASTER, MARK32, MARK16, REPO = (Path(a) for a in sys.argv[1:5])
ICONS = REPO / "reroll-app/desktop/icons"
WINDOW = REPO / "reroll-app/desktop/src/jvmMain/resources/window-icon"


def png(svg, size, out):
    subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size), str(svg), "-o", str(out)], check=True)
    return out


def mark(size):
    """The hand-drawn mark for a small size, the master above."""
    return MARK16 if size <= 16 else MARK32 if size <= 64 else MASTER


def ico(images, out):
    """An ICO holding PNGs: its header, one 16-byte entry per image (0 standing for 256), then the PNGs."""
    head = struct.pack("<HHH", 0, 1, len(images))
    offset, entries, blobs = 6 + 16 * len(images), b"", b""
    for size, data in images:
        side = 0 if size >= 256 else size
        entries += struct.pack("<BBBBHHII", side, side, 0, 0, 1, 32, len(data), offset)
        offset += len(data)
        blobs += data
    out.write_bytes(head + entries + blobs)


with tempfile.TemporaryDirectory() as tmp:
    iconset = Path(tmp) / "icon.iconset"
    iconset.mkdir()
    for size in (16, 32, 128, 256, 512):
        png(mark(size), size, iconset / f"icon_{size}x{size}.png")
        png(mark(size * 2) if size <= 32 else MASTER, size * 2, iconset / f"icon_{size}x{size}@2x.png")
    subprocess.run(["iconutil", "-c", "icns", str(iconset), "-o", str(ICONS / "icon.icns")], check=True)
    ico([(s, png(mark(s), s, Path(tmp) / f"ico-{s}.png").read_bytes()) for s in (16, 32, 48, 256)], ICONS / "icon.ico")
png(MASTER, 512, ICONS / "icon.png")
WINDOW.mkdir(parents=True, exist_ok=True)
for size in (16, 32, 48, 256):
    png(mark(size), size, WINDOW / f"{size}.png")
