#!/usr/bin/env python3
"""Targeted exact-pack Goety/Bumblezone evidence, not automatic runtime admission.

Historical E5b/E6c and special-boss checks selected old artifacts. Compare
the exact old/new native seams and recipe data before changing feature gates.
No native JAR is executed or redistributed.
"""
import difflib
import hashlib
import json
import re
import tempfile
import tomllib
import urllib.request
import zipfile
from pathlib import Path

from audit_jawr_target_abi import ROOT, classes, javap
from audit_mixin_anchors import report, sections, match_selector, count_call
from native_anchor_inventory import report_registered

MR = "https://cdn.modrinth.com/data/"
PINS = {
    "goety": (
        ("4ZVIxU8x/versions/xLTYSsZD/goety-3.2.2.jar", "sha512", "d68103012faad1b74cf96017aa22711d80033d04035e98e5452f4f70d6fbc30c6523b4d3f561fedba798e116055caf598432b472b13e8a11dca07d00468b8b46", "3.2.2"),
        ("4ZVIxU8x/versions/9DZs33ZX/goety-3.2.3.jar", "sha512", "372e59756123de38cc30a521f776f885a52f5317bbde1b95452a6be9dcc6efca8c9d717e4f534b19e21ffbc18d6d071775f3e30929de0b6f6f5e9cb6b520ae74", "3.2.3"),
    ),
    "the_bumblezone": (
        ("38tpSycf/versions/LwGXnQCW/the_bumblezone-7.17.3%2B1.21.1-neoforge.jar", "sha256", "859d87b44d3d17c63f38317ac34d124e30b6de8c3043fa61ee987ff8b1f236d6", "7.17.3+1.21.1-neoforge"),
        ("38tpSycf/versions/AMCf0ZjG/the_bumblezone-7.20.2%2B1.21.1-neoforge.jar", "sha512", "5445e929d9a8b42862c19d8ec17831751a363f02b9cf5b57c078bfc8147d8bd0b931e549fbb8ec39f18edb4f0643a95bd305a6685a7922ff2d9cb4f9aeb7a217", "7.20.2+1.21.1-neoforge"),
    ),
}
PREFIX = {"goety": "com.Polarice3.Goety.", "the_bumblezone": "com.telepathicgrunt.the_bumblezone."}
# Include indirect/reflection seams from the historical audits, not only literal
# class references. The full declarations are retained for changed classes.
FOCUS = {
    "goety": {"SEHelper", "LichdomHelper", "SEImp", "ISoulEnergy", "SoulEnergyEvents", "GoetyEventFactory", "DarkWand", "IOwned", "Owned", "SoulEnergyGui", "MainConfig", "SummonSpell", "ZombieSpell", "SkeletonSpell", "RitualRequirements", "ZombieServant", "AbstractSkeletonServant", "DarkAltarBlockEntity", "RitualRecipe", "Ritual", "CraftItemRitual", "LocateRitual", "SummonRitual", "ConvertRitual", "EnchantItemRitual", "StormEntity", "TeleportRitual", "WaystoneItem", "ModAttributes"},
    "the_bumblezone": {"EssenceBlockWhite", "EssenceBlockEntity", "CosmicCrystalEntity", "BzGeneralConfigs"},
}
METHOD = re.compile(r"(?i)lich|souls?|rescue|death|summon|owner|ritual|finish|convert|teleport|awardPlayerWinStat|EndEvent|crystalKilled|actuallyHurt|getEventTimer|getPlayerInArena|getEssenceController|potency|discount")
def fetch(mod, pin, path):
    relative, algo, expected, expected_version = pin
    with urllib.request.urlopen(urllib.request.Request(MR + relative, headers={"User-Agent": "Tyr-Progression-static-ABI/1.0"}), timeout=120) as response:
        data = response.read(250_000_001)
    if len(data) > 250_000_000 or hashlib.new(algo, data).hexdigest() != expected:
        raise ValueError("provider hash/size mismatch: " + relative)
    path.write_bytes(data)
    with zipfile.ZipFile(path) as z:
        info = next(m for m in tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())["mods"] if m["modId"] == mod)
        version = info["version"]
        if version == "${file.jarVersion}":
            version = next(l.split(": ", 1)[1] for l in z.read("META-INF/MANIFEST.MF").decode().splitlines() if l.startswith("Implementation-Version: "))
        if version != expected_version:
            raise ValueError(f"{mod} expected {expected_version}, found {version}")
    print("HISTORICAL_TARGET_VERIFIED", mod, version, "sha256", hashlib.sha256(data).hexdigest(), "sha512", hashlib.sha512(data).hexdigest(), flush=True)

