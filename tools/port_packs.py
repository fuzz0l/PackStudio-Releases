"""Provide identical SHA-256 for all paths used by the two 1.1.4 clients."""
from pathlib import Path
import json
import shutil
import zipfile

src = Path("build/distribution/textures.zip")
out = Path("build/ports152")
out.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(src) as z:
    if z.testzip() is not None:
        raise ValueError("Broken resource archive")
    for name in z.namelist():
        if name.endswith("pack.mcmeta"):
            pack = json.loads(z.read(name))["pack"]
            if pack.get("min_format") != [46, 0] or pack.get("max_format") != [97, 1]:
                raise ValueError(name)
for version in ("1.21.11", "26.2", "26.3"):
    shutil.copyfile(src, out / f"textures-{version}.zip")
