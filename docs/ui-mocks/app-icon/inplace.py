"""Mocks of options A and B in place: a dock, the app switcher, a Windows taskbar, and the game's own window.

Neighbouring icons are generic placeholder tiles drawn here; the OS chrome is a plain stand-in. The game's screens are
real goldens. Usage: inplace.py <icons-folder> <goldens-folder> <out-folder>
"""
import base64, subprocess, sys
from pathlib import Path

ICONS, GOLDENS, OUT = (Path(a) for a in sys.argv[1:4])
OUT.mkdir(parents=True, exist_ok=True)
CAND = dict(pair.split("=") for pair in sys.argv[4].split(",")) if len(sys.argv) > 4 else {"A": "a-gilt-d20", "B": "b-wax-seal"}
WITH_ABOUT = len(sys.argv) <= 4  # the refined round leaves About without an icon
FONT = 'font-family="Helvetica, Arial, sans-serif"'


def png(name, px):
    """The option rendered at exactly px pixels: the simplified art at 32 and under, the master above."""
    out = OUT / f".{name}-{px}.png"
    # A mark drawn for its size where there is one: the 16 px one up to 20, the 32 px one up to 48.
    picks = [(20, f"{name}-16.svg"), (48, f"{name}-32.svg"), (32, f"{name}-small.svg")]
    src = next((ICONS / f for limit, f in picks if px <= limit and (ICONS / f).exists()), ICONS / f"{name}.svg")
    subprocess.run(["rsvg-convert", "-w", str(px), "-h", str(px), str(src), "-o", str(out)], check=True)
    return out


def uri(p):
    return "data:image/png;base64," + base64.b64encode(Path(p).read_bytes()).decode()


def img(path, x, y, w, h):
    return f'<image x="{x}" y="{y}" width="{w}" height="{h}" href="{uri(path)}"/>'


PLACEHOLDERS = [  # (tile colour, shape colour, shape)
    ("#3B82F6", "#fff", "circle"), ("#F59E0B", "#fff", "tri"), ("#10B981", "#fff", "bars"),
    ("#E5E7EB", "#6B7280", "square"), ("#8B5CF6", "#fff", "ring"), ("#EF4444", "#fff", "plus"),
    ("#111827", "#9CA3AF", "bars"), ("#F3F4F6", "#2563EB", "tri"),
]


def placeholder(i, x, y, s, macos=True):
    """A generic app tile: a rounded square (macOS's inset grid when macos) with one simple shape."""
    bg, fg, shape = PLACEHOLDERS[i % len(PLACEHOLDERS)]
    if macos:  # the same 824-in-1024 grid as the options, so sizes compare fairly
        m, t, r = s * 100 / 1024, s * 824 / 1024, s * 185 / 1024
    else:
        m, t, r = s * 0.06, s * 0.88, s * 0.2
    tx, ty, c = x + m, y + m, x + s / 2
    cy = y + s / 2
    q = t * 0.28
    shapes = {
        "circle": f'<circle cx="{c}" cy="{cy}" r="{q}" fill="{fg}"/>',
        "ring": f'<circle cx="{c}" cy="{cy}" r="{q}" fill="none" stroke="{fg}" stroke-width="{t * 0.08}"/>',
        "tri": f'<polygon points="{c},{cy - q} {c + q},{cy + q * 0.8} {c - q},{cy + q * 0.8}" fill="{fg}"/>',
        "square": f'<rect x="{c - q}" y="{cy - q}" width="{2 * q}" height="{2 * q}" rx="{q * 0.2}" fill="{fg}"/>',
        "bars": "".join(f'<rect x="{c - q + k * q * 0.75}" y="{cy - q * (0.4 + 0.3 * k)}" width="{q * 0.5}" height="{q * (0.4 + 0.3 * k) + q}" fill="{fg}"/>' for k in range(3)),
        "plus": f'<rect x="{c - q * 0.2}" y="{cy - q}" width="{q * 0.4}" height="{2 * q}" fill="{fg}"/><rect x="{c - q}" y="{cy - q * 0.2}" width="{2 * q}" height="{q * 0.4}" fill="{fg}"/>',
    }
    stroke = ' stroke="#00000022" stroke-width="1"' if bg.startswith("#E") or bg.startswith("#F") else ""
    return f'<rect x="{tx}" y="{ty}" width="{t}" height="{t}" rx="{r}" fill="{bg}"{stroke}/>{shapes[shape]}'


def label(x, y, text, ink, size=22, weight="normal", anchor="start"):
    return f'<text x="{x}" y="{y}" {FONT} font-size="{size}" font-weight="{weight}" fill="{ink}" text-anchor="{anchor}">{text}</text>'


def write(name, w, h, body, bg="#ffffff"):
    svg = OUT / f".{name}.svg"
    svg.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}"><rect width="{w}" height="{h}" fill="{bg}"/>{body}</svg>')
    subprocess.run(["rsvg-convert", str(svg), "-o", str(OUT / f"{name}.png")], check=True)
    return OUT / f"{name}.png"


