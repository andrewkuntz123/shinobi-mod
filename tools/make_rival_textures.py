"""Paints the rivals, the squad, the captain, the examiner, the swap log and the sealing tag. Run from the project root."""
import math, pathlib, random, struct, zlib

OUT = pathlib.Path('src/main/resources/assets/hollowmoon/textures')

def save(path, px):
    h, w = len(px), len(px[0])
    raw = b''.join(b'\0' + b''.join(bytes(p) for p in row) for row in px)
    chunk = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    (OUT / f'{path}.png').write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
        + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))

def shade(c, d):
    return tuple(max(0, min(255, round(v + d))) for v in c) + (255,)

def mix(a, b, k):
    return tuple(x + (y - x) * max(0, min(1, k)) for x, y in zip(a, b))

def person(path, seed, skin, hair, cloth, trim, scarf, eyes, mask=None, pattern=None):
    """Layout of ResidentModel: 64x64, head, hair shell, body, limbs, then cloth for hat, robe and sleeves."""
    rnd = random.Random(seed)
    px = [[(0, 0, 0, 0)] * 64 for _ in range(64)]
    def rect(x0, y0, w, h, paint):
        for y in range(h):
            for x in range(w):
                px[y0 + y][x0 + x] = paint(x, y)
    def fabric(x, y):
        c = mix(cloth, tuple(v * 0.62 for v in cloth), 0.5 + 0.5 * math.sin(x * 0.9 + 0.4 * math.sin(y * 0.5)))
        if pattern and pattern(x, y):
            c = trim
        return shade(c, rnd.randint(-5, 5))
    rect(0, 0, 32, 16, lambda x, y: shade(skin, rnd.randint(-4, 4)))
    def hairline(x, y):
        # Front of the head is x 8..15, y 8..15; the crown is y 0..7.
        front = 8 <= x < 16 and y >= 8
        if front and y >= 10 + (x * 7 + seed) % 2:
            return (0, 0, 0, 0)
        if y >= 14 and not (24 <= x < 32):
            return (0, 0, 0, 0)
        return shade(mix(hair, tuple(v * 1.35 for v in hair), 0.5 + 0.5 * math.sin(x * 2.1)), rnd.randint(-6, 6))
    rect(32, 0, 32, 16, hairline)
    for x, eye in ((9, 0), (10, 1), (13, 1), (14, 0)):
        px[12][x] = eyes + (255,) if eye else (244, 244, 248, 255)
    for x in (9, 10, 13, 14):
        px[11][x] = shade(hair, -10)
    px[14][11] = px[14][12] = shade(skin, -46)
    if mask:
        rect(0, 13, 32, 3, lambda x, y: shade(mask, rnd.randint(-5, 5) - (14 if y == 0 else 0)))
    rect(16, 16, 24, 16, fabric)
    for y in range(20, 32):                       # crossed collar and sash
        k = y - 20
        for x in (20 + k, 27 - k):
            if 20 <= x < 28 and k < 5:
                px[y][x] = shade(trim, rnd.randint(-6, 6))
    rect(16, 28, 24, 2, lambda x, y: shade(trim, rnd.randint(-8, 8)))
    rect(40, 16, 16, 16, lambda x, y: fabric(x, y) if y < 13 else shade(skin, rnd.randint(-4, 4)))
    rect(0, 16, 16, 16, lambda x, y: shade(mix(cloth, (24, 24, 34), 0.62), rnd.randint(-4, 4)) if y < 12 else shade((206, 196, 172) if y == 12 else (44, 38, 44), rnd.randint(-5, 5)))
    rect(56, 16, 8, 16, lambda x, y: shade(mix(scarf, tuple(v * 0.7 for v in scarf), y / 16), rnd.randint(-5, 5)))
    rect(0, 32, 64, 16, lambda x, y: shade(mix(trim, tuple(v * 0.8 for v in trim), (x + y) % 2), rnd.randint(-8, 8)))
    rect(0, 48, 64, 16, lambda x, y: shade(trim, rnd.randint(-6, 6)) if y in (13, 15) and x < 32 or 32 <= x and y == 10 else fabric(x, y))
    save('entity/' + path, px)