def recipes(jar):
    with zipfile.ZipFile(jar) as z:
        result = {}
        for n in sorted(z.namelist()):
            if not re.fullmatch(r"data/[^/]+/recipe/.*\.json", n):
                continue
            obj = json.loads(z.read(n))
            if isinstance(obj, dict) and obj.get("type") == "goety:ritual":
                parts = n.split("/")
                result[parts[1] + ":" + "/".join(parts[3:])[:-5]] = obj
        return result

def recipe_delta(old, new):
    a, b = recipes(old), recipes(new)
    added, removed = sorted(b.keys()-a.keys()), sorted(a.keys()-b.keys())
    changed = sorted(k for k in a.keys() & b.keys() if a[k] != b[k])
    if not a or not b:
        raise ValueError("empty Goety ritual census")
    print("GOETY_RITUAL_DELTA", "old", len(a), "new", len(b), "added", added, "removed", removed, "changed", changed, flush=True)
    expected_changed={"goety:convert_black_wolf_to_black_beast"} | {"goety:plinth_"+name for name in ("blackstone","crypt_stone","dark","deepslate","end_stone","highrock","marble","nether_brick","ominous_stone","prismarine","stone")}
    if len(a)!=360 or len(b)!=361 or added!=["goety:monstrous_core"] or removed or set(changed)!=expected_changed:
        raise ValueError("unexpected Goety ritual recipe delta")
    for k in changed:
        import copy
        expected=copy.deepcopy(a[k])
        if k=="goety:convert_black_wolf_to_black_beast":
            if expected["soulCost"]!=5: raise ValueError(k)
            expected["soulCost"]=500
        else:
            if expected["result"].get("count",1)!=1: raise ValueError(k)
            expected["result"]["count"]=3
        if expected!=b[k]: raise ValueError("unexpected ritual shape: "+k)
        print("GOETY_RITUAL_CHANGED", k, json.dumps(a[k], sort_keys=True), json.dumps(b[k], sort_keys=True), flush=True)

def main():
    source = "\n".join(p.read_text(encoding="utf-8") for p in (ROOT / "src/main/java").rglob("*.java")).replace("/", ".")
    with tempfile.TemporaryDirectory() as tmp:
        for mod, (baseline, target) in PINS.items():
            old, new = (Path(tmp) / (mod + "-" + side + ".jar") for side in ("old", "new"))
            fetch(mod, baseline, old)
            fetch(mod, target, new)
            before, after = classes(old), classes(new)
            prefix = PREFIX[mod]
            selected = sorted(c for c in before | after if c.startswith(prefix) and
                              (c in source or c.rsplit(".", 1)[-1] in FOCUS[mod]))
            if not selected:
                raise ValueError("empty native class census " + mod)
            print("HISTORICAL_TARGET_CENSUS", mod, len(selected), flush=True)
            with zipfile.ZipFile(old) as oz, zipfile.ZipFile(new) as nz:
                for clazz in selected:
                    if clazz not in before or clazz not in after:
                        print("HISTORICAL_CLASS_HOLD", clazz, "old", clazz in before, "new", clazz in after, flush=True)
                        continue
                    path = clazz.replace(".", "/") + ".class"
                    same = oz.read(path) == nz.read(path)
                    print("HISTORICAL_CLASS_BYTES", clazz, "same" if same else "changed", flush=True)
                    if not same:
                        a, b = javap(old, clazz), javap(new, clazz)
                        print("HISTORICAL_CLASS_ABI", clazz, "same" if a == b else "changed", flush=True)
                        if a != b:
                            print("\n".join(difflib.unified_diff(a, b, fromfile="old", tofile="target", lineterm="")), flush=True)
                        if clazz.rsplit(".", 1)[-1] in FOCUS[mod]:
                            from audit_mixin_anchors import sections
                            for side, jar in (("old", old), ("target", new)):
                                for name, desc, body in sections(javap(jar, clazz, code=True), clazz):
                                    if METHOD.search(name):
                                        print("HISTORICAL_FOCUS", side, clazz, name, desc, "\n" + "\n".join(body), flush=True)
            checked, holds = report(old, new, prefix)
            if not checked or holds:
                raise ValueError(f"{mod}: historical literal parity failed, checked={checked}, holds={holds}")
            report_registered(ROOT, new, prefix, class_inventory=classes, disassemble=javap,
                              sections=sections, match_selector=match_selector, count_call=count_call)
            print("HISTORICAL_TARGET_ANCHORS", mod, checked, holds, flush=True)
            if mod == "goety":
                recipe_delta(old, new)
    print("HISTORICAL_TARGET_REPORT_COMPLETE; native behavior still requires runtime QA", flush=True)

if __name__ == "__main__":
    main()