# All macOS and taskbar scenes are drawn at 2x, a Retina Mac's or a 200% Windows display's pixels.
X = 2


def dock(option, desktop_top, desktop_bottom, shelf, ink):
    """A dock of 64 pt icons on a desktop, the option fourth among placeholder apps, with its running dot."""
    s, n = 64 * X, 9
    w = n * s + 2 * 12 * X
    h = 340
    body = [f'<defs><linearGradient id="d{option}{desktop_top[1:]}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{desktop_top}"/><stop offset="1" stop-color="{desktop_bottom}"/></linearGradient></defs>',
            f'<rect width="{w + 120}" height="{h}" fill="url(#d{option}{desktop_top[1:]})"/>',
            f'<rect x="60" y="{h - s - 40 * X}" width="{w}" height="{s + 16 * X}" rx="{18 * X}" fill="{shelf}" stroke="#ffffff40" stroke-width="2"/>']
    x0, y0 = 60 + 12 * X, h - s - 32 * X
    for i in range(n):
        x = x0 + i * s
        if i == 3:
            body.append(img(png(CAND[option], s), x, y0, s, s))
            body.append(f'<circle cx="{x + s / 2}" cy="{y0 + s + 5 * X}" r="{2 * X}" fill="{ink}"/>')
            body.append(f'<rect x="{x + s / 2 - 60}" y="{y0 - 64}" width="120" height="44" rx="10" fill="{shelf}"/>')
            body.append(label(x + s / 2, y0 - 34, "Re-roll", ink, 24, anchor="middle"))
        else:
            body.append(placeholder(i if i < 3 else i - 1, x, y0, s))
            if i in (0, 5):
                body.append(f'<circle cx="{x + s / 2}" cy="{y0 + s + 5 * X}" r="{2 * X}" fill="{ink}"/>')
    return w + 120, h, "".join(body)


def scene_dock():
    parts, y, width = [], 70, 0
    parts.append(label(30, 46, "1 · macOS dock, 64 pt icons, at 2x (Retina pixels)", "#222", 30, "bold"))
    for option in CAND:
        x = 30
        for top, bottom, shelf, ink, name in (("#C9D6E8", "#EEF1F6", "#FFFFFF99", "#1d1d1f", "light"),
                                              ("#1B2233", "#0B0E16", "#2A2A2E99", "#f5f5f7", "dark")):
            w, h, body = dock(option, top, bottom, shelf, ink)
            parts.append(f'<g transform="translate({x},{y})">{body}</g>')
            parts.append(label(x, y + h + 30, f"Option {option} · {name} desktop", "#444"))
            x += w + 30
            width = max(width, x)
        y += 340 + 60
    return write("1-dock", width, y, "".join(parts))


def scene_switcher():
    """The Cmd-Tab switcher: a dark rounded panel of icons, the option selected."""
    s, n, pad = 96 * X, 6, 16 * X
    pw, ph = n * (s + pad) + pad, s + 2 * pad + 30 * X
    parts = [label(30, 46, "2 · macOS app switcher (Cmd-Tab), 96 pt icons, at 2x", "#222", 30, "bold")]
    y = 80
    for option in CAND:
        parts.append(f'<rect x="20" y="{y - 10}" width="{pw + 80}" height="{ph + 60}" fill="#7d8ea8"/>')
        parts.append(f'<rect x="60" y="{y + 20}" width="{pw}" height="{ph}" rx="{24 * X}" fill="#2a2a2ecc" stroke="#ffffff30" stroke-width="2"/>')
        for i in range(n):
            x, iy = 60 + pad + i * (s + pad), y + 20 + pad
            if i == 1:
                parts.append(f'<rect x="{x - 8 * X}" y="{iy - 8 * X}" width="{s + 16 * X}" height="{s + 16 * X}" rx="{18 * X}" fill="#ffffff2e"/>')
                parts.append(img(png(CAND[option], s), x, iy, s, s))
                parts.append(label(x + s / 2, iy + s + 22 * X, "Re-roll", "#f5f5f7", 26, anchor="middle"))
            else:
                parts.append(placeholder(i + 2, x, iy, s))
        parts.append(label(30, y + ph + 80, f"Option {option}", "#444"))
        y += ph + 120
    return write("2-switcher", pw + 120, y, "".join(parts))