waves = lambda x, y: (y + round(1.4 * math.sin(x * 0.8))) % 6 == 0
bells = lambda x, y: (x % 6, y % 6) in ((2, 2), (3, 2), (2, 3), (3, 3), (2, 1))
petals = lambda x, y: ((x + 3 * (y // 6)) % 6 - 2) ** 2 + (y % 6 - 2) ** 2 == 1
embers = lambda x, y: (x * 5 + y * 3) % 17 == 0 or (y > 11 and (x + y) % 3 == 0)
strokes = lambda x, y: (x * 2 + y) % 11 < 2 and y % 5 != 0

person('rival_mist', 1, (214, 196, 186), (196, 214, 222), (58, 104, 124), (196, 232, 236), (120, 196, 210), (60, 170, 190), mask=(44, 78, 98), pattern=waves)
person('rival_needle', 2, (190, 150, 126), (64, 48, 92), (92, 76, 138), (226, 206, 150), (198, 168, 240), (150, 110, 220), pattern=bells)
person('rival_iron', 3, (156, 112, 88), (74, 48, 42), (96, 70, 66), (204, 142, 110), (146, 62, 52), (190, 96, 60), mask=(118, 120, 128), pattern=petals)
person('rival_kiln', 4, (224, 178, 146), (178, 70, 38), (66, 46, 52), (242, 154, 66), (240, 120, 44), (230, 120, 30), pattern=embers)
person('rival_ink', 5, (200, 196, 204), (30, 28, 42), (48, 48, 66), (176, 178, 206), (24, 24, 36), (120, 120, 170), mask=(26, 26, 38), pattern=strokes)
person('suzu', 6, (232, 196, 170), (92, 56, 60), (66, 142, 146), (244, 226, 184), (240, 190, 96), (70, 130, 120), pattern=bells)
person('jiro', 7, (134, 92, 70), (34, 30, 36), (132, 94, 58), (90, 116, 92), (200, 172, 110), (90, 70, 50), pattern=lambda x, y: x % 8 == 0)
person('sorrel', 8, (176, 128, 100), (168, 168, 176), (74, 62, 104), (216, 178, 98), (176, 60, 70), (110, 130, 90), pattern=lambda x, y: (x + y) % 9 == 0)
person('odalys', 9, (108, 74, 60), (220, 212, 204), (38, 50, 76), (238, 206, 132), (238, 206, 132), (210, 160, 60), pattern=lambda x, y: y % 7 == 0 and x % 2 == 0)
person('lamplighter', 10, (206, 160, 128), (92, 74, 60), (54, 58, 92), (255, 206, 120), (255, 190, 90), (120, 100, 70), pattern=embers)
person('carpenter', 11, (150, 106, 80), (52, 40, 36), (142, 104, 66), (222, 188, 134), (92, 128, 104), (80, 60, 40), pattern=lambda x, y: x % 6 == 0)
person('fisher', 12, (222, 184, 152), (120, 118, 122), (70, 116, 134), (206, 230, 228), (226, 214, 180), (70, 110, 130), pattern=waves)
person('teakeeper', 13, (124, 84, 66), (40, 34, 40), (92, 122, 80), (232, 226, 196), (188, 92, 80), (110, 90, 60), pattern=petals)

rnd = random.Random(3)
def bark(x, y):
    line = (x * 13 + (y // 2) * 7) % 23 < 3 and y % 4 < 2
    return shade((54, 48, 50) if line else (222, 214, 200), rnd.randint(-8, 8))
def rings(cx, cy):
    return lambda x, y: shade(mix((206, 168, 116), (156, 112, 70), 0.5 + 0.5 * math.sin(2.4 * math.hypot(x - cx, y - cy))), rnd.randint(-6, 6))
px = [[bark(x, y) for x in range(64)] for y in range(32)]
for x0 in (9, 18):
    for y in range(9):
        for x in range(9):
            px[y][x0 + x] = rings(4, 4)(x, y)
for y in range(9):                                # the tag: one crooked brush stroke
    for x in range(10):
        ink = (x % 5, y) in ((2, 1), (2, 2), (1, 3), (2, 3), (3, 3), (2, 4), (3, 5), (1, 6), (2, 6), (2, 7))
        px[8 + y][36 + x] = (176, 44, 54, 255) if ink else shade((240, 230, 200), rnd.randint(-5, 5))
save('entity/swap_log', px)

PAL = {'.': (0, 0, 0, 0), 'k': (22, 20, 44, 255), 'p': (236, 226, 198, 255), 'q': (206, 192, 160, 255), 'g': (255, 201, 74, 255), 'b': (108, 123, 216, 255), 'n': (46, 60, 158, 255), 'r': (196, 58, 74, 255), 'w': (255, 255, 255, 255)}
TAG = ['.....kkkkkk.....', '....krrrrrrk....', '....kpppppqk....', '....kbppppbk....', '....kbbppbbk....', '....kbbbbbbk....', '....kggbbggk....', '....kgwbbgwk....',
    '....kggbbggk....', '....kbbggbbk....', '....kpbnnbqk....', '....kpbnnbqk....', '....kppbbpqk....', '....krprprqk....', '....kpppppqk....', '.....kkkkkk.....']
save('item/sealing_tag', [[PAL[c] for c in row] for row in TAG])
