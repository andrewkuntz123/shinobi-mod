"""Paints Hollowmaw: ink-dark hide with cold light in its cracks, a bone mask, and moon shards. Run from the project root."""
import math, pathlib, random, struct, zlib

OUT = pathlib.Path('src/main/resources/assets/hollowmoon/textures/entity')
SIZE = 256

def save(name, px):
    raw = b''.join(b'\0' + b''.join(bytes(p) for p in row) for row in px)
    chunk = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    (OUT / f'{name}.png').write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', SIZE, SIZE, 8, 6, 0, 0, 0))
        + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))

def shade(c, d):
    return tuple(max(0, min(255, round(v + d))) for v in c) + (255,)

def mix(a, b, k):
    return tuple(x + (y - x) * k for x, y in zip(a, b))

rnd = random.Random(26)
hide = [[(0, 0, 0, 0)] * SIZE for _ in range(SIZE)]
glow = [[(0, 0, 0, 0)] * SIZE for _ in range(SIZE)]

# Hide: 0..128 by 0..160. Long strokes of fur, darker toward the bottom of each stroke.
for x in range(128):
    y = 0
    while y < 160:
        length = rnd.randint(4, 11)
        base = mix((54, 48, 88), (132, 122, 190), rnd.random() ** 1.8)
        for k in range(length):
            if y + k < 160:
                hide[y + k][x] = shade(mix(base, (24, 20, 46), k / length), rnd.randint(-3, 3))
        y += length

# Cracks that wander through the hide and shine.
for n in range(34):
    x, y, way = rnd.uniform(0, 127), rnd.uniform(0, 159), rnd.uniform(0, math.tau)
    for step in range(rnd.randint(14, 40)):
        px, py = int(x) % 128, int(y) % 160
        c = mix((120, 92, 255), (196, 236, 255), rnd.random())
        hide[py][px] = shade(c, 0)
        glow[py][px] = shade(c, 0)
        for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            qx, qy = (px + ox) % 128, (py + oy) % 160
            if glow[qy][qx][3] == 0:
                glow[qy][qx] = (34, 24, 84, 255)
        way += rnd.uniform(-0.7, 0.7)
        x += math.cos(way)
        y += math.sin(way)

# Bone mask: 128..256 by 0..64. Hairline fractures, soot in the hollows.
for y in range(64):
    for x in range(128, 256):
        c = mix((206, 212, 232), (150, 154, 186), 0.5 + 0.5 * math.sin(x * 0.21 + math.sin(y * 0.3) * 1.4))
        hide[y][x] = shade(c, rnd.randint(-9, 9) - (26 if rnd.random() < 0.05 else 0))
for n in range(16):
    x, y, way = rnd.uniform(128, 255), rnd.uniform(0, 63), rnd.uniform(0, math.tau)
    for step in range(rnd.randint(8, 22)):
        hide[int(y) % 64][128 + int(x) % 128] = (62, 58, 92, 255)
        way += rnd.uniform(-0.8, 0.8)
        x += math.cos(way)
        y += math.sin(way)

# Moon shards: 128..192 by 64..128, bright along diagonal facets.
for y in range(64, 128):
    for x in range(128, 192):
        facet = ((x + y) // 5) % 3
        c = ((226, 236, 255), (168, 184, 240), (128, 132, 214))[facet]
        hide[y][x] = shade(c, rnd.randint(-6, 6))
        glow[y][x] = shade(mix((0, 0, 0), c, (0.72, 0.42, 0.28)[facet]), 0)

# Horn and claw: 192..256 by 64..128, banded.
for y in range(64, 128):
    for x in range(192, 256):
        c = mix((64, 56, 84), (20, 16, 32), (y % 5) / 5)
        hide[y][x] = shade(c, rnd.randint(-5, 5))

# Eyes and the light in its throat: 0..64 by 192..224.
for y in range(192, 224):
    for x in range(64):
        c = (255, 246, 214) if x < 32 else mix((150, 110, 255), (220, 240, 255), rnd.random())
        hide[y][x] = shade(c, 0)
        glow[y][x] = shade(c, 0)

save('hollowmaw', hide)
save('hollowmaw_glow', glow)

# In the last phase the same light turns red.
rage = [[(min(255, int(r * 0.45 + b * 0.75)), int(g * 0.22), int(b * 0.26), a) for r, g, b, a in row] for row in glow]
save('hollowmaw_rage', rage)
