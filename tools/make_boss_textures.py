"""Paints the Drowned Bell and Regent Null textures from scratch. Run from the project root."""
import math, pathlib, random, struct, zlib

OUT = pathlib.Path('src/main/resources/assets/hollowmoon/textures/entity')

def save(name, px):
    h, w = len(px), len(px[0])
    raw = b''.join(b'\0' + b''.join(bytes(p) for p in row) for row in px)
    chunk = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    (OUT / f'{name}.png').write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
        + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))

def shade(c, d):
    return tuple(max(0, min(255, round(v + d))) for v in c) + (255,)

def mix(a, b, k):
    return tuple(x + (y - x) * k for x, y in zip(a, b))

rnd = random.Random(11)
W, H = 128, 96
px = [[(0, 0, 0, 0)] * W for _ in range(H)]
drip = [rnd.random() for _ in range(W)]
for y in range(H):
    for x in range(W):
        c = mix((124, 86, 46), (178, 128, 66), 0.5 + 0.5 * math.sin(x * 0.55 + y * 0.12))
        green = max(0, drip[x] - 0.35 + 0.35 * math.sin(y * 0.33 + x))
        c = mix(c, (74, 158, 138), min(1, green * 1.25))
        px[y][x] = shade(c, rnd.randint(-10, 10))
def band(y, c):
    for x in range(88):
        px[y][x] = shade(c, rnd.randint(-8, 8))
for y in (28, 35, 54, 62, 85, 88):
    band(y, (222, 178, 98))
for y in (29, 36, 55, 63, 86):
    band(y, (58, 42, 30))
for x in range(4, 66, 9):            # engraved broken rings around the waist
    for i in range(20):
        a = i / 20 * math.tau * 0.82
        px[58 + round(math.sin(a) * 2.4)][x + round(math.cos(a) * 2.4)] = (236, 206, 136, 255)
for y in range(16):
    for x in range(88, 98):
        px[y][x] = shade((206, 160, 86), rnd.randint(-12, 12) - (24 if x % 2 else 0))
for y in range(12):
    for x in range(100, 124):
        d = math.hypot((x - 100) % 6 - 2.5, (y % 6) - 2.5)
        px[y][x] = shade(mix((236, 255, 246), (40, 200, 170), min(1, d / 3)), 0) if d > 1 else (10, 40, 44, 255)
for y in range(16, 34):
    for x in range(104, 111):
        px[y][x] = shade((96, 104, 104) if (y // 2 + x) % 2 else (52, 60, 64), rnd.randint(-8, 8))
    for x in range(112, 119):
        px[y][x] = shade(mix((38, 110, 74), (92, 176, 98), rnd.random()), 0) if rnd.random() > 0.12 else (0, 0, 0, 0)
save('drowned_bell', px)

rnd = random.Random(5)
W, H = 128, 80
px = [[(0, 0, 0, 0)] * W for _ in range(H)]
for y in range(H):
    for x in range(W):
        fold = 0.5 + 0.5 * math.sin(x * 1.1 + math.sin(y * 0.2))
        px[y][x] = shade(mix((20, 16, 38), (52, 40, 92), fold * 0.8), rnd.randint(-5, 5))
def rect(x0, y0, w, h, c, n=5):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            px[y][x] = shade(c, rnd.randint(-n, n))
rect(0, 0, 32, 17, (226, 228, 240), 4)                     # porcelain
rect(64, 0, 34, 20, (24, 20, 44), 5)                       # hood
for x, y in ((11, 9), (11, 10), (12, 11), (11, 12), (12, 13), (13, 14), (12, 15), (13, 16)):
    px[y][x] = (70, 40, 190, 255)                          # the crack
for x in (9, 10, 13, 14):
    px[12][x] = (30, 18, 70, 255)
px[12][10] = px[12][13] = (176, 140, 255, 255)
rect(100, 0, 8, 10, (214, 226, 255), 12)
for y in range(10):
    px[y][101] = (150, 110, 255, 255)
rect(100, 10, 8, 8, (222, 224, 238), 4)                    # hands
gold = (214, 180, 106)
for x, y, w in ((32, 30, 52), (0, 54, 34), (0, 77, 46), (70, 49, 28), (0, 37, 26), (50, 51, 16)):
    rect(x, y, w, 1, gold, 8)
for y in range(25, 38):                                     # pale lining down the front
    px[y][8] = px[y][9] = shade((196, 198, 224), rnd.randint(-6, 6))
for y in range(60, 76):
    for x in range(50, 60):
        px[y][x] = shade(mix((52, 40, 92), (150, 110, 255), max(0, (y - 66) / 10)), rnd.randint(-6, 6))
for i in range(26):                                         # broken ring crest on the hem
    a = i / 26 * math.tau * 0.84
    px[72 + round(math.sin(a) * 3)][17 + round(math.cos(a) * 3)] = (226, 228, 240, 255)
save('regent_null', px)
