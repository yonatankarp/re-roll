"""Cleaner takes on option B3, the vermilion seal with the d20 in relief: an even, gently waved rim, one light from the
top left, the die's faces in three flat tones, more room on the tile and a thin even gilt edge. The 16 and 32 px marks
are B3's own, unchanged. Usage: b3_clean.py <b-refined-folder> <out-folder>"""
import base64, math, shutil, subprocess, sys, zlib
from pathlib import Path

REFINED, OUT = Path(sys.argv[1]), Path(sys.argv[2])
OUT.mkdir(parents=True, exist_ok=True)

PARCHMENT, PAGE_DEEP, INK, GILT = "#EEE5CE", "#E4D4AE", "#221B12", "#B99550"
# Vermilion wax in a few flat tones, B3's red.
LIT, MID, FLOOR, SHADOW, GLINT = "#EC7F5C", "#C4432A", "#AE3822", "#842512", "#F7B79C"
CX, CY = 512, 512
LIGHT = (-math.sqrt(0.5), -math.sqrt(0.5))  # toward the light, top left
# The die takes the same light nearer the top, so its faces fall into even bands: lit above, mid at the sides, shadow below.
DIE_LIGHT = (-0.26, -0.97)


def pts(points):
    return " ".join(f"{x:.2f},{y:.2f}" for x, y in points)


def rim(r, wave, lobes):
    """The seal's outline: a circle with a gentle, even wave."""
    p = [(CX + (r + wave * math.cos(lobes * math.radians(a))) * math.cos(math.radians(a)),
          CY + (r + wave * math.cos(lobes * math.radians(a))) * math.sin(math.radians(a))) for a in range(0, 360, 1)]
    return "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in p) + " Z"


def die(r, crease):
    """A d20 in relief, face on: a regular hexagon and an equilateral central face, both centred. Each outer face leans
    away from the centre and takes the light, the mid tone or the shadow by which way it leans; the top face is mid."""
    hexa = [(CX + r * math.cos(math.radians(a)), CY + r * math.sin(math.radians(a))) for a in (-90, -30, 30, 90, 150, 210)]
    top, ur, lr, bot, ll, ul = hexa
    k = 0.6 * r
    t, br, bl = ((CX + k * math.cos(math.radians(a)), CY + k * math.sin(math.radians(a))) for a in (-90, 30, 150))
    faces = [[top, ul, t], [top, t, ur], [ul, bl, t], [ur, t, br], [ul, ll, bl], [ur, br, lr], [ll, bot, bl], [lr, bot, br], [bl, bot, br]]
    out = []
    for f in faces:
        fx, fy = sum(p[0] for p in f) / 3 - CX, sum(p[1] for p in f) / 3 - CY
        n = math.hypot(fx, fy)
        lean = (fx * DIE_LIGHT[0] + fy * DIE_LIGHT[1]) / n
        tone = LIT if lean > 0.6 else SHADOW if lean < -0.5 else MID
        out.append(f'<polygon points="{pts(f)}" fill="{tone}" stroke="{tone}" stroke-width="1" stroke-linejoin="round"/>')
    out.append(f'<polygon points="{pts([t, br, bl])}" fill="{MID}"/>')
    if crease:
        edges = [(top, t), (ul, t), (ur, t), (ul, bl), (ur, br), (ll, bl), (lr, br), (bot, bl), (bot, br), (t, bl), (t, br), (bl, br)]
        out += [f'<line x1="{a[0]:.2f}" y1="{a[1]:.2f}" x2="{b[0]:.2f}" y2="{b[1]:.2f}" stroke="{SHADOW}" stroke-opacity="0.35" stroke-width="3" stroke-linecap="round"/>' for a, b in edges]
    out.append(f'<polygon points="{pts(hexa)}" fill="none" stroke="{SHADOW}" stroke-opacity="0.5" stroke-width="4" stroke-linejoin="round"/>')
    return "".join(out)


def crescent(d, width, colour, toward, opacity=1.0, blur=""):
    """A crescent along the edge of the shape d, its widest part facing toward (dx, dy): the shape less itself moved
    away from that side."""
    dx, dy = toward
    key = f"m{colour[1:]}{zlib.crc32(f"{d}{width}{dx}".encode())}"
    return (f'<mask id="{key}"><path d="{d}" fill="#fff"/>'
            f'<path d="{d}" transform="translate({-dx * width:.2f},{-dy * width:.2f})" fill="#000"/></mask>'
            f'<path d="{d}" fill="{colour}" fill-opacity="{opacity}" mask="url(#{key})"{blur}/>')


def circle(r):
    return rim(r, 0, 1)


