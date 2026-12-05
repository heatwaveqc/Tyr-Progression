"""Exact retained addons; inspect native dependency metadata and direct mixin anchors.
No automatic gate widening: native runtime/linkage and pack closure remain separate.
"""
from pathlib import Path
import tempfile
import zipfile
from audit_ans_target_abi import fetch, PINS as ANS_PINS
from audit_additional_target_abi import PINS as OTHER_PINS
from addon_linkage import compare_linkage
from audit_mixin_anchors import report, ROOT, MIXIN
from audit_jawr_target_abi import classes,javap
PINS = [
    ("Ars Elemental", "https://mediafilez.forgecdn.net/files/9716/535/ars_elemental-1.21.1-0.7.11.3.jar",
     "sha512","dec67d8eba302f45ba2baf0611c9a9e42cf5325e0687dc195458fc9bb48189cec1a2f0583ad8a3272a3816d55ffc3597256b3d1a36c8dce858c28dcce44540bd","com/hollingsworth/arsnouveau/"),
    ("Extra Botany", "https://edge.forgecdn.net/files/9599/226/ExtraBotany-1.21.1-1.0.4-NeoForge.jar",
     "sha256","d0554b57149b46beaefe38f11d20ded9b93dbbc954d4deb2939fd2f58cb19dad","velrondevs/botania/"),
]
def main():
    with tempfile.TemporaryDirectory() as tmp:
        for name,url,algo,digest,base in PINS:
            jar=Path(tmp)/(name.replace(" ","-")+".jar")
            fetch(("",url,algo,digest),jar)
            inventory=classes(jar)
            targets=set()
            for path in (ROOT/"src/main/java").rglob("*.java"):
                match=MIXIN.search(path.read_text(encoding="utf-8"))
                if match and match.group(1) in inventory:
                    targets.add(match.group(1))
            print("ADDON_TARGET_CENSUS",name,len(targets),sorted(targets),flush=True)
            prefixes={"alexthw.ars_elemental." if name=="Ars Elemental" else "velrondevs.extrabotany."}
            for prefix in sorted(prefixes):
                checked,holds=report(jar,jar,prefix)
                if not checked or holds:
                    raise ValueError("retained addon literal hook regression: "+name)
            pins=ANS_PINS["ars"] if name=="Ars Elemental" else OTHER_PINS["botania"]
            old,new=(Path(tmp)/(name.replace(" ","-")+side+".jar") for side in ("-base-old","-base-new"))
            fetch(pins[0],old)
            fetch(pins[1],new)
            holds=compare_linkage(jar,old,new,base)
            # The independent client model field is a known upstream risk,
            # not a server potency hook; do not suppress any other new hold.
            known={("alexthw/ars_elemental/client/phalanx/CPStyledProjectileModel","field",
                    "alexthw/ars_elemental/client/phalanx/CPStyledProjectileModel",
                    "ANIMATIONS","Lnet/minecraft/resources/ResourceLocation;",())} if name=="Ars Elemental" else set()
            if holds-known:
                raise ValueError("new addon linkage regression: "+repr(sorted(holds-known)))
            if holds:
                print("ADDON_CLIENT_QA_HOLD",name,sorted(holds),flush=True)
            with zipfile.ZipFile(jar) as z:
                refs=[p for p in z.namelist() if p.endswith(".class") and base.encode() in z.read(p)]
                print("ADDON_BASE_LINKAGE_CENSUS",name,len(refs),flush=True)
                for p in refs:
                    data=z.read(p)
                    if b"buildDamageSource" in data or b"ItemBackedInventory" in data or p[:-6].replace("/",".") in targets:
                        out=javap(jar,p[:-6].replace("/","."),code=True)
                        print("ADDON_NATIVE_REFERENCES",p,flush=True)
                        for line in out:
                            if base in line or "buildDamageSource" in line or "ItemBackedInventory" in line:
                                print(line,flush=True)
    print("ADDON_STATIC_REPORT_COMPLETE; no linkage or gameplay acceptance inferred",flush=True)
if __name__=="__main__":
    main()
