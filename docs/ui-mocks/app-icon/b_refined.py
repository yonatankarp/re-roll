"""Option B refined: three wax-seal variants, each a 1024 master lit through a height map and a 32 and a 16 px mark
drawn on the pixel grid; then the variants' sheet. Usage: b_refined.py <out-folder>"""
import base64, math, struct, subprocess, sys, zlib
from pathlib import Path

OUT = Path(sys.argv[1])
OUT.mkdir(parents=True, exist_ok=True)

# look/Scheme.kt, the day's scheme.
PARCHMENT, PAGE_DEEP, INK = "#EEE5CE", "#E4D4AE", "#221B12"
GILT, GILT_LIGHT, BRASS, BRASS_DEEP = "#B99550", "#E2CB8C", "#9C7A2E", "#6E5528"


class Wax:
    def __init__(self, light, mid, deep, shade, pale):
        self.light, self.mid, self.deep, self.shade, self.pale = light, mid, deep, shade, pale


CRIMSON = Wax("#C4503A", "#9A2E1C", "#5E180C", "#3A0D05", "#E9A48E")
OXBLOOD = Wax("#9C3A2E", "#701C15", "#46100B", "#280705", "#D98C7C")
VERMILION = Wax("#E66A48", "#BE3E22", "#802414", "#4E140A", "#F6B79E")


def grey(v):
    c = max(0, min(255, round(v * 255)))
    return f"#{c:02x}{c:02x}{c:02x}"


def pts(points):
    return " ".join(f"{x:.1f},{y:.1f}" for x, y in points)


def blob(cx, cy, rx, ry, wobble, drips, seed):
    """The pool of wax: an ellipse with a gentle wobble and a bulge where wax spilled out at each drip's angle."""
    out = []
    for i in range(360):
        a = math.radians(i)
        w = wobble * (math.sin(7 * a + seed) + 0.6 * math.sin(11 * a + 2.3 * seed) + 0.35 * math.sin(17 * a + seed / 2))
        for at, amp, width in drips:
            d = math.atan2(math.sin(a - math.radians(at)), math.cos(a - math.radians(at)))
            w += amp * math.exp(-(d / width) ** 2)
        out.append((cx + (rx + w) * math.cos(a), cy + (ry + w) * math.sin(a)))
    return "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in out) + " Z"


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    ca, cb = (int(a[i:i + 2], 16) for i in (1, 3, 5)), (int(b[i:i + 2], 16) for i in (1, 3, 5))
    return "#" + "".join(f"{round(x + (y - x) * t):02x}" for x, y in zip(ca, cb))


AZIMUTH, ELEVATION = math.radians(225), math.radians(42)
LIGHT = (math.cos(ELEVATION) * math.cos(AZIMUTH), math.cos(ELEVATION) * math.sin(AZIMUTH), math.sin(ELEVATION))


def lit(wax, brightness):
    """A face's colour from how squarely it meets the light: shade unlit, mid where flat, light facing it."""
    flat = LIGHT[2]
    if brightness < flat:
        return mix(wax.shade, wax.mid, (brightness / flat) ** 1.6)
    t = (brightness - flat) / (1 - flat)
    return mix(wax.mid, wax.light, t * 2.2) if t < 0.45 else mix(wax.light, wax.pale, (t - 0.45) * 1.6)


