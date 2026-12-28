"""d20 app-icon takes over game-icons.net's "Dice twenty faces twenty" by Delapouite (CC BY 3.0, credited in
reroll-app/desktop/icons/sources/credits.json), recoloured in the game's colours. Each take has a 1024 master on macOS's
grid and a full-bleed small version for 16 to 64. Usage: d20.py <repository> <out-folder>"""
import base64, re, subprocess, sys
from pathlib import Path

REPO, OUT = Path(sys.argv[1]), Path(sys.argv[2])
OUT.mkdir(parents=True, exist_ok=True)
GLYPH = re.search(r'\sd="([^"]+)"', (REPO / "reroll-app/desktop/icons/sources/dice-twenty-faces-twenty.svg").read_text()).group(1)

# look/Scheme.kt, and the vermilion of the wax seal options.
PARCHMENT, PAGE_DEEP, INK, GILT, GILT_LIGHT, GILT_DEEP, GOLD = "#EEE5CE", "#E4D4AE", "#221B12", "#B99550", "#E2CB8C", "#7C5E28", "#C9AD6A"
COVER, COVER_DEEP = "#3E2919", "#25170D"
VERMILION, VERMILION_DEEP = "#C4432A", "#842512"


def glyph(fill, x, y, size, shadow=None):
    """The die, its 512 box placed at x, y and scaled to size."""
    k = size / 512
    drop = f' filter="url(#{shadow})"' if shadow else ""
    return f'<g transform="translate({x},{y}) scale({k:.4f})"{drop}><path d="{GLYPH}" fill="{fill}"/></g>'


def tile(fill, edge, small):
    """The rounded tile: on macOS's grid (an 824 tile at 100) for the master, full bleed for the small sizes, with one
    even edge."""
    if small:
        return (f'<rect x="8" y="8" width="1008" height="1008" rx="200" fill="{fill}"/>'
                f'<rect x="28" y="28" width="968" height="968" rx="180" fill="none" stroke="{edge}" stroke-width="40"/>')
    return (f'<g filter="url(#drop)"><rect x="100" y="100" width="824" height="824" rx="185" fill="{fill}"/></g>'
            f'<rect x="116" y="116" width="792" height="792" rx="169" fill="none" stroke="{edge}" stroke-width="8"/>')


DEFS = f'''<defs>
<filter id="drop" x="-10%" y="-10%" width="120%" height="125%"><feDropShadow dx="0" dy="12" stdDeviation="14" flood-color="#000" flood-opacity="0.3"/></filter>
<filter id="lift" x="-10%" y="-10%" width="120%" height="125%"><feDropShadow dx="0" dy="8" stdDeviation="8" flood-color="{INK}" flood-opacity="0.35"/></filter>
<radialGradient id="page" cx="0.5" cy="0.4" r="0.7"><stop offset="0" stop-color="{PARCHMENT}"/><stop offset="1" stop-color="{PAGE_DEEP}"/></radialGradient>
<linearGradient id="hide" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{COVER}"/><stop offset="1" stop-color="{COVER_DEEP}"/></linearGradient>
<linearGradient id="gilt" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{GILT_LIGHT}"/><stop offset="0.6" stop-color="{GILT}"/><stop offset="1" stop-color="{GILT_DEEP}"/></linearGradient>
</defs>'''


def svg(body):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{DEFS}{body}</svg>\n'


def d1(small):
    """Vermilion die on parchment, the gilt edge thin."""
    size, at = (880, 72) if small else (560, 232)
    return svg(tile("url(#page)", GILT, small) + glyph(VERMILION, at, at, size, None if small else "lift"))


def d2(small):
    """Gilt die on the leather, a gold edge, as the top bar is; a gilt rim on the tile's own edge keeps it apart from a
    dark dock or taskbar."""
    size, at = (880, 72) if small else (560, 232)
    rim = f'<rect x="105" y="105" width="814" height="814" rx="180" fill="none" stroke="{GILT}" stroke-width="10"/>'
    return svg(tile("url(#hide)", GOLD, small) + ("" if small else rim) + glyph("url(#gilt)" if not small else GILT_LIGHT, at, at, size, None if small else "lift"))


