"""Generate offline Android assets from the adjacent Go checkout."""
import json
import struct
import zipfile
from datetime import date
from pathlib import Path

root = Path(__file__).resolve().parents[1]
source = root.parent / "jadwal-sholat-api/data"
assets = root / "app/src/main/assets"
cities = json.loads((source / "cities.json").read_text())
fields = ("id", "lokasi", "lat", "lng", "elevation", "timezone", "provinsi", "alias")
with (assets / "cities.tsv").open("w", encoding="utf8") as out:
    for city in cities:
        print(*(city.get(k, "") for k in fields), sep="\t", file=out)

# Each record contains the epoch day and eight unsigned minute values.
blocks = {}
with zipfile.ZipFile(source / "sihat.zip") as archive:
    for name in sorted(archive.namelist()):
        code, year, month = name[:-5].split("-")
        block = blocks.setdefault(code, bytearray())
        for day, row in enumerate(json.loads(archive.read(name)), 1):
            current = date(int(year), int(month), day)
            assert row[0].endswith(current.strftime("%d/%m/%Y"))
            minutes = [int(t[:2])*60 + int(t[3:]) for t in row[1:]]
            assert all(0 <= t < 1440 for t in minutes)
            block.extend(struct.pack(">i8H", (current-date(1970, 1, 1)).days, *minutes))
with (assets / "sihat.bin").open("wb") as out:
    out.write(struct.pack(">i", len(blocks)))
    for code, block in blocks.items():
        out.write(struct.pack(">ii", int(code), len(block)//20))
    for block in blocks.values():
        out.write(block)
