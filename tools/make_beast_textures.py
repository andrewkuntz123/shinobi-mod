"""Paints the Gate Pangolin and Lantern Moth textures from scratch. Run from the project root."""
import math, pathlib, random, struct, zlib

OUT = pathlib.Path('src/main/resources/assets/hollowmoon/textures/entity')
W, H = 128, 64

def save(name, px):
    raw = b''.join(b'\0' + b''.join(bytes(p) for p in row) for row in px)
    chunk = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    (OUT / f'{name}.png').write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', W, H, 8, 6, 0, 0, 0))
        + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))

def shade(c, d):
    return tuple(max(0, min(255, round(v + d))) for v in c) + (255,)

def mix(a, b, k):
    k = max(0, min(1, k))
    return tuple(x + (y - x) * k for x, y in zip(a, b))

def canvas():
    return [[(0, 0, 0, 0)] * W for _ in range(H)]

def rect(px, x0, y0, w, h, paint):
    for y in range(h):
        for x in range(w):
            px[y0 + y][x0 + x] = paint(x, y)

# --- Gate Pangolin: slate scales with moss between them, dark timber, amber lanterns
rnd = random.Random(21)
px = canvas()
slate, pale, moss = (62, 74, 98), (178, 192, 206), (92, 128, 84)
def scales(x, y):
    row = y // 3
    edge = (x + (row % 2) * 2) % 4
    c = mix(slate, pale, 0.75 if y % 3 == 0 else 0.3 if edge == 0 else 0.1)
    return shade(mix(c, moss, 0.55 if rnd.random() < 0.13 else 0), rnd.randint(-7, 7))
def hide(x, y):
    return shade(mix((150, 128, 108), (112, 94, 84), 0.5 + 0.5 * math.sin(x * 0.9 + y * 0.5)), rnd.randint(-6, 6))
def plate(x, y):
    lip = y % 9 >= 8 or y % 9 == 6
    c = mix(slate, pale, 0.95 if lip else 0.25 + 0.2 * (x % 4 == 0))
    return shade(mix(c, moss, 0.6 if rnd.random() < 0.1 else 0), rnd.randint(-7, 7))
def timber(x, y):
    return shade(mix((62, 44, 40), (104, 72, 56), 0.5 + 0.5 * math.sin(x * 1.7 + y * 0.25)), rnd.randint(-6, 6))
def lantern(x, y):
    if y < 3 or y in (3, 6):
        return shade((58, 40, 36), rnd.randint(-5, 5))
    return shade(mix((255, 236, 170), (255, 172, 74), abs(x % 3 - 1)), rnd.randint(-6, 6))
rect(px, 0, 0, 60, 28, scales)
rect(px, 30, 0, 12, 18, hide)                      # belly
rect(px, 0, 30, 38, 9, plate)
rect(px, 62, 0, 28, 13, lambda x, y: scales(x, y) if y < 8 else hide(x, y))
for x, y in ((67, 8), (68, 8), (74, 8), (75, 8)):  # amber eyes on the sides of the head
    px[y][x] = (255, 206, 96, 255)
rect(px, 62, 14, 20, 9, hide)
rect(px, 69, 21, 3, 1, lambda x, y: (46, 34, 38, 255))
rect(px, 62, 23, 12, 7, lantern)
for x0, w, h in ((0, 36, 15), (38, 30, 13), (70, 22, 11)):
    rect(px, x0, 42, w, h, scales)
rect(px, 92, 0, 16, 11, hide)
rect(px, 92, 12, 14, 5, lambda x, y: shade((214, 204, 180) if y > 2 else (124, 106, 96), rnd.randint(-6, 6)))
rect(px, 110, 0, 8, 16, timber)
rect(px, 40, 30, 22, 5, timber)
rect(px, 62, 30, 24, 5, timber)
rect(px, 40, 36, 32, 4, timber)
for x in range(40, 86):
    px[33][x] = shade((206, 170, 98), rnd.randint(-10, 10))   # brass trim along the lintel
save('gate_pangolin', px)

# --- Lantern Moth: dusk-blue wings that burn amber toward the edge, pale fur, crescent eyespots
rnd = random.Random(8)
px = canvas()
def fur(x, y):
    return shade(mix((236, 224, 204), (186, 166, 160), rnd.random()), rnd.randint(-6, 6))
def wing(w, h, flip=False):
    def paint(x, y):
        u, v = x / (w - 1), y / (h - 1)
        # Trim the box into a wing: rounded tip and a scalloped trailing edge.
        front = 0.04 + 0.34 * max(0, u - 0.55) ** 1.3 if h > 13 else 0.02
        back = 1 - 0.42 * u ** 2.4 - 0.06 * abs(math.sin(u * math.pi * 3.5))
        if flip:
            v = 1 - v
        if v < front or v > back or (u > 0.96 and (v < 0.3 or v > 0.6)):
            return (0, 0, 0, 0)
        c = mix((46, 52, 104), (122, 88, 152), u * 1.1)
        c = mix(c, (255, 178, 88), max(0, (v - back + 0.26) * 3.4))
        vein = abs(math.sin((v - 0.15) * 9 + u * 1.5)) < 0.13
        c = mix(c, (222, 206, 232), 0.55 if vein else 0)
        d = math.hypot((u - 0.62) * w, (v - 0.45) * h)
        inner = math.hypot((u - 0.62) * w - 1.3, (v - 0.45) * h - 0.6)
        if d < 3.6:
            c = (255, 226, 150) if inner > 2.3 else (26, 24, 58)
        return shade(c, rnd.randint(-5, 5))
    return paint
def edge(x, y):
    return (0, 0, 0, 0)
rect(px, 0, 0, 22, 11, fur)
rect(px, 24, 0, 20, 10, fur)
rect(px, 46, 0, 28, 14, lambda x, y: fur(x, y) if (y // 2 + (x // 9)) % 2 else shade((92, 74, 124), rnd.randint(-6, 6)))
rect(px, 76, 0, 14, 7, fur)
for x, y in ((79, 4), (79, 5), (82, 4), (82, 5), (78, 4), (83, 4)):
    px[y][x] = (24, 20, 50, 255)
px[4][79] = px[4][82] = (190, 214, 255, 255)
rect(px, 92, 0, 8, 10, lambda x, y: shade((240, 214, 150), rnd.randint(-10, 10)) if (y % 2 == 0 or x in (3, 7)) else (0, 0, 0, 0))
rect(px, 16, 16, 22, 16, wing(22, 16))
rect(px, 38, 16, 22, 16, wing(22, 16))
rect(px, 12, 36, 15, 12, wing(15, 12))
rect(px, 27, 36, 15, 12, wing(15, 12))
rect(px, 80, 36, 16, 9, lambda x, y: shade((70, 48, 44), 0) if y < 4 or y == 8 or (x % 4 == 0) else shade(mix((255, 244, 190), (255, 180, 84), (y - 4) / 4), rnd.randint(-5, 5)))
save('lantern_moth', px)
