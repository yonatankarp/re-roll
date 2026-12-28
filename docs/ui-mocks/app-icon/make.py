"""Draws the three app-icon options as SVG, renders them with rsvg-convert, and lays out the comparison sheets."""
import base64, math, subprocess, sys
from pathlib import Path

OUT = Path(sys.argv[1])
OUT.mkdir(parents=True, exist_ok=True)

# The game's own colours (look/Scheme.kt, the day's scheme).
PARCHMENT, PAGE_DEEP, INK = "#EEE5CE", "#E4D4AE", "#221B12"
GILT_LIGHT, GILT, GILT_DEEP, GOLD = "#E2CB8C", "#B99550", "#7C5E28", "#C9AD6A"
BRASS, BRASS_DEEP = "#9C7A2E", "#6E5528"
LEATHER, LEATHER_DEEP, COVER, COVER_DEEP, TOOLING = "#2B1D14", "#22170F", "#3E2919", "#25170D", "#160D07"
WAX, WAX_DEEP, WAX_LIGHT = "#8E2A19", "#5E1A0E", "#B9503A"  # the scheme's danger red, deepened and lit for wax

# macOS Big Sur grid: an 824 tile at 100,100 on the 1024 canvas, corners of about 185.
TILE = 'x="100" y="100" width="824" height="824" rx="185" ry="185"'


def svg(defs, body, small=False):
    box = "100 100 824 824" if small else "0 0 1024 1024"
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="{box}" width="1024" height="1024">
<defs>
<filter id="drop" x="-10%" y="-10%" width="120%" height="125%">
  <feDropShadow dx="0" dy="12" stdDeviation="14" flood-color="#000" flood-opacity="0.35"/>
</filter>
{defs}
</defs>
{body}
</svg>
'''


def pts(points):
    return " ".join(f"{x:.1f},{y:.1f}" for x, y in points)


def d20(cx, cy, r, light, mid, deep, line, line_w):
    """A d20 seen face on: a hexagon cut into the central face and the ring of faces round it."""
    hexa = [(cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))) for a in (-90, -30, 30, 90, 150, 210)]
    top, ur, lr, bot, ll, ul = hexa
    t = (cx, cy - r * 0.62)
    bl = (cx - r * 0.56, cy + r * 0.34)
    br = (cx + r * 0.56, cy + r * 0.34)
    faces = [
        ([t, bl, br], light),            # the central face
        ([top, ul, t], mid), ([top, t, ur], mid),
        ([ul, bl, t], deep), ([ur, t, br], deep),
        ([ul, ll, bl], mid), ([ur, br, lr], mid),
        ([ll, bot, bl], deep), ([lr, br, bot], deep),
        ([bl, bot, br], mid),
    ]
    out = [f'<polygon points="{pts(f)}" fill="{c}"/>' for f, c in faces]
    out.append(f'<polygon points="{pts(hexa)}" fill="none" stroke="{line}" stroke-width="{line_w}" stroke-linejoin="round"/>')
    edges = [(top, t), (ul, t), (ur, t), (ul, bl), (ur, br), (ll, bl), (lr, br), (bot, bl), (bot, br), (t, bl), (t, br), (bl, br)]
    out += [f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" stroke="{line}" stroke-width="{line_w * 0.7:.1f}" stroke-linecap="round"/>' for a, b in edges]
    return "\n".join(out)


def option_a(small=False):
    """A gilt d20 on tooled leather."""
    defs = f'''
<linearGradient id="hide" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{COVER}"/><stop offset="1" stop-color="{COVER_DEEP}"/></linearGradient>
<radialGradient id="sheen" cx="0.5" cy="0.35" r="0.6"><stop offset="0" stop-color="#ffffff" stop-opacity="0.10"/><stop offset="1" stop-color="#ffffff" stop-opacity="0"/></radialGradient>'''
    body = f'''
<g filter="url(#drop)"><rect {TILE} fill="url(#hide)"/></g>
<rect {TILE} fill="url(#sheen)"/>
<rect x="124" y="124" width="776" height="776" rx="163" ry="163" fill="none" stroke="{GOLD}" stroke-width="14"/>
{"" if small else f'<rect x="150" y="150" width="724" height="724" rx="138" ry="138" fill="none" stroke="{TOOLING}" stroke-width="6" stroke-dasharray="2 22" stroke-linecap="round"/>'}
{d20(512, 520, 330 if small else 300, GILT_LIGHT, GILT, GILT_DEEP, TOOLING, 30 if small else 14)}'''
    return svg(defs, body, small)


def wax_path(cx, cy, r, wobble, lobes, phase):
    steps = 180
    p = []
    for i in range(steps):
        a = 2 * math.pi * i / steps
        rr = r + wobble * math.sin(lobes * a + phase) + wobble * 0.5 * math.sin((lobes + 3) * a + 2 * phase)
        p.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    return "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in p) + " Z"


def option_b(small=False):
    """A wax seal struck with a d20, on a parchment tile with a brass rim."""
    defs = f'''
