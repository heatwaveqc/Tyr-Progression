#!/usr/bin/env python3
"""TMM #1035: owner-selected Neo Vitae and Botania, plus surveyed Dragon Survival.
Hash-check both sides, enumerate native references and literal mixin anchors.
Diagnostic only; an observed ABI difference is not a license to widen gates.
"""
import difflib
import re
import tempfile
from pathlib import Path
from audit_jawr_target_abi import ROOT, classes, javap
from audit_ans_target_abi import fetch, MR, CF
from audit_mixin_anchors import report

PINS = {
    "neo": (
        ("com.breakinblocks.neovitae.", MR+"rvaW4C93/versions/AMCHcyqH/neovitae-1.21.1-1.1.54.jar",
         "sha512", "733329d33fe278e6f95841ed93a068500f5775153c0db32ff8e39da775fe67d26434dbbe29f6aa1001869da89c98c2148c9bce8ce3a2a2fc493590dfdb5276db"),
        ("com.breakinblocks.neovitae.", MR+"rvaW4C93/versions/BbmpgYXw/neovitae-1.21.1-1.1.55.jar",
         "sha256", "b151a085eeb65e147d4f45f138faa774096d9139ef5953ddd2d0cd2755ffaff3"),
    ),
    "botania": (
        ("velrondevs.botania.", CF+"9577/651/Botania-Revived-1.21.1-2.0.2-NeoForge.jar",
         "sha1", "b333e5ac4fd55b0e8822238ced0b25b193db9628"),
        ("velrondevs.botania.", CF+"10043/802/Botania-Revived-1.21.1-3.0.1-NeoForge.jar",
         "sha256", "e462f9da2b32d9dbad44ad7947c82b032fd3969bd56bc6815ff6d8aa11210bf9"),
    ),
    "dragon": (
        ("by.dragonsurvivalteam.dragonsurvival.", CF+"9539/454/DragonSurvival-1.21.1-v2.0.74-09.11.2026-all.jar",
         "sha1", "e11429dda4688711e174625bb7420873a255a715"),
        ("by.dragonsurvivalteam.dragonsurvival.", CF+"9947/992/DragonSurvival-1.21.1-v2.0.76-30.11.2026-all.jar",
         "sha1", "67521cb93afcbc9ec6bee2c89d28eb1776c71629"),
    ),
}
REF = re.compile(r"(?:com[./]breakinblocks[./]neovitae|velrondevs[./]botania|by[./]dragonsurvivalteam[./]dragonsurvival)(?:[./][A-Za-z_$][A-Za-z0-9_$]*)+")

def main():
    refs = set()
    for path in (ROOT / "src/main/java").rglob("*.java"):
        refs.update(x.replace("/", ".") for x in REF.findall(path.read_text(encoding="utf-8")))
    with tempfile.TemporaryDirectory() as tmp:
        for key, (baseline, target) in PINS.items():
            old, new = (Path(tmp) / (key + suffix + ".jar") for suffix in ("-old","-new"))
            fetch(baseline, old)
            fetch(target, new)
            prefix = baseline[0]
            before, after = classes(old), classes(new)
            selected = {c for c in before | after if c.startswith(prefix)
                        and any(r == c or r.startswith(c+".") or c.startswith(r+"$") for r in refs)}
            print("ADDITIONAL_CLASS_CENSUS",key,len(selected),flush=True)
            if not selected:
                raise ValueError("no referenced provider classes: "+key)
            for name in sorted(selected):
                if name not in before or name not in after:
                    print("ADDITIONAL_CLASS_CHANGED",name,"old",name in before,"new",name in after,flush=True)
                    continue
                a,b = javap(old,name),javap(new,name)
                print("ADDITIONAL_CLASS_ABI",name,"same" if a==b else "changed",flush=True)
                if a!=b:
                    print("\n".join(difflib.unified_diff(a,b,fromfile="old",tofile="target",lineterm="")),flush=True)
            for ref in sorted(r for r in refs if r.startswith(prefix) and
                              not any(r==c or r.startswith(c+".") for c in selected)):
                print("ADDITIONAL_UNRESOLVED_REFERENCE",ref,flush=True)
            report(old,new,prefix)
    print("ADDITIONAL_REPORT_COMPLETE; do not infer runtime acceptance",flush=True)

if __name__ == "__main__":
    main()