def taskbar(option, dark, width):
    """A Windows-like taskbar, 48 px tall at 100%, its icons 24 px, here at 2x; the option is the open, focused app."""
    h, s, slot = 48 * X, 24 * X, 44 * X
    bar = "#202020" if dark else "#F3F3F3"
    ink = "#ffffff" if dark else "#1a1a1a"
    parts = [f'<rect width="{width}" height="{h + 120}" fill="{"#0f2a4a" if dark else "#bcd3ea"}"/>',
             f'<rect y="120" width="{width}" height="{h}" fill="{bar}"/>']
    n = 7
    x0 = width / 2 - n * slot / 2
    for i in range(n):
        x, iy = x0 + i * slot + (slot - s) / 2, 120 + (h - s) / 2
        if i == 4:
            parts.append(f'<rect x="{x0 + i * slot + 2 * X}" y="{120 + 3 * X}" width="{slot - 4 * X}" height="{h - 6 * X}" rx="{4 * X}" fill="{ink}" fill-opacity="0.09"/>')
            parts.append(img(png(CAND[option], s), x, iy, s, s))
            parts.append(f'<rect x="{x0 + i * slot + slot / 2 - 8 * X}" y="{120 + h - 4 * X}" width="{16 * X}" height="{3 * X}" rx="{1.5 * X}" fill="#4cc2ff" />')
        else:
            parts.append(placeholder(i, x, iy, s, macos=False))
            if i in (1, 2):
                parts.append(f'<rect x="{x0 + i * slot + slot / 2 - 3 * X}" y="{120 + h - 4 * X}" width="{6 * X}" height="{3 * X}" rx="{1.5 * X}" fill="{ink}" fill-opacity="0.5"/>')
    parts.append(label(width - 30, 120 + h / 2 + 10, "12:00", ink, 26, anchor="end"))
    return h + 120, "".join(parts)


def scene_taskbar():
    width = 1000
    parts, y = [label(30, 46, "3 · Windows taskbar, 24 px icons, at 2x (200% scaling)", "#222", 30, "bold")], 70
    for option in CAND:
        for dark in (False, True):
            h, body = taskbar(option, dark, width)
            parts.append(f'<g transform="translate(30,{y})">{body}</g>')
            parts.append(label(30, y + h + 30, f"Option {option} · {'dark' if dark else 'light'} taskbar", "#444"))
            y += h + 60
    return write("3-taskbar", width + 60, y, "".join(parts))


def window(option, x, y):
    """The game's window at 1x as the goldens are: a plain stand-in frame with a 16 px title-bar icon round the shelf."""
    gw, gh, tb = 1280, 800, 32
    p = [f'<rect x="{x - 1}" y="{y - 1}" width="{gw + 2}" height="{gh + tb + 2}" fill="#888"/>',
         f'<rect x="{x}" y="{y}" width="{gw}" height="{tb}" fill="#F3F3F3"/>',
         img(png(CAND[option], 16), x + 10, y + 8, 16, 16),
         label(x + 36, y + 21, "Re-roll", "#1a1a1a", 13),
         label(x + gw - 20, y + 21, "—    ☐    ✕", "#1a1a1a", 13, anchor="end"),
         img(GOLDENS / "shelf-desktop.png", x, y + tb, gw, gh)]
    return "".join(p)


def about(option, x, y):
    """The About golden with the option drawn beside its opening line, 56 px at 1x, on a patch of the panel's paper."""
    gw, gh = 1280, 800
    return "".join([
        img(GOLDENS / "about-credits-desktop.png", x, y, gw, gh),
        f'<rect x="{x + 1170}" y="{y + 300}" width="96" height="72" fill="#FCF5E6"/>',
        img(png(CAND[option], 64), x + 1186, y + 304, 64, 64),
    ])


def scene_titlebars():
    """Only the title bar and the top of the shelf under it, each option's 16 px mark, at 1x as the goldens are."""
    parts, y = [label(30, 46, "4 · The game's title bar (16 px icon, Windows and Linux), at 1x as the goldens are", "#222", 30, "bold")], 80
    for option in CAND:
        parts.append(f'<clipPath id="top{option}"><rect x="29" y="{y - 1}" width="1282" height="230"/></clipPath>')
        parts.append(f'<g clip-path="url(#top{option})">{window(option, 30, y)}</g>')
        parts.append(label(30, y + 262, f"Option {option}", "#444"))
        y += 300
    return write("4-titlebar", 1340, y, "".join(parts))


def scene_game():
    parts, y = [label(30, 46, "4 · The game's window: title-bar icon (16 px, Windows and Linux) and About, at 1x as the goldens are", "#222", 30, "bold")], 80
    for option in CAND:
        parts.append(window(option, 30, y))
        parts.append(about(option, 1340, y + 32))
        parts.append(label(30, y + 870, f"Option {option} · left: the shelf golden in a stand-in window frame · right: the About golden, icon added top right", "#444"))
        y += 920
    return write("4-game", 2650, y, "".join(parts))


sheets = [scene_dock(), scene_switcher(), scene_taskbar(), scene_game() if WITH_ABOUT else scene_titlebars()]
# The combined sheet: each scene's sheet stacked, scaled to one width.
W = 2650
dims = []
for s in sheets:
    out = subprocess.run(["sips", "-g", "pixelWidth", "-g", "pixelHeight", str(s)], capture_output=True, text=True).stdout.split()
    dims.append((int(out[-3]), int(out[-1])))
y, body = 0, []
for s, (w, h) in zip(sheets, dims):
    sh = h * W / w if w > W else h
    sw = W if w > W else w
    body.append(img(s, 0, y, sw, sh))
    y += sh + 40
write(sys.argv[5] if len(sys.argv) > 5 else "in-place", W, int(y), "".join(body))
for f in OUT.glob(".*"):
    f.unlink()
