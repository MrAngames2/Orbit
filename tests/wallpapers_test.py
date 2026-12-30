"""Check the ordered wallpaper catalog against the packaged files."""
import hashlib
from pathlib import Path
import re
import zipfile

with zipfile.ZipFile("Orbit.apk") as apk:
    catalog = apk.read("assets/walls.txt").decode().splitlines()
    seen = set()
    for row in catalog:
        name, digest = row.split(" ")
        assert re.fullmatch(r"dots/[a-z]+\.jpg", name), name
        data = apk.read("assets/" + name)
        assert data.startswith(b"\xff\xd8") and data.endswith(b"\xff\xd9"), name
        assert hashlib.sha256(data).hexdigest() == digest, name
        assert digest not in seen, name
        seen.add(digest)
    assert len(seen) == len([n for n in apk.namelist() if n.startswith("assets/dots/")])
    assert "dots/skyh.jpg" in {line.split()[0] for line in catalog}
    print(len(seen), "unique bundled wallpapers")
