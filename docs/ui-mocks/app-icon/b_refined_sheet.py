"""The sheets' panel: an icon at 1024 (shown at 256), 128, 32 and 16, and its small marks blown up pixel for pixel.
The folder of PNGs is the first argument."""
import base64, struct, sys, zlib
from pathlib import Path

OUT = Path(sys.argv[1])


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


