#!/usr/bin/env python3
"""TMM #1035: owner-selected Neo Vitae and Botania, plus surveyed Dragon Survival.
Hash-check both sides, enumerate native references and literal mixin anchors.
Diagnostic only; an observed ABI difference is not a license to widen gates.
"""
import difflib
import re
import tempfile
import zipfile
import hashlib
from pathlib import Path
from audit_jawr_target_abi import ROOT, classes, javap
from audit_ans_target_abi import fetch, MR, CF
from audit_mixin_anchors import report, sections, match_selector, count_call
from native_anchor_inventory import report_registered
from addon_linkage import compare_linkage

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

# Explicitly protected unchanged native implementation boundaries. Compare
# decompressed class bytes rather than declarations alone.
STABLE = {
    "neo": ("common.entity.mob.DaemoniumDolorisEntity",
            "common.blockentity.MasterRitualStoneBlockEntity",
            "ritual.types.RitualWellOfSuffering", "ritual.types.RitualDeusWellOfSuffering",
            "api.event.AnimaEvent$PostSyphon"),
    "botania": ("common.impl.mana.ManaItemHandlerImpl",
                "common.block.flower.generating.FluidGeneratorBlockEntity",
                "common.block.flower.generating.ThermalilyBlockEntity"),
}

def native_bytes(jar, name):
    with zipfile.ZipFile(jar) as z:
        return z.read(name.replace(".","/")+".class")

def compare_stable(key, prefix, old, new):
    for suffix in STABLE.get(key, ()):
        name = prefix+suffix
        if native_bytes(old,name)!=native_bytes(new,name):
            raise ValueError("reviewed native boundary changed: "+name)
        print("PASS_NATIVE_BYTE_IDENTITY",name,flush=True)

def historical_neo(old, new, prefix, tmp):
    historical = Path(tmp)/"neo-1.1.53.jar"
    fetch((prefix,MR+"rvaW4C93/versions/FR26bWPa/neovitae-1.21.1-1.1.53.jar",
           "sha256","a3ad9be2f28abd1eeafe6cdc5a3961d04439f54ddcd2c57d25f0793e951c0dd9"), historical)
    for suffix in ("common.entity.mob.DaemoniumDolorisEntity",
                   "common.blockentity.MasterRitualStoneBlockEntity",
                   "ritual.types.RitualWellOfSuffering","ritual.types.RitualDeusWellOfSuffering"):
        name=prefix+suffix
        a,b,c=(native_bytes(jar,name) for jar in (historical,old,new))
        print("HISTORICAL_NEO_BYTE_PARITY",name,a==b,b==c,flush=True)
        if a!=b:
            print("HISTORICAL_NEO_SIGNATURE_DIFF",name,"\n"+"\n".join(difflib.unified_diff(
                javap(historical,name),javap(new,name),lineterm="")),flush=True)
        if suffix.endswith("DaemoniumDolorisEntity"):
            for jar in (historical,old,new):
                out="\n".join(javap(jar,name,code=True))
                for token in ("isForeman()","()Z","IsForeman"):
                    if token not in out:
                        raise ValueError("Foreman discriminator changed: "+token)
        if suffix.endswith(".RitualWellOfSuffering"):
            for jar in (historical,old,new):
                out="\n".join(javap(jar,name,code=True))
                if out.count("LivingEntity.hurt:(Lnet/minecraft/world/damagesource/DamageSource;F)Z")!=1:
                    raise ValueError("Well terminal changed")
                if "NVDamageSources.RITUAL:Lnet/minecraft/resources/ResourceKey;" not in out:
                    raise ValueError("Well damage source changed")
        if suffix.endswith(".RitualDeusWellOfSuffering"):
            for jar in (historical,old,new):
                out="\n".join(javap(jar,name))
                if "extends com.breakinblocks.neovitae.ritual.types.RitualWellOfSuffering" not in out or "performRitual(" in out:
                    raise ValueError("Deus Well inheritance changed")
        if suffix.endswith("MasterRitualStoneBlockEntity"):
            for jar in (historical,old,new):
                out="\n".join(javap(jar,name,code=True))
                for token in ("public java.util.UUID getOwner();","public boolean isActive();",
                              "public com.breakinblocks.neovitae.ritual.Ritual getCurrentRitual();",
                              "Ritual.performRitual:(Lcom/breakinblocks/neovitae/ritual/IMasterRitualStone;)V"):
                    if token not in out:
                        raise ValueError("Well master ownership changed: "+token)
    print("PASS_HISTORICAL_NEO_CONTRACTS",flush=True)

