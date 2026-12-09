#!/usr/bin/env python3
"""Extract only the approved comic illustration, excluding all baked dialogue."""
from argparse import ArgumentParser
from collections import OrderedDict
from pathlib import Path
from tempfile import TemporaryDirectory
import struct
import subprocess

parser = ArgumentParser(description=__doc__)
parser.add_argument("master", type=Path)
args = parser.parse_args()
assets = Path(__file__).resolve().parents[1] / "app/src/main/assets/prologue"
head = (assets / "timeline.tsv").read_text(encoding="utf-8").splitlines()[0].split("\t")
assert head[0] == "PDP1"
with TemporaryDirectory(prefix="illustrated-prologue-") as tmp:
    directory = Path(tmp)
    subprocess.run([
        "ffmpeg", "-nostdin", "-v", "error", "-i", str(args.master.resolve()),
        "-map", "0:v:0", "-vf", f"fps={head[1]},crop=1022:422:65:69:exact=1",
        "-an", "-c:v", "libwebp", "-quality", "82", "-compression_level", "3",
        "-threads", "4", str(directory / "%04d.webp"),
    ], check=True)
    files = sorted(directory.glob("*.webp"))
    assert len(files) == int(head[2]), (len(files), head[2])
    entries: OrderedDict[bytes, int] = OrderedDict()
    index = []
    for file in files:
        blob = file.read_bytes()
        if blob not in entries:
            entries[blob] = len(entries)
        index.append(entries[blob])
    scratch = assets / "panels.pdc.tmp"
    with scratch.open("wb") as out:
        out.write(struct.pack(">III", 0x50444331, len(index), len(entries)))
        out.write(struct.pack(f">{len(index)}I", *index))
        out.write(struct.pack(f">{len(entries)}I", *(len(blob) for blob in entries)))
        for data in entries:
            out.write(data)
    scratch.replace(assets / "panels.pdc")
    print(len(index), "samples,", len(entries), "distinct pictures,", (assets / "panels.pdc").stat().st_size, "bytes")