<radialGradient id="page" cx="0.5" cy="0.42" r="0.7"><stop offset="0" stop-color="{PARCHMENT}"/><stop offset="1" stop-color="{PAGE_DEEP}"/></radialGradient>
<radialGradient id="wax" cx="0.4" cy="0.35" r="0.75"><stop offset="0" stop-color="{WAX_LIGHT}"/><stop offset="0.55" stop-color="{WAX}"/><stop offset="1" stop-color="{WAX_DEEP}"/></radialGradient>
<filter id="pool" x="-10%" y="-10%" width="120%" height="125%"><feDropShadow dx="0" dy="8" stdDeviation="8" flood-color="{INK}" flood-opacity="0.45"/></filter>'''
    body = f'''
<g filter="url(#drop)"><rect {TILE} fill="url(#page)"/></g>
<rect x="112" y="112" width="800" height="800" rx="173" ry="173" fill="none" stroke="{BRASS_DEEP}" stroke-width="{48 if small else 24}"/>
<rect x="134" y="134" width="756" height="756" rx="152" ry="152" fill="none" stroke="{GILT}" stroke-width="6"/>
<path d="{wax_path(512, 520, 350 if small else 318, 14, 7, 0.4)}" fill="url(#wax)" filter="url(#pool)"/>
{small_b() if small else big_b()}'''
    return svg(defs, body, small)


def big_b():
    return f'''<circle cx="512" cy="520" r="250" fill="none" stroke="{WAX_DEEP}" stroke-width="16"/>
<circle cx="512" cy="526" r="250" fill="none" stroke="{WAX_LIGHT}" stroke-width="5" stroke-opacity="0.6"/>
<g transform="translate(0,6)">{d20(512, 520, 190, WAX_LIGHT, WAX_LIGHT, WAX_LIGHT, WAX_LIGHT, 12).replace('fill="' + WAX_LIGHT + '"', 'fill="none"')}</g>
{d20(512, 520, 190, WAX, WAX, WAX, WAX_DEEP, 12).replace('fill="' + WAX + '"', 'fill="none"')}'''


def small_b():
    """At 16 and 32 the struck die is drawn as a pale hexagon alone, the only mark that survives so few pixels."""
    hexa = [(512 + 200 * math.cos(math.radians(a)), 520 + 200 * math.sin(math.radians(a))) for a in (-90, -30, 30, 90, 150, 210)]
    tri = [(512, 520 - 124), (512 - 112, 520 + 68), (512 + 112, 520 + 68)]
    return (f'<polygon points="{pts(hexa)}" fill="none" stroke="{GILT_LIGHT}" stroke-width="44" stroke-linejoin="round"/>'
            f'<polygon points="{pts(tri)}" fill="{GILT_LIGHT}"/>')


def face(o, a, b, fill, edge, pips):
    m = f"matrix({a[0]:.2f} {a[1]:.2f} {b[0]:.2f} {b[1]:.2f} {o[0]:.2f} {o[1]:.2f})"
    dots = "".join(f'<circle cx="{u}" cy="{v}" r="0.11" fill="{PARCHMENT}"/>' for u, v in pips)
    return f'<g transform="{m}"><rect x="0" y="0" width="1" height="1" fill="{fill}" stroke="{edge}" stroke-width="0.045" stroke-linejoin="round"/>{dots}</g>'


def option_c(small=False):
    """A parchment roundel on leather, an ink quill crossed with a die."""
    cx, cy, s = (548, 590, 190) if small else (560, 600, 150)
    k = 0.866 * s
    die = "\n".join([
        face((cx, cy - s), (k, s / 2), (-k, s / 2), "#3A2E22", INK, [(0.5, 0.5)]),
        face((cx - k, cy - s / 2), (k, s / 2), (0, s), INK, INK, [(0.27, 0.27), (0.73, 0.73)]),
        face((cx, cy), (k, -s / 2), (0, s), "#120D08", INK, [(0.27, 0.27), (0.5, 0.5), (0.73, 0.73)]),
    ])
    # The quill, drawn upright about the origin, then laid across the roundel.
    feather = ("M0,-330 C60,-260 78,-120 54,10 C40,90 18,150 6,190 L-6,190 "
               "C-24,120 -50,30 -48,-80 C-46,-190 -24,-280 0,-330 Z")
    notches = "".join(
        f'<path d="M{side * w:.0f},{y} L{side * (w - 26):.0f},{y + 22}" stroke="{PARCHMENT}" stroke-width="10" stroke-linecap="round"/>'
        for side, w, y in ((1, 66, -150), (-1, 48, -60), (1, 56, 20), (-1, 44, -200)))
    quill = f'''<g transform="translate(430,470) rotate(-40)">
  <path d="{feather}" fill="{INK}"/>
  {"" if small else notches}
  <path d="M0,-300 L0,250" stroke="{GILT_LIGHT}" stroke-width="8" stroke-linecap="round"/>
  <path d="M-9,190 L9,190 L3,300 L0,318 L-3,300 Z" fill="{INK}"/>
