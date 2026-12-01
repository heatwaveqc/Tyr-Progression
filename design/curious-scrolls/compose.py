"""Offline asset composition, no image generation. Requires Pillow and pinned mod JARs.
Run: python compose.py /path/to/mods [--check]
Add a reviewed native icon source (or explicit reuse) to sprite-sources.json,
and a matching canonical entry to the catalogue. Does not modify gameplay data.
The original approved parchment is the committed shared 32px base texture.
"""
import argparse
import hashlib
import io
import json
from pathlib import Path
import re
import zipfile
from PIL import Image

HERE = Path(__file__).resolve().parent
RES = HERE.parent.parent / "src/main/resources"
ASSETS = RES / "assets/tyr_progression"
TEXTURES = ASSETS / "textures/item/curious_scroll"
MODELS = ASSETS / "models/item"

def canonical_json(obj):
    return json.dumps(obj, indent=2) + "\n"

def glyph(raw, source, manifest):
    if hashlib.sha256(raw).hexdigest() != source["sha256"]:
        raise ValueError("Native sprite bytes differ from audited pin")
    image = Image.open(io.BytesIO(raw)).convert("RGBA")
    background = source["background_rgb"]
    color = tuple(manifest["ink_rgb"])
    ink = Image.new("RGBA", image.size)
    ink.putdata([(*color, 0 if background is not None and (r,g,b) == tuple(background) else a)
                 for r,g,b,a in image.getdata()])
    box = ink.getbbox()
    if not box:
        raise ValueError("Empty native glyph")
    ink = ink.crop(box)
    max_size = manifest["glyph_max"]
    ink.thumbnail((max_size, max_size), Image.Resampling.NEAREST)
    side = manifest["canvas"]
    layer = Image.new("RGBA", (side,side))
    layer.alpha_composite(ink, ((side-ink.width)//2, (side-ink.height)//2))
    return layer

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mods", type=Path)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    manifest = json.loads((HERE / "sprite-sources.json").read_text())
    catalogue = json.loads((RES / "tyr_progression/curious_scroll_catalogue.json").read_text())
    sources, reuse = manifest["sources"], manifest["reuse"]
    approved = {e["slot"] for e in catalogue["entries"]}
    assert manifest["schema"] == 1 and manifest["canvas"] == 32
    assert set(sources).isdisjoint(reuse) and set(sources) | set(reuse) == approved
    assert all(re.fullmatch(r"[a-z0-9_]+", s) for s in approved)
    assert set(reuse.values()) <= set(sources)
    base = Image.open(TEXTURES / manifest["base"]).convert("RGBA")
    assert base.size == (32,32)
    for slot, source in sources.items():
        with zipfile.ZipFile(args.mods / source["jar"]) as jar:
            layer = glyph(jar.read(source["path"]), source, manifest)
        target = TEXTURES / (slot + ".png")
        if args.check:
            actual = Image.open(target).convert("RGBA")
            assert actual.size == layer.size and actual.tobytes() == layer.tobytes(), target
        else:
            layer.save(target, optimize=True)
    for slot in sorted(approved):
        model = {"parent": "tyr_progression:item/curious_scroll_base",
                 "textures": {"layer1": "tyr_progression:item/curious_scroll/" + reuse.get(slot, slot)}}
        target = MODELS / ("curious_scroll_" + slot + ".json")
        if args.check:
            assert json.loads(target.read_text()) == model, target
        else:
            target.write_text(canonical_json(model), encoding="utf-8")
    print(f"PASS: {len(approved)} variants; {len(sources)} native glyphs; {len(reuse)} explicit reuses")

if __name__ == "__main__":
    main()
