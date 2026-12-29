import os, struct, sys, zlib

out = sys.argv[1]

def save(name, width, height, pixel):
    rows = b""
    for y in range(height):
        rows += b"\0"
        for x in range(width):
            value, alpha = pixel(x, y)
            rows += bytes([value, value, value, alpha])
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    path = os.path.join(out, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as file:
        file.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
                   + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b""))

SHADES = {".": (0, 0), "k": (8, 255), "d": (70, 255), "m": (130, 255), "l": (190, 255), "h": (235, 255), "w": (255, 255), "s": (255, 130), "t": (255, 60)}

def art(name, rows, flip_x=False, flip_y=False):
    if flip_y:
        rows = rows[::-1]
    if flip_x:
        rows = [row[::-1] for row in rows]
    assert len({len(row) for row in rows}) == 1, name
    save(name, len(rows[0]), len(rows), lambda x, y: SHADES[rows[y][x]])

def edge(x, y):
    return min(x, y, 19 - x, 19 - y)

def corner(x, y):
    return min(x, 19 - x) + min(y, 19 - y)

def astra_slot(x, y):
    c, e = corner(x, y), edge(x, y)
    if c < 2: return 0, 0
    if e == 0 or c == 2: return (255 if x + y < 14 else 150), (230 if x + y < 14 else 170)
    if e == 1: return 90, 110
    return 60, 60 + (19 - y) * 3

def dungeons_slot(x, y):
    c, e = corner(x, y), edge(x, y)
    if c == 0: return 0, 0
    if e == 0: return 8, 255
    if e == 1: return (240 if y == 1 or x == 1 else 95), 255
    if e == 2: return (130 if c > 4 else 255), 255
    if e == 3: return 10, 230
    return 45 - abs(x - 9) - abs(y - 9), 230

def bedrock_slot(x, y):
    e = edge(x, y)
    if e == 0 and (y == 0 or x == 0) and x != 19 and y != 19: return 70, 255
    if e == 0: return 220, 255
    return 40, 170

save("astra/slot", 20, 20, astra_slot)
save("dungeons/slot", 20, 20, dungeons_slot)
save("bedrock/slot", 20, 20, bedrock_slot)

bracket = [
    ".kkkkkkk.",
    "kwhhhhlmk",
    "khlmmmdkk",
    "khmkkkk..",
    "khmk.....",
    "khmk.....",
    "kldk.....",
    "kmkk.....",
    ".k.......",
]
art("dungeons/corner_top_left", bracket)
art("dungeons/corner_top_right", bracket, flip_x=True)
art("dungeons/corner_bottom_left", bracket, flip_y=True)
art("dungeons/corner_bottom_right", bracket, flip_x=True, flip_y=True)

art("dungeons/gem", [
    "......k......",
    ".....kwk.....",
    "....kwhlk....",
    "...kwhhllk...",
    "..kwhhhlllk..",
    ".kwhhwwlllmk.",
    "kwhhhwhlllmmk",
    ".klllhllmmdk.",
    "..klllmmmdk..",
    "...kllmmdk...",
    "....klmdk....",
    ".....kdk.....",
    "......k......",
])

art("astra/star", [
    ".....t.....",
    ".....s.....",
    ".....h.....",
    "....tht....",
    "...tlwlt...",
    "tshhwwwhhst",
    "...tlwlt...",
    "....tht....",
    ".....h.....",
    ".....s.....",
    ".....t.....",
])