def die(wax, cx, cy, r, slope, relief):
    """The d20 struck into the wax, each face a flat plane lit by its own tilt so the edges are crisp creases: pressed
    in, the outer faces slope down to the central face; in relief they rise to it. A bevel round the hexagon is the
    wall between the floor and the die, shadowed on the side away from the light and lit on the other."""
    hexa = [(cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))) for a in (-90, -30, 30, 90, 150, 210)]
    top, ur, lr, bot, ll, ul = hexa
    t, bl, br = (cx, cy - r * 0.62), (cx - r * 0.56, cy + r * 0.34), (cx + r * 0.56, cy + r * 0.34)
    faces = [([top, ul], [t]), ([top, ur], [t]), ([ul], [bl, t]), ([ur], [t, br]), ([ul, ll], [bl]),
             ([ur, lr], [br]), ([ll, bot], [bl]), ([lr, bot], [br]), ([bot], [bl, br])]
    out = []
    for outer, inside in faces:
        ox, oy = sum(p[0] for p in outer) / len(outer), sum(p[1] for p in outer) / len(outer)
        ix, iy = sum(p[0] for p in inside) / len(inside), sum(p[1] for p in inside) / len(inside)
        dx, dy = ix - ox, iy - oy
        n = math.hypot(dx, dy)
        dx, dy = dx / n, dy / n                     # downhill, toward the centre, when pressed in
        if relief:
            dx, dy = -dx, -dy
        s = math.sin(slope)
        normal = (s * dx, s * dy, math.cos(slope))
        b = max(0.0, sum(a * c for a, c in zip(normal, LIGHT)))
        out.append(f'<polygon points="{pts(outer + inside)}" fill="{lit(wax, b)}" stroke="{lit(wax, b)}" stroke-width="1.5" stroke-linejoin="round"/>')
    centre = lit(wax, LIGHT[2])
    out.append(f'<polygon points="{pts([t, bl, br])}" fill="{centre if relief else mix(centre, wax.deep, 0.25)}"/>')
    # The creases between faces, a hairline of shade so they stay crisp where two faces light alike.
    for a, b in [(top, t), (ul, t), (ur, t), (ul, bl), (ur, br), (ll, bl), (lr, br), (bot, bl), (bot, br), (t, bl), (t, br), (bl, br)]:
        out.append(f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" stroke="{wax.shade}" stroke-opacity="0.45" stroke-width="2" stroke-linecap="round"/>')
    near, far = (wax.light, wax.shade) if relief else (wax.shade, wax.light)
    gid = f"bevel{abs(hash((cx, cy, r, relief))) % 10000}"
    out.insert(0, f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{cx - r}" y1="{cy - r}" x2="{cx + r}" y2="{cy + r}">'
                  f'<stop offset="0.3" stop-color="{near}"/><stop offset="0.7" stop-color="{far}"/></linearGradient>'
                  f'<polygon points="{pts(hexa)}" fill="none" stroke="url(#{gid})" stroke-width="22" stroke-linejoin="round"/>')
    return "".join(out)


def master(v):
    """The seal at 1024, lit from the top left by gradients alone: the pool domed by a gradient fill and a rolled
    edge, the ridge squeezed up round the stamp, the stamp's floor with its wall cut in, the die, then the shine."""
    wax, i, cx, cy = v["wax"], v["id"], 512, 512
    path = blob(cx, cy, v["rx"], v["ry"], v["wobble"], v["drips"], v["seed"])
    sr = v["stamp"]
    ridge = blob(cx, cy, sr + 24, sr + 24, 5, [], v["seed"] + 1)
    droplets = "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="url(#bead{i})"/>' for x, y, r in v.get("droplets", []))
    drop_shadows = "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{INK}"/>' for x, y, r in v.get("droplets", []))
    box = lambda id_, a, b, stops: (f'<linearGradient id="{id_}" gradientUnits="userSpaceOnUse" x1="{cx - a}" y1="{cy - a}" x2="{cx + b}" y2="{cy + b}">'
                                   + "".join(f'<stop offset="{o}" stop-color="{c}" stop-opacity="{op}"/>' for o, c, op in stops) + "</linearGradient>")
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">
<defs>
<radialGradient id="page" cx="0.5" cy="0.42" r="0.7"><stop offset="0" stop-color="{PARCHMENT}"/><stop offset="1" stop-color="{PAGE_DEEP}"/></radialGradient>
<filter id="drop" x="-10%" y="-10%" width="120%" height="125%"><feDropShadow dx="0" dy="12" stdDeviation="14" flood-color="#000" flood-opacity="0.35"/></filter>
<filter id="pool{i}" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="9"/><feOffset dx="7" dy="14"/></filter>
<filter id="roll{i}" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation="{v["dome"]}"/></filter>
<filter id="soft{i}" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation="7"/></filter>
<filter id="glint{i}" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="4"/></filter>
<radialGradient id="body{i}" cx="0.4" cy="0.36" r="0.72">
  <stop offset="0" stop-color="{wax.light}"/><stop offset="0.45" stop-color="{wax.mid}"/><stop offset="0.85" stop-color="{wax.deep}"/><stop offset="1" stop-color="{wax.shade}"/>
</radialGradient>
<radialGradient id="bead{i}" cx="0.35" cy="0.3" r="0.8"><stop offset="0" stop-color="{wax.light}"/><stop offset="0.6" stop-color="{wax.deep}"/><stop offset="1" stop-color="{wax.shade}"/></radialGradient>
{box(f"edge{i}", 330, 330, [(0.1, wax.pale, 0.55), (0.45, wax.mid, 0), (0.6, wax.mid, 0), (0.95, wax.shade, 0.9)])}
{box(f"ridge{i}", sr, sr, [(0.15, wax.pale, 0.75), (0.5, wax.mid, 0.1), (0.85, wax.shade, 0.85)])}
{box(f"floor{i}", sr, sr, [(0, mix(wax.mid, wax.deep, 0.35), 1), (1, mix(wax.mid, wax.light, 0.2), 1)])}
{box(f"wall{i}", sr, sr, [(0.2, wax.shade, 1), (0.5, wax.deep, 1), (0.8, wax.pale, 1)])}
<clipPath id="wax{i}"><path d="{path}"/></clipPath>
</defs>
<g filter="url(#drop)"><rect x="100" y="100" width="824" height="824" rx="185" ry="185" fill="url(#page)"/></g>
<rect x="112" y="112" width="800" height="800" rx="173" ry="173" fill="none" stroke="{BRASS_DEEP}" stroke-width="24"/>
<rect x="134" y="134" width="756" height="756" rx="152" ry="152" fill="none" stroke="{GILT}" stroke-width="6"/>
<g filter="url(#pool{i})" opacity="0.55"><path d="{path}" fill="{INK}"/>{drop_shadows}</g>
{droplets}
<g clip-path="url(#wax{i})">
  <path d="{path}" fill="url(#body{i})"/>
  <path d="{path}" fill="none" stroke="url(#edge{i})" stroke-width="{v["dome"] * 4}" filter="url(#roll{i})"/>
  <path d="{ridge}" fill="none" stroke="url(#ridge{i})" stroke-width="40" filter="url(#soft{i})"/>
  <circle cx="{cx}" cy="{cy}" r="{sr}" fill="url(#floor{i})"/>
  <circle cx="{cx}" cy="{cy}" r="{sr - v["wall"] / 2}" fill="none" stroke="url(#wall{i})" stroke-width="{v["wall"]}"/>
  {die(wax, cx, cy + 4, v["die"], math.radians(v["slope"]), v["relief"])}
  <path d="M{cx - v["rx"] * 0.8:.0f},{cy - v["ry"] * 0.02:.0f} A{v["rx"] * 0.86:.0f},{v["ry"] * 0.86:.0f} 0 0 1 {cx + v["rx"] * 0.02:.0f},{cy - v["ry"] * 0.82:.0f}" fill="none" stroke="#FFF1E6" stroke-opacity="0.4" stroke-width="18" stroke-linecap="round" filter="url(#soft{i})"/>
  <ellipse cx="{cx - v["rx"] * 0.5:.0f}" cy="{cy - v["ry"] * 0.6:.0f}" rx="30" ry="11" transform="rotate(-42 {cx - v["rx"] * 0.5:.0f} {cy - v["ry"] * 0.6:.0f})" fill="#FFFFFF" fill-opacity="0.7" filter="url(#glint{i})"/>
  <ellipse cx="{cx - sr * 0.62:.0f}" cy="{cy - sr * 0.86:.0f}" rx="16" ry="5" transform="rotate(-36 {cx - sr * 0.62:.0f} {cy - sr * 0.86:.0f})" fill="#FFFFFF" fill-opacity="0.5" filter="url(#glint{i})"/>
</g>
</svg>
'''


def small(v, size):
    """The 32 and 16 px marks, drawn on the pixel grid: the tile, a solid disc of wax, the die's hexagon cut dark into
    it with its lit central face, and one highlight. Hexagon sides and the face's base sit on whole pixels."""
    wax = v["wax"]
    if size == 32:
        r_tile, disc, hx, top, bot = 7, 13, 7, 8, 25   # hexagon 9..23 wide, 8..25 tall
        face = [(16, 11), (11, 20), (21, 20)]
        shine = '<ellipse cx="10.5" cy="9.5" rx="3" ry="1.8" transform="rotate(-35 10.5 9.5)" fill="#FFF1E6" fill-opacity="0.75"/>'
        rim = f'<circle cx="16" cy="16.5" r="{disc - 0.5}" fill="none" stroke="{wax.shade}" stroke-width="1"/>'
        floor_lit = f'<polygon points="11,20 21,20 16,25" fill="{wax.deep}"/>'
        edge = 1
    else:
        r_tile, disc, hx, top, bot = 3.5, 6.5, 4, 3.5, 12.5   # hexagon 4..12 wide
        face = [(8, 5), (5, 10), (11, 10)]
        shine = '<rect x="3" y="3" width="2" height="1" fill="#FFF1E6" fill-opacity="0.8"/>'
        rim = ""
        floor_lit = ""
        edge = 1
    c = size / 2
    cy = (top + bot) / 2
    quarter = (bot - top) / 4
    hexa = [(c, top), (c + hx, top + quarter), (c + hx, bot - quarter), (c, bot), (c - hx, bot - quarter), (c - hx, top + quarter)]
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {size} {size}" width="{size}" height="{size}">
<rect x="{edge / 2}" y="{edge / 2}" width="{size - edge}" height="{size - edge}" rx="{r_tile}" fill="{PARCHMENT}" stroke="{BRASS}" stroke-width="{edge}"/>
<circle cx="{c}" cy="{cy if size == 16 else 16.5}" r="{disc}" fill="{wax.mid}"/>
{rim}
<polygon points="{pts(hexa)}" fill="{wax.pale if v["relief"] else wax.shade}"/>
{"" if v["relief"] else floor_lit}
<polygon points="{pts(face)}" fill="{wax.deep if v["relief"] else wax.pale}"/>
{shine}
</svg>
'''


VARIANTS = [
    dict(id="b1", name="B1 · Crimson, pressed in", wax=CRIMSON, rx=318, ry=312, wobble=6, seed=0.4,
         drips=[(58, 44, 0.16)], droplets=[(735, 760, 20)], stamp=226, wall=12, die=176,
         slope=28, relief=False, scale=110, dome=22, shine=0.85),
    dict(id="b2", name="B2 · Oxblood, deep cut, two spills", wax=OXBLOOD, rx=312, ry=318, wobble=10, seed=1.7,
         drips=[(128, 48, 0.15), (-22, 34, 0.13)], droplets=[(262, 772, 16)], stamp=222, wall=20, die=178,
         slope=42, relief=False, scale=150, dome=18, shine=1.0),
    dict(id="b3", name="B3 · Vermilion, die in relief, wide pool", wax=VERMILION, rx=330, ry=300, wobble=7, seed=2.9,
         drips=[(100, 42, 0.22)], droplets=[(590, 826, 17)], stamp=220, wall=10, die=172,
         slope=26, relief=True, scale=120, dome=28, shine=0.9),
]


def render(src, dst, size):
    subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size), str(src), "-o", str(dst)], check=True)


