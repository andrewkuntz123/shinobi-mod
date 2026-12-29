"""Paints the 16x16 item textures from scratch. Run from the project root."""
import math, pathlib, struct, zlib

OUT = pathlib.Path('src/main/resources/assets/hollowmoon/textures/item')
OUT.mkdir(parents=True, exist_ok=True)

def save(name, px):
    raw = b''.join(b'\0' + b''.join(bytes(p) for p in row) for row in px)
    chunk = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    (OUT / f'{name}.png').write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 6, 0, 0, 0))
        + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))

PALETTE = {'.': (0, 0, 0, 0), 'k': (22, 20, 44), 'd': (66, 70, 128), 'm': (136, 150, 214), 'l': (204, 216, 250), 'w': (255, 255, 255),
    'v': (122, 92, 230), 'b': (62, 40, 34), 'n': (104, 70, 52), 'g': (216, 178, 98), 'r': (196, 58, 74), 'p': (232, 222, 196)}

def art(name, rows):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
    save(name, [[PALETTE[c] if len(PALETTE[c]) == 4 else PALETTE[c] + (255,) for c in r] for r in rows])

art('moonsteel_ingot', [
    '................', '................', '................', '................', '......kkkkkkk...', '.....kwlllllmk..',
    '....kwllvllmmdk.', '...kwlllvvmmdkk.', '..kkkkkkkkkkdmk.', '..kllllllmmkddk.', '..klmvmmmmdkdk..', '..kmmvvmmddkk...',
    '..kddddddddk....', '..kkkkkkkkkk....', '................', '................'])
art('ink_bomb', [
    '................', '..........rg....', '.........r......', '........n.......', '.......nn.......', '.....kkkkkk.....',
    '....kdddddkk....', '...kdmmdpppkk...', '...kdmdppkpdk...', '...kdddpkppdk...', '...kddpppkpdk...', '...kkdppkppkk...',
    '....kkpppkkk....', '.....kkkkkk.....', '................', '................'])
art('crescent_blade', [
    '............kkk.', '..........kkwwk.', '.........kwwlk..', '........kwllk...', '.......kwlmk....', '......kwlmk.....',
    '.....kwlvk......', '....kwlvk.......', '.gk.kllmk.......', '.kgkklmk........', '..kggkk.........', '...kggk.........',
    '..kbkkgk........', '.kbnk.kgk.......', 'krbk...kk.......', 'kkk.............'])
def contract(name, mark):
    rows = ['................', '..kkkkkkkkkkkk..', '.kgbbbbbbbbbbgk.', '.kgnnnnnnnnnngk.', '..kkkkkkkkkkkk..', '...kppppppppk...', '...kppppppppk...', '...kppppppppk...',
        '...kppppppppk...', '...kppppppppk...', '...kppppppppk...', '..kkkkkkkkkkkk..', '.kgbbbbbbbbbbgk.', '.kgnnnnnnnnnngk.', '..kkkkkkkkkkkk..', '................']
    for y, line in enumerate(mark):
        rows[5 + y] = '...k' + ''.join(m if m != '.' else 'p' for m in line) + 'k...'
    art(name, rows)
contract('pangolin_contract', ['........', '.dddddd.', '..d..d..', '..dddd..', '..d..d..', '..d..d..'])
contract('moth_contract', ['........', 'v..vv..v', 'vvvvvvvv', '.vvvvvv.', '..v..v..', '........'])
px = []
for y in range(16):                       # a thin crescent with one bright edge
    row = []
    for x in range(16):
        outer = math.hypot(x - 7.5, y - 7.5)
        inner = math.hypot(x - 10.6, y - 5.2)
        if outer <= 6.9 and inner > 5.3:
            edge = outer > 6.0 or inner < 6.0
            row.append((22, 20, 44, 255) if edge and outer > 6.0 else (255, 255, 255, 255) if edge else (150, 164, 226, 255))
        else:
            row.append((0, 0, 0, 0))
    px.append(row)
save('moon_sliver', px)
