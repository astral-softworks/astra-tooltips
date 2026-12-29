import math, os, struct, sys, zlib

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

def outlined(rows):
    rows = ["." * (len(rows[0]) + 2)] + ["." + row + "." for row in rows] + ["." * (len(rows[0]) + 2)]
    def solid(x, y):
        return 0 <= y < len(rows) and 0 <= x < len(rows[0]) and rows[y][x] != "."
    return ["".join(c if c != "." else "k" if solid(x - 1, y) or solid(x + 1, y) or solid(x, y - 1) or solid(x, y + 1) else "."
                    for x, c in enumerate(row)) for y, row in enumerate(rows)]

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
    corner = min(x, 19 - x) + min(y, 19 - y)
    if corner < 2:
        return 0, 0
    if edge(x, y) == 0 or corner == 2:
        return 255, 200
    return 40, 150

def dungeons_slot(x, y):
    c, e = corner(x, y), edge(x, y)
    if c == 0: return 0, 0
    if e == 0: return 8, 255
    if e == 1: return (240 if y == 1 or x == 1 else 95), 255
    if e == 2: return (130 if c > 4 else 255), 255
    if e == 3: return 10, 230
    return 45 - abs(x - 9) - abs(y - 9), 230

def bedrock_slot(x, y):
    if corner(x, y) == 0: return 0, 0
    if edge(x, y) == 0: return 255, 210
    if edge(x, y) == 1: return 0, 120
    return 60, 90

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
    "....k....",
    "...kwk...",
    "..kwhwk..",
    ".khhwhhk.",
    "khhwwwhhk",
    ".kllwllk.",
    "..kmlmk..",
    "...kdk...",
    "....k....",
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

crest = outlined([row + row[-2::-1] for row in [
    "............h",
    "......l....hw",
    "...l..hl..hkw",
    "l..hl.khl.hkh",
    "hl.khl.khlkhw",
    "khhkkhhkkhhhw",
]])
art("bedrock/crest_top", crest)
art("bedrock/crest_bottom", crest, flip_y=True)

curl = outlined([
    "..hhwhhl",
    ".hwkkmd.",
    "hwhhk...",
    "hkhw....",
    "wkk.....",
    "hm......",
    "hd......",
    "l.......",
])
art("bedrock/corner_top_left", curl)
art("bedrock/corner_top_right", curl, flip_x=True)
art("bedrock/corner_bottom_left", curl, flip_y=True)
art("bedrock/corner_bottom_right", curl, flip_x=True, flip_y=True)

def create_slot(x, y):
    e = edge(x, y)
    if e == 0: return 14, 255
    if e == 1: return (110 if y == 1 or x == 1 else 235), 255
    return 24, 255

save("create/slot", 20, 20, create_slot)

def cog_frame(frame, size=23, teeth=8, radius=9.6, plate=5.6, half=1.75):
    turn = frame * math.pi / 32
    middle = (size - 1) / 2
    def local(x, y, angle):
        dx, dy = x - middle, y - middle
        return dx * math.cos(angle) + dy * math.sin(angle), dy * math.cos(angle) - dx * math.sin(angle)
    def inside(x, y, angle, reach):
        u, v = local(x, y, angle)
        return max(abs(u), abs(v)) <= reach
    def solid(x, y):
        if inside(x, y, turn, plate) or inside(x, y, turn + math.pi / 4, plate):
            return True
        for i in range(teeth):
            u, v = local(x, y, turn + i * math.tau / teeth)
            if 0 < u <= radius and abs(v) <= half:
                return True
        return False
    def pixel(x, y):
        if not solid(x, y):
            near = solid(x - 1, y) or solid(x + 1, y) or solid(x, y - 1) or solid(x, y + 1)
            return (14, 255) if near else (0, 0)
        if inside(x, y, turn, 1.6): return 200, 255
        if inside(x, y, turn, 2.7): return 22, 255
        if inside(x, y, turn, 4.6): return (225 if y <= middle else 200), 255
        if inside(x, y, turn, plate): return 150, 255
        if not solid(x, y - 1) or not solid(x - 1, y): return 240, 255
        if not solid(x, y + 1) or not solid(x + 1, y): return 105, 255
        return 170, 255
    return pixel

for frame in range(16):
    save(f"create/cog_{frame}", 23, 23, cog_frame(frame))