def pixels(png):
    """An 8-bit RGBA PNG's pixels (rsvg-convert's output), read with the standard library alone."""
    data = Path(png).read_bytes()
    pos, idat, w, h = 8, b"", 0, 0
    while pos < len(data):
        n, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + n]
        if kind == b"IHDR":
            w, h, depth, colour = struct.unpack(">IIBB", body[:10])
            assert (depth, colour) == (8, 6), "only 8-bit RGBA"
        elif kind == b"IDAT":
            idat += body
        pos += 12 + n
    raw, stride, rows, prev = zlib.decompress(idat), w * 4, [], bytearray(w * 4)
    for y in range(h):
        f, line = raw[y * (stride + 1)], bytearray(raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)])
        for x in range(stride):
            a = line[x - 4] if x >= 4 else 0
            b, c = prev[x], prev[x - 4] if x >= 4 else 0
            if f == 1: line[x] = (line[x] + a) & 255
            elif f == 2: line[x] = (line[x] + b) & 255
            elif f == 3: line[x] = (line[x] + (a + b) // 2) & 255
            elif f == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                line[x] = (line[x] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        rows.append(line)
        prev = line
    return w, h, rows


def blown_up(png, x, y, k):
    """A small PNG drawn pixel by pixel as squares k wide, so the sheet shows its real pixels, not a smoothed scale."""
    w, h, rows = pixels(png)
    out = []
    for j, row in enumerate(rows):
        for i in range(w):
            r, g, b, a = row[i * 4:i * 4 + 4]
            if a:
                out.append(f'<rect x="{x + i * k}" y="{y + j * k}" width="{k}" height="{k}" fill="rgb({r},{g},{b})" fill-opacity="{a / 255:.3f}"/>')
    return "".join(out)


def uri(p):
    return "data:image/png;base64," + base64.b64encode(Path(p).read_bytes()).decode()


def panel(v, x, y, bg, ink):
    n = v["id"]
    s = [f'<rect x="{x}" y="{y}" width="900" height="300" fill="{bg}"/>',
         f'<image x="{x + 20}" y="{y + 22}" width="256" height="256" href="{uri(OUT / f"{n}-1024.png")}"/>',
         f'<image x="{x + 296}" y="{y + 86}" width="128" height="128" href="{uri(OUT / f"{n}-128.png")}"/>',
         f'<image x="{x + 444}" y="{y + 134}" width="32" height="32" href="{uri(OUT / f"{n}-32.png")}"/>',
         f'<image x="{x + 492}" y="{y + 142}" width="16" height="16" href="{uri(OUT / f"{n}-16.png")}"/>',
         blown_up(OUT / f"{n}-32.png", x + 530, y + 70, 5),
         blown_up(OUT / f"{n}-16.png", x + 708, y + 70, 10),
         f'<text x="{x + 20}" y="{y + 294}" font-family="Helvetica" font-size="13" fill="{ink}">1024 (at 256) · 128 · 32 · 16 at real size · 32 at 5x and 16 at 10x, pixel for pixel</text>']
    return "".join(s)


for v in VARIANTS:
    (OUT / f'{v["id"]}.svg').write_text(master(v))
    (OUT / f'{v["id"]}-32.svg').write_text(small(v, 32))
    (OUT / f'{v["id"]}-16.svg').write_text(small(v, 16))
    for size in (1024, 128):
        render(OUT / f'{v["id"]}.svg', OUT / f'{v["id"]}-{size}.png', size)
    for size in (32, 16):
        render(OUT / f'{v["id"]}-{size}.svg', OUT / f'{v["id"]}-{size}.png', size)

rows, y = [], 0
for v in VARIANTS:
    rows.append(f'<text x="20" y="{y + 34}" font-family="Helvetica" font-weight="bold" font-size="24" fill="#222">{v["name"]}</text>')
    rows.append(panel(v, 0, y + 50, "#F2F2F4", "#555"))
    rows.append(panel(v, 910, y + 50, "#1E1E22", "#bbb"))
    y += 370
sheet = OUT / ".b-variants.svg"
sheet.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="1810" height="{y}"><rect width="1810" height="{y}" fill="#fff"/>{"".join(rows)}</svg>')
subprocess.run(["rsvg-convert", str(sheet), "-o", str(OUT / "b-variants.png")], check=True)
sheet.unlink()