def dragon_model_anchor(old,new):
    clazz="by.dragonsurvivalteam.dragonsurvival.client.models.DragonModel"
    for method in ("getModelResource","getTextureResource"):
        desc="(Lby/dragonsurvivalteam/dragonsurvival/common/entity/DragonEntity;)Lnet/minecraft/resources/ResourceLocation;"
        bodies=[]
        for jar in (old,new):
            matches=[x for x in sections(javap(jar,clazz,code=True),clazz) if x[0]==method and x[1]==desc]
            if len(matches)!=1:
                raise ValueError("DragonModel selector changed: "+method)
            bodies.append([re.sub(r"#\d+(?=[,\s])","#",line) for line in matches[0][2]])
        print("DRAGON_MODEL_BODY_PARITY",method,bodies[0]==bodies[1],flush=True)
        if bodies[0]!=bodies[1]:
            print("\n".join(difflib.unified_diff(*bodies,lineterm="")),flush=True)


def gecko_client_contract(jar):
    """Assert exactly the reflective and injection seams our renderer uses.
    javap declarations verify public access, exact names/parameters and types;
    actual rendering, reload, mesh and pose behavior belong to client QA."""
    prefix="software.bernie.geckolib."
    specs={
        "cache.GeckoLibCache": (r"public static .* getBakedModels\(\);",),
        "loading.json.typeadapter.KeyFramesAdapter": (r"public static (?:final )?com\.google\.gson\.Gson GEO_GSON;",),
        "loading.FileLoader": (r"(?:public|protected|private)?\s*static .* loadModelFile\(net\.minecraft\.resources\.ResourceLocation, net\.minecraft\.server\.packs\.resources\.ResourceManager\);",),
        "cache.object.BakedGeoModel": (r"public .* getBone\(java\.lang\.String\);",r"public .* topLevelBones\(\);"),
        "cache.object.GeoBone": (
            r"public java\.lang\.String getName\(\);",r"public .* getChildBones\(\);",
            r"public (?:boolean|java\.lang\.Boolean) isHidden\(\);",r"public (?:boolean|java\.lang\.Boolean) isHidingChildren\(\);",
            r"public void setHidden\(boolean\);",r"public void setChildrenHidden\(boolean\);",
            *tuple(pattern for channel in ("Rot","Pos","Scale") for axis in "XYZ"
                   for pattern in (rf"public float get{channel}{axis}\(\);",rf"public void set{channel}{axis}\(float\);"))),
    }
    for clazz,patterns in specs.items():
        out="\n".join(javap(jar,prefix+clazz))
        for pattern in patterns:
            if not re.search(pattern,out):
                raise ValueError("Dracolich client ABI missing: "+clazz+" "+pattern+"\n"+out)
    checked,holds=report(jar,jar,prefix)
    if not checked or holds:
        raise ValueError("Dracolich model loader selector requires review")
    report_registered(ROOT, jar, prefix, class_inventory=classes, disassemble=javap,
                      sections=sections, match_selector=match_selector, count_call=count_call)
    print("PASS_DRACOLICH_GECKO_CLIENT_CONTRACT",jar.name,flush=True)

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
            compare_stable(key,prefix,old,new)
            if key=="dragon":
                dragon_model_anchor(old,new)
                gecko_old,gecko_new=(Path(tmp)/("gecko-"+side+".jar") for side in ("old","new"))
                fetch(("software.bernie.geckolib.",CF+"8893/490/geckolib-neoforge-1.21.1-4.9.3.jar","sha1","5cfe835472a5c5457ae9ac192d9d7b317454d5ac"),gecko_old)
                fetch(("software.bernie.geckolib.",CF+"9939/003/geckolib-neoforge-1.21.1-4.9.6.jar","sha512","71c0a40068fcaeae30d22aae098de107a50d3584aac38f38e0479bd299e7bc1529c8bbdcf1176a7b92ed95fb841e636f07afeb41ab205a5e9ee857231409cf33"),gecko_new)
                if compare_linkage(new,gecko_old,gecko_new,"software/bernie/geckolib/"):
                    raise ValueError("Dragon Survival GeckoLib linkage regression")
                gecko_client_contract(gecko_old)
                gecko_client_contract(gecko_new)
                # Report directly referenced Progression GeckoLib class declarations.
                source="\n".join(p.read_text(encoding="utf-8") for p in (ROOT/"src/main/java").rglob("*.java")).replace("/",".")
                before_gecko,after_gecko=classes(gecko_old),classes(gecko_new)
                for clazz in sorted(c for c in before_gecko|after_gecko if c.startswith("software.bernie.geckolib.") and c in source):
                    print("GECKO_DIRECT_ABI",clazz,"same" if clazz in before_gecko and clazz in after_gecko and javap(gecko_old,clazz)==javap(gecko_new,clazz) else "changed/missing",flush=True)
            if key=="neo":
                historical_neo(old,new,prefix,tmp)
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
                print("ADDITIONAL_CLASS_BYTES",name,"same" if native_bytes(old,name)==native_bytes(new,name) else "changed",flush=True)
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