def take(style):
    flat, depth = style == "flat", style == "depth"
    seal, wave, lobes, stamp = 262, 5, 9, 200
    tl, brd = (-math.sqrt(0.5), -math.sqrt(0.5)), (math.sqrt(0.5), math.sqrt(0.5))
    defs = [f'<filter id="drop" x="-10%" y="-10%" width="120%" height="125%"><feDropShadow dx="0" dy="12" stdDeviation="14" flood-color="#000" flood-opacity="0.3"/></filter>',
            f'<filter id="lift" x="-20%" y="-20%" width="140%" height="140%"><feDropShadow dx="0" dy="{10 if depth else 8}" stdDeviation="{14 if depth else 10}" flood-color="{INK}" flood-opacity="{0.35 if depth else 0.25}"/></filter>',
            '<filter id="soft" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation="6"/></filter>',
            f'<radialGradient id="page" cx="0.5" cy="0.4" r="0.7"><stop offset="0" stop-color="{PARCHMENT}"/><stop offset="1" stop-color="{PAGE_DEEP}"/></radialGradient>',
            f'<linearGradient id="body" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{LIT if depth else MID}"/><stop offset="0.55" stop-color="{MID}"/><stop offset="1" stop-color="{FLOOR}"/></linearGradient>',
            f'<linearGradient id="floor" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{FLOOR}"/><stop offset="1" stop-color="{MID}"/></linearGradient>']
    body = [f'<g filter="url(#drop)"><rect x="100" y="100" width="824" height="824" rx="185" ry="185" fill="{PARCHMENT if flat else "url(#page)"}"/></g>',
            f'<rect x="116" y="116" width="792" height="792" rx="169" ry="169" fill="none" stroke="{GILT}" stroke-width="8"/>',
            f'<path d="{rim(seal, wave, lobes)}" fill="{"url(#body)" if depth else MID}" filter="url(#lift)"/>']
    if not flat:
        # The raised rim: lit along the top left, in shade along the bottom right, as flat crescents (or soft, with depth).
        blur = ' filter="url(#soft)"' if depth else ""
        body.append(crescent(rim(seal - 12, wave, lobes), 16, LIT, tl, 0.8 if depth else 1.0, blur))
        body.append(crescent(rim(seal - 12, wave, lobes), 16, SHADOW, brd, 0.6 if depth else 0.55, blur))
    # The stamp's floor, pressed below the rim: its wall in shade at the top left, catching light at the bottom right.
    body.append(f'<circle cx="{CX}" cy="{CY}" r="{stamp}" fill="{"url(#floor)" if depth else FLOOR}"/>')
    if not flat:
        body.append(crescent(circle(stamp), 9, SHADOW, tl, 0.9))
        body.append(crescent(circle(stamp), 6, LIT, brd, 0.85))
    body.append(die(150, crease=not flat))
    if not flat:
        # One highlight along the rim's lit side.
        g = seal - 30
        start = (CX - g * math.cos(math.radians(20)), CY - g * math.sin(math.radians(20)))
        end = (CX - g * math.cos(math.radians(70)), CY - g * math.sin(math.radians(70)))
        soft = ' filter="url(#soft)"' if depth else ""
        body.append(f'<path d="M{start[0]:.1f},{start[1]:.1f} A{g},{g} 0 0 1 {end[0]:.1f},{end[1]:.1f}" fill="none" stroke="{GLINT}"'
                    f' stroke-opacity="{0.55 if depth else 0.7}" stroke-width="{12 if depth else 8}" stroke-linecap="round"{soft}/>')
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024"><defs>{"".join(defs)}</defs>{"".join(body)}</svg>\n'


TAKES = [("c1", "C1 · Flat: flat fills, one soft shadow", "flat"),
         ("c2", "C2 · Between: flat tones with a lit and a shaded rim", "between"),
         ("c3", "C3 · Subtle depth: soft gradients and a soft highlight", "depth")]


def render(src, dst, size):
    subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size), str(src), "-o", str(dst)], check=True)


for name, _, style in TAKES:
    (OUT / f"{name}.svg").write_text(take(style))
    for size in (1024, 128):
        render(OUT / f"{name}.svg", OUT / f"{name}-{size}.png", size)
    for size in (32, 16):  # B3's own marks, unchanged
        shutil.copy(REFINED / f"b3-{size}.svg", OUT / f"{name}-{size}.svg")
        render(OUT / f"{name}-{size}.svg", OUT / f"{name}-{size}.png", size)

# The sheet, laid out as b-variants.png: b_refined.py's panel, pointed at this folder.
sys.argv = [sys.argv[0], str(OUT)]
import importlib.util
spec = importlib.util.spec_from_file_location("refined", Path(__file__).with_name("b_refined_sheet.py"))
sheet = importlib.util.module_from_spec(spec)
spec.loader.exec_module(sheet)
rows, y = [], 0
for name, title, _ in TAKES:
    v = {"id": name}
    rows.append(f'<text x="20" y="{y + 34}" font-family="Helvetica" font-weight="bold" font-size="24" fill="#222">{title}</text>')
    rows.append(sheet.panel(v, 0, y + 50, "#F2F2F4", "#555"))
    rows.append(sheet.panel(v, 910, y + 50, "#1E1E22", "#bbb"))
    y += 370
tmp = OUT / ".b3-clean.svg"
tmp.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="1810" height="{y}"><rect width="1810" height="{y}" fill="#fff"/>{"".join(rows)}</svg>')
subprocess.run(["rsvg-convert", str(tmp), "-o", str(OUT / "b3-clean.png")], check=True)
tmp.unlink()