def d2_mark(size):
    """D2 drawn by hand for 16 and 32 px, with no numbers: the leather tile with a gilt edge, the die's outline in gilt
    and its centre face filled in pale gilt. The outline's upright sides and the face's base fall on whole pixels."""
    if size == 32:
        edge, rx, line = 1, 7, 2
        hexa = [(16, 6), (24, 10.6), (24, 21.4), (16, 26), (8, 21.4), (8, 10.6)]
        face = [(16, 11), (11, 20), (21, 20)]
    else:
        edge, rx, line = 1, 3.5, 1
        hexa = [(8, 2.5), (11.5, 4.5), (11.5, 11.5), (8, 13.5), (4.5, 11.5), (4.5, 4.5)]
        face = [(8, 5), (5, 10), (11, 10)]
    points = lambda ps: " ".join(f"{x},{y}" for x, y in ps)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {size} {size}" width="{size}" height="{size}">'
            f'<rect x="{edge / 2}" y="{edge / 2}" width="{size - edge}" height="{size - edge}" rx="{rx}" fill="{COVER}" stroke="{GILT}" stroke-width="{edge}"/>'
            f'<polygon points="{points(hexa)}" fill="none" stroke="{GILT}" stroke-width="{line}" stroke-linejoin="round"/>'
            f'<polygon points="{points(face)}" fill="{GILT_LIGHT}"/></svg>\n')


def d3(small):
    """Parchment die on a vermilion wax disc, on parchment: the seal kept, the die in its place."""
    r, size, at = (470, 700, 162) if small else (300, 400, 312)
    return svg(tile("url(#page)", GILT, small)
               + f'<circle cx="512" cy="512" r="{r}" fill="{VERMILION}"{"" if small else " filter=\"url(#lift)\""}/>'
               + ("" if small else f'<circle cx="512" cy="512" r="{r - 22}" fill="none" stroke="{VERMILION_DEEP}" stroke-width="6" stroke-opacity="0.6"/>')
               + glyph(PARCHMENT, at, at, size))


TAKES = [("d1", "D1 · Vermilion d20 on parchment", d1), ("d2", "D2 · Gilt d20 on leather", d2), ("d3", "D3 · Parchment d20 on a vermilion seal", d3)]


def render(src, dst, size):
    subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size), str(src), "-o", str(dst)], check=True)


def uri(p):
    return "data:image/png;base64," + base64.b64encode(Path(p).read_bytes()).decode()


for name, _, draw in TAKES:
    (OUT / f"{name}.svg").write_text(draw(False))
    small = draw(True)
    for size in (32, 16):  # inplace.py picks these for the small sizes; D2's are drawn by hand
        (OUT / f"{name}-{size}.svg").write_text(d2_mark(size) if name == "d2" else small)
    (OUT / f"{name}-64.svg").write_text(small)
    render(OUT / f"{name}.svg", OUT / f"{name}-1024.png", 1024)
    render(OUT / f"{name}.svg", OUT / f"{name}-128.png", 128)
    for size in (64, 32, 16):
        render(OUT / f"{name}-{size}.svg", OUT / f"{name}-{size}.png", size)

# The sheet: each take at 1024 (shown at 256), 128, 64, 32 and 16 at real size, and 32 and 16 pixel for pixel.
sys.argv = [sys.argv[0], str(OUT)]
import importlib.util
spec = importlib.util.spec_from_file_location("sheet", Path(__file__).with_name("b_refined_sheet.py"))
sheet = importlib.util.module_from_spec(spec)
spec.loader.exec_module(sheet)
rows, y = [], 0
for name, title, _ in TAKES:
    rows.append(f'<text x="20" y="{y + 34}" font-family="Helvetica" font-weight="bold" font-size="24" fill="#222">{title}</text>')
    for x, bg, ink in ((0, "#F2F2F4", "#555"), (1000, "#1E1E22", "#bbb")):
        rows += [f'<rect x="{x}" y="{y + 50}" width="990" height="300" fill="{bg}"/>',
                 f'<image x="{x + 20}" y="{y + 72}" width="256" height="256" href="{uri(OUT / f"{name}-1024.png")}"/>',
                 f'<image x="{x + 296}" y="{y + 136}" width="128" height="128" href="{uri(OUT / f"{name}-128.png")}"/>',
                 f'<image x="{x + 444}" y="{y + 168}" width="64" height="64" href="{uri(OUT / f"{name}-64.png")}"/>',
                 f'<image x="{x + 528}" y="{y + 184}" width="32" height="32" href="{uri(OUT / f"{name}-32.png")}"/>',
                 f'<image x="{x + 580}" y="{y + 192}" width="16" height="16" href="{uri(OUT / f"{name}-16.png")}"/>',
                 sheet.blown_up(OUT / f"{name}-32.png", x + 616, y + 120, 5),
                 sheet.blown_up(OUT / f"{name}-16.png", x + 796, y + 120, 10),
                 f'<text x="{x + 20}" y="{y + 344}" font-family="Helvetica" font-size="13" fill="{ink}">1024 (at 256) · 128 · 64 · 32 · 16 at real size · 32 at 5x and 16 at 10x, pixel for pixel</text>']
    y += 370
tmp = OUT / ".d20.svg"
tmp.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="1990" height="{y}"><rect width="1990" height="{y}" fill="#fff"/>{"".join(rows)}</svg>')
subprocess.run(["rsvg-convert", str(tmp), "-o", str(OUT / "d20-takes.png")], check=True)
tmp.unlink()