</g>'''
    defs = f'''
<linearGradient id="hide" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{LEATHER}"/><stop offset="1" stop-color="{LEATHER_DEEP}"/></linearGradient>
<radialGradient id="page" cx="0.45" cy="0.4" r="0.65"><stop offset="0" stop-color="{PARCHMENT}"/><stop offset="1" stop-color="{PAGE_DEEP}"/></radialGradient>'''
    body = f'''
<g filter="url(#drop)"><rect {TILE} fill="url(#hide)"/></g>
<rect x="124" y="124" width="776" height="776" rx="163" ry="163" fill="none" stroke="{GOLD}" stroke-width="10"/>
<circle cx="512" cy="512" r="{390 if small else 340}" fill="{GILT}"/>
<circle cx="512" cy="512" r="{390 if small else 340}" fill="none" stroke="{GILT_DEEP}" stroke-width="8"/>
<circle cx="512" cy="512" r="{356 if small else 314}" fill="url(#page)"/>
<circle cx="512" cy="512" r="{356 if small else 314}" fill="none" stroke="{GILT_DEEP}" stroke-width="4"/>
{quill}
{die}'''
    return svg(defs, body, small)


OPTIONS = {
    "a-gilt-d20": ("A · Gilt d20 on leather", option_a),
    "b-wax-seal": ("B · Wax seal struck with a d20", option_b),
    "c-quill-die": ("C · Quill and die on a parchment roundel", option_c),
}
SIZES = (1024, 128, 32, 16)


def render(src, dst, size=None):
    cmd = ["rsvg-convert", str(src), "-o", str(dst)]
    if size:
        cmd[1:1] = ["-w", str(size), "-h", str(size)]
    subprocess.run(cmd, check=True)


def uri(p):
    return "data:image/png;base64," + base64.b64encode(Path(p).read_bytes()).decode()


def panel(name, x, y, bg, label_ink):
    """One option at 256 (scaled from the 1024 master), 128, 32 and 16, and 32 and 16 blown up 4x, on one background."""
    w, h = 820, 300
    s = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{bg}"/>']
    s.append(f'<image x="{x + 20}" y="{y + 22}" width="256" height="256" href="{uri(OUT / f"{name}-1024.png")}"/>')
    s.append(f'<image x="{x + 296}" y="{y + 86}" width="128" height="128" href="{uri(OUT / f"{name}-128.png")}"/>')
    s.append(f'<image x="{x + 444}" y="{y + 134}" width="32" height="32" href="{uri(OUT / f"{name}-32.png")}"/>')
    s.append(f'<image x="{x + 496}" y="{y + 142}" width="16" height="16" href="{uri(OUT / f"{name}-16.png")}"/>')
    s.append(f'<image x="{x + 532}" y="{y + 86}" width="128" height="128" href="{uri(OUT / f"{name}-32.png")}"/>')
    s.append(f'<image x="{x + 676}" y="{y + 118}" width="64" height="64" href="{uri(OUT / f"{name}-16.png")}"/>')
    s.append(f'<text x="{x + 20}" y="{y + 294}" font-family="Helvetica" font-size="13" fill="{label_ink}">1024 (shown at 256) · 128 · 32 · 16 at real size · 32 and 16 enlarged (smoothed)</text>')
    return "\n".join(s)


def sheet(names, dst):
    rows = []
    y = 0
    for n in names:
        rows.append(f'<text x="20" y="{y + 34}" font-family="Helvetica" font-weight="bold" font-size="24" fill="#222">{OPTIONS[n][0]}</text>')
        rows.append(panel(n, 0, y + 50, "#F2F2F4", "#555"))
        rows.append(panel(n, 830, y + 50, "#1E1E22", "#bbb"))
        y += 370
    doc = f'<svg xmlns="http://www.w3.org/2000/svg" width="1650" height="{y}"><rect width="1650" height="{y}" fill="#fff"/>{"".join(rows)}</svg>'
    tmp = OUT.parent / (dst.stem + ".sheet.svg")
    tmp.write_text(doc)
    render(tmp, dst)
    tmp.unlink()


for name, (_, draw) in OPTIONS.items():
    src, small = OUT / f"{name}.svg", OUT / f"{name}-small.svg"
    src.write_text(draw())
    small.write_text(draw(small=True))  # full-bleed and simplified, for 16 and 32 as macOS's own small icons are
    for size in SIZES:
        render(small if size <= 32 else src, OUT / f"{name}-{size}.png", size)
for name in OPTIONS:
    sheet([name], OUT / f"{name}-sheet.png")
sheet(list(OPTIONS), OUT / "options.png")
