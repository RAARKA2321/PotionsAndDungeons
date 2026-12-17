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


# The watching eye. Large shapes survive the smallest taskbar size.
def polygon(points, color):
    draw.polygon([bounds(p) for p in points], fill=color)


def diamond(x, y, w, h, color):
    polygon([(x-w,y), (x,y-h), (x+w,y), (x,y+h)], color)


# Gold and obsidian arched bottle, with an exposed cork.
rect((99, 7, 157, 54), 10, "#351821")
rect((105, 12, 151, 48), 6, "#b86b45")
rect((108, 12, 148, 21), 4, "#ffcf83")
for x in [115, 130, 141]:
    line([(x,24),(x-1,36)], "#804032", 3)
for rim, color in [(0,"#2c1223"),(6,"#ffcf87"),(12,"#814051"),(16,"#261326")]:
    rect((85+rim, 35, 171-rim, 122), 5, color)
    ellipse((22+rim, 62+rim, 234-rim, 252-rim), color)
rect((102,50,154,96), 3, "#261326")
ellipse((46,89,210,230), "#702046")
ellipse((48,106,208,230), "#b62452")
ellipse((56,136,200,225), "#e64768")
draw.arc(bounds((41,82,215,234)), 111, 165, "#ffbb94", 5*scale)
draw.arc(bounds((41,82,215,234)), 16, 74, "#ff7091", 5*scale)
# Almond-shaped eye formed by paired quadratic curves.
def eye(radius, height, color):
    pts = []
    for sign in [-1, 1]:
        for i in range(-40,41):
            x = i/40
            pts.append((round(128+sign*x*radius),round(153+sign*height*(1-x*x))))
    polygon(pts,color)


eye(94,53,"#341028")
eye(86,44,"#ffe1a9")
ellipse((87,112,169,194),"#42152b")
ellipse((93,118,163,188),"#ef4e60")
ellipse((101,127,155,181),"#ff9066")
diamond(128,153,18,44,"#230e24")
ellipse((137,126,151,140),"#fffbea")
diamond(128,211,10,15,"#ffdc9b")
for x in [45,211]:
    diamond(x,64,18,31,"#39192b")
    diamond(x,64,12,23,"#ffcf87")
    diamond(x,64,4,11,"#fff4cf")
rect((75,31,181,63),10,"#341122")
rect((81,36,175,57),6,"#bb6843")
rect((82,36,174,45),4,"#ffe5a5")
diamond(128,52,16,21,"#592034")
diamond(128,52,10,14,"#ff7191")
draw.arc(bounds((39,81,217,235)), 201, 243, "#ffefd1", 6*scale)
im.resize((256,256),Image.Resampling.LANCZOS).save(here.parent / "src/main/resources/potion-eye.png")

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
