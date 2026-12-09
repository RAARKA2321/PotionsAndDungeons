"""Generate the Windows launcher artwork and reproducible x64 resource object."""
from io import BytesIO
from pathlib import Path
from struct import pack

from PIL import Image, ImageDraw

here = Path(__file__).resolve().parent
sizes = (16, 20, 24, 32, 40, 48, 64, 96, 128, 256)
scale = 4
im = Image.new("RGBA", (256 * scale,) * 2)
draw = ImageDraw.Draw(im)


def bounds(box):
    return tuple(v * scale for v in box)


def line(points, color, width):
    draw.line([bounds(p) for p in points], fill=color, width=width * scale, joint="curve")


def rect(box, radius, color):
    draw.rounded_rectangle(bounds(box), radius * scale, fill=color)


def ellipse(box, color):
    draw.ellipse(bounds(box), fill=color)


# Lantern-lit stone arch framing one glass vial. The larger silhouettes are
# deliberate: cork, vial and arch should still read at taskbar scale.
rect((6, 6, 250, 250), 50, "#271b19")
rect((11, 11, 245, 245), 46, "#77553a")
rect((15, 15, 241, 241), 43, "#1b1920")
rect((23, 23, 233, 233), 37, "#15161e")
draw.arc(bounds((50, 29, 206, 185)), 180, 360, "#b17945", 15 * scale)
draw.arc(bounds((56, 34, 200, 177)), 180, 360, "#f5c47a", 6 * scale)
line([(57, 106), (57, 203), (42, 203)], "#b17945", 15)
line([(199, 106), (199, 203), (214, 203)], "#b17945", 15)
line([(57, 105), (57, 200), (42, 200)], "#f5c47a", 5)
line([(199, 105), (199, 200), (214, 200)], "#d99c5f", 5)
rect((35, 207, 221, 219), 4, "#77553a")

# Glass lip and diagonally moody teal liquid, edged with bright highlights.
rect((112, 68, 144, 88), 5, "#d9a76c")
rect((110, 84, 146, 128), 6, "#a9e5d6")
ellipse((81, 113, 175, 203), "#b4f0d9")
ellipse((88, 119, 168, 196), "#20474d")
rect((117, 93, 139, 133), 4, "#20474d")
ellipse((92, 142, 164, 193), "#45bbad")
ellipse((94, 148, 161, 193), "#309a94")
ellipse((106, 153, 116, 163), "#adedd8")
ellipse((126, 166, 134, 174), "#9ee3cf")
ellipse((144, 152, 149, 157), "#c5f4e1")
draw.arc(bounds((93, 124, 161, 193)), 174, 245, "#e0f9e8", 4 * scale)
rect((108, 85, 148, 95), 4, "#d4f8e8")

frames = []
for size in sizes:
    picture = im.resize((size, size), Image.Resampling.LANCZOS)
    buf = BytesIO()
    picture.save(buf, format="PNG", optimize=True)
    frames.append(buf.getvalue())

grp = pack("<HHH", 0, 1, len(sizes))
ico = grp
offset = 6 + 16 * len(sizes)
for index, (size, frame) in enumerate(zip(sizes, frames), 1):
    entry = pack("<BBBBHHI", size & 255, size & 255, 0, 0, 1, 32, len(frame))
    ico += entry + pack("<I", offset)
    grp += entry + pack("<H", index)
    offset += len(frame)
(here / "potions.ico").write_bytes(ico + b"".join(frames))

# PE resource tree: RT_ICON (one leaf per size), RT_GROUP_ICON, language 1033.
resources = {3: dict(enumerate(frames, 1)), 14: {1: grp}}
section = bytearray()
leaves = []


def directory(entries, depth=0):
    start = len(section)
    section.extend(pack("<IIHHHH", 0, 0, 0, 0, 0, len(entries)))
    section.extend(bytes(8 * len(entries)))
    for n, (key, value) in enumerate(sorted(entries.items())):
        child = len(section)
        if depth == 2:
            section.extend(bytes(16))
            leaves.append((child, value))
        else:
            directory({1033: value} if depth == 1 else value, depth + 1)
            child |= 0x80000000
        section[start + 16 + 8*n:start + 24 + 8*n] = pack("<II", key, child)


directory(resources)
relocations = bytearray()
for address, data in leaves:
    section.extend(bytes((-len(section)) % 4))
    section[address:address+16] = pack("<IIII", len(section), len(data), 0, 0)
    section.extend(data)
    # IMAGE_REL_AMD64_ADDR32NB: the linker converts section offset to image RVA.
    relocations.extend(pack("<IIH", address, 0, 3))

raw = 20 + 40
reloc = raw + len(section)
symbols = reloc + len(relocations)
coff = pack("<HHIIIHH", 0x8664, 1, 0, symbols, 1, 0, 0)
coff += pack("<8sIIIIIIHHI", b".rsrc", 0, 0, len(section), raw, reloc, 0, len(leaves), 0, 0x40300040)
coff += section + relocations
coff += pack("<8sIhHBBI", b".rsrc", 0, 1, 0, 3, 0, 4)
(here / "icon_windows_amd64.syso").write_bytes(coff)
